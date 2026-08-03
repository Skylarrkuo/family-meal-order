import os
import io
import json
import re
import tempfile
import unittest
from datetime import date, timedelta
from pathlib import Path
from unittest.mock import patch

os.environ['SECRET_KEY'] = 'test-secret-key-with-enough-entropy'
os.environ['APP_PASSWORD'] = 'table-for-two'
os.environ['DATABASE_URL'] = 'sqlite:///:memory:'
os.environ['TWA_PACKAGE_ID'] = 'com.starin.qin.deux'
os.environ['TWA_SHA256_CERT_FINGERPRINT'] = ''

import app as application
from models import db, FamilyMember, MenuItem, Order


class MealOrderTestCase(unittest.TestCase):
    def setUp(self):
        application.app.config.update(TESTING=True)
        with application.app.app_context():
            db.drop_all()
            db.create_all()
        self.client = application.app.test_client()
        self.upload_dir = tempfile.TemporaryDirectory()
        application.UPLOAD_FOLDER = self.upload_dir.name

    def tearDown(self):
        with application.app.app_context():
            db.session.remove()
            db.engine.dispose()
        self.upload_dir.cleanup()

    def login(self):
        self.client.get('/login')
        with self.client.session_transaction() as session:
            token = session['csrf_token']
        response = self.client.post('/login', data={
            'password': 'table-for-two',
            'csrf_token': token,
            'next': '/',
        })
        self.assertEqual(response.status_code, 302)

    def csrf_headers(self):
        with self.client.session_transaction() as session:
            return {'X-CSRF-Token': session['csrf_token']}

    def seed_pair(self):
        with application.app.app_context():
            member = FamilyMember(name='小明', wechat_open_id='openid-a')
            partner = FamilyMember(name='小红', wechat_open_id='openid-b')
            rice = MenuItem(name='蛋炒饭', category='主食')
            db.session.add_all([member, partner, rice])
            db.session.commit()
            return member.id, partner.id, rice.id

    def create_order(self, member_id, item_id, meal_type='午餐', quantity=1, order_date=None):
        return self.client.post('/api/orders', headers=self.csrf_headers(), json={
            'member_id': member_id,
            'meal_type': meal_type,
            'note': '',
            'order_date': order_date or date.today().isoformat(),
            'items': [{'menu_item_id': item_id, 'quantity': quantity}],
        })

    def test_private_routes_require_login(self):
        self.assertEqual(self.client.get('/').status_code, 302)
        self.assertEqual(self.client.get('/api/menu').status_code, 401)
        self.login()
        self.assertEqual(self.client.get('/').status_code, 200)

    def test_native_auth_session_login_and_logout(self):
        session_response = self.client.get('/api/auth/session')
        self.assertEqual(session_response.status_code, 200)
        self.assertFalse(session_response.get_json()['authenticated'])
        csrf_token = session_response.get_json()['csrf_token']

        bad_login = self.client.post(
            '/api/auth/login',
            headers={'X-CSRF-Token': csrf_token},
            json={'password': 'wrong-password'},
        )
        self.assertEqual(bad_login.status_code, 401)
        self.assertEqual(bad_login.get_json()['error'], '密码不正确')

        login_response = self.client.post(
            '/api/auth/login',
            headers={'X-CSRF-Token': csrf_token},
            json={'password': 'table-for-two'},
        )
        self.assertEqual(login_response.status_code, 200)
        login_data = login_response.get_json()
        self.assertTrue(login_data['authenticated'])
        self.assertTrue(login_data['csrf_token'])
        self.assertEqual(self.client.get('/api/app/bootstrap').status_code, 200)

        logout_response = self.client.post(
            '/api/auth/logout',
            headers={'X-CSRF-Token': login_data['csrf_token']},
        )
        self.assertEqual(logout_response.status_code, 200)
        self.assertEqual(self.client.get('/api/app/bootstrap').status_code, 401)

    def test_native_mobile_capabilities_contract(self):
        self.assertEqual(self.client.get('/api/mobile/config').status_code, 401)
        self.login()
        response = self.client.get('/api/mobile/config')
        self.assertEqual(response.status_code, 200)
        data = response.get_json()
        self.assertEqual(data['api_version'], 1)
        self.assertEqual(data['meal_types'], ['早餐', '午餐', '晚餐'])
        self.assertEqual(data['upload']['max_bytes'], 8 * 1024 * 1024)
        self.assertEqual(
            data['upload']['mime_types'],
            ['image/jpeg', 'image/png', 'image/webp'],
        )
        self.assertTrue(all(data['features'].values()))

    def test_pwa_resources_are_public_and_do_not_expose_private_data(self):
        manifest_response = self.client.get('/manifest.webmanifest')
        self.assertEqual(manifest_response.status_code, 200)
        self.assertEqual(manifest_response.mimetype, 'application/manifest+json')
        manifest = manifest_response.get_json()
        self.assertEqual(manifest['name'], '双人份 · Deux')
        self.assertEqual(manifest['start_url'], '/')
        self.assertEqual(manifest['scope'], '/')
        self.assertEqual(manifest['display'], 'standalone')
        self.assertTrue(any(icon.get('purpose') == 'maskable' for icon in manifest['icons']))

        worker_response = self.client.get('/sw.js')
        self.assertEqual(worker_response.status_code, 200)
        self.assertEqual(worker_response.headers['Service-Worker-Allowed'], '/')
        worker = worker_response.get_data(as_text=True)
        self.assertIn("event.request.mode === 'navigate'", worker)
        self.assertNotIn("'/api/", worker)
        self.assertNotIn("'/media/", worker)
        worker_response.close()

        offline_response = self.client.get('/offline')
        self.assertEqual(offline_response.status_code, 200)
        offline_response.close()
        self.assertEqual(self.client.get('/.well-known/assetlinks.json').get_json(), [])
        self.assertEqual(self.client.get('/api/menu').status_code, 401)

    def test_asset_links_uses_release_signing_configuration(self):
        original_package = application.app.config.get('TWA_PACKAGE_ID')
        original_fingerprint = application.app.config.get('TWA_SHA256_CERT_FINGERPRINT')
        try:
            application.app.config.update(
                TWA_PACKAGE_ID='com.example.deux',
                TWA_SHA256_CERT_FINGERPRINT='aa:bb:cc',
            )
            statements = self.client.get('/.well-known/assetlinks.json').get_json()
            self.assertEqual(statements[0]['target']['package_name'], 'com.example.deux')
            self.assertEqual(statements[0]['target']['sha256_cert_fingerprints'], ['AA:BB:CC'])
        finally:
            application.app.config.update(
                TWA_PACKAGE_ID=original_package,
                TWA_SHA256_CERT_FINGERPRINT=original_fingerprint,
            )

    def test_order_validation_rejects_invalid_items(self):
        self.login()
        member_id, _, _ = self.seed_pair()
        cases = [
            ([{'custom_name': '   '}], '菜品名称不能为空'),
            ([{'custom_name': '汤', 'quantity': 0}], '菜品数量必须'),
            ([{'custom_name': '汤', 'quantity': -3}], '菜品数量必须'),
        ]
        for items, expected in cases:
            with self.subTest(items=items):
                response = self.client.post('/api/orders', headers=self.csrf_headers(), json={
                    'member_id': member_id,
                    'meal_type': '午餐',
                    'items': items,
                })
                self.assertEqual(response.status_code, 400)
                self.assertIn(expected, response.get_json()['error'])

    def test_order_validation_rejects_missing_member(self):
        self.login()
        response = self.client.post('/api/orders', headers=self.csrf_headers(), json={
            'member_id': 999,
            'meal_type': '午餐',
            'items': [{'custom_name': '汤'}],
        })
        self.assertEqual(response.status_code, 400)

    def test_snapshot_survives_menu_rename_and_archive(self):
        self.login()
        member_id, _, item_id = self.seed_pair()
        response = self.create_order(member_id, item_id, quantity=2)
        self.assertEqual(response.status_code, 200)
        order_id = response.get_json()['order']['id']

        response = self.client.put(
            f'/api/menu/{item_id}', headers=self.csrf_headers(), json={'name': '黄金炒饭'}
        )
        self.assertEqual(response.status_code, 200)
        response = self.client.delete(f'/api/menu/{item_id}', headers=self.csrf_headers())
        self.assertEqual(response.status_code, 200)

        with application.app.app_context():
            order = db.session.get(Order, order_id)
            self.assertEqual(order.items[0].display_name, '蛋炒饭')
            self.assertEqual(order.items[0].quantity, 2)

    def test_member_is_deactivated_without_losing_orders(self):
        self.login()
        member_id, _, item_id = self.seed_pair()
        order_id = self.create_order(member_id, item_id).get_json()['order']['id']
        response = self.client.delete(f'/api/members/{member_id}', headers=self.csrf_headers())
        self.assertEqual(response.status_code, 200)

        with application.app.app_context():
            self.assertFalse(db.session.get(FamilyMember, member_id).active)
            self.assertEqual(db.session.get(Order, order_id).member.name, '小明')

    def test_order_can_be_edited(self):
        self.login()
        member_id, partner_id, item_id = self.seed_pair()
        order_id = self.create_order(member_id, item_id).get_json()['order']['id']
        response = self.client.put(f'/api/orders/{order_id}', headers=self.csrf_headers(), json={
            'member_id': partner_id,
            'meal_type': '晚餐',
            'note': '少盐',
            'items': [{'custom_name': '番茄鸡蛋', 'quantity': 2, 'category': '家常菜'}],
        })
        self.assertEqual(response.status_code, 200)
        payload = response.get_json()['order']
        self.assertEqual(payload['member'], '小红')
        self.assertEqual(payload['meal_type'], '晚餐')
        self.assertEqual(payload['items'][0]['name'], '番茄鸡蛋')
        self.assertEqual(payload['items'][0]['quantity'], 2)

    def test_notification_is_grouped_by_meal_and_recipient(self):
        self.login()
        member_id, _, item_id = self.seed_pair()
        breakfast_id = self.create_order(member_id, item_id, '早餐').get_json()['order']['id']
        lunch_id = self.create_order(member_id, item_id, '午餐', 2).get_json()['order']['id']
        captured = {}

        def fake_send(*args):
            captured['summary'] = args[6]
            captured['combined'] = args[7]
            return [
                {'user': 'openid-a', 'success': True, 'message': '发送成功'},
                {'user': 'openid-b', 'success': True, 'message': '发送成功'},
            ]

        application.app.config.update(
            WECHAT_APP_ID='app-id', WECHAT_APP_SECRET='secret', WECHAT_TEMPLATE_ID='template'
        )
        with patch.object(application.wechat, 'send_to_all', side_effect=fake_send):
            response = self.client.post('/api/notify', headers=self.csrf_headers(), json={
                'date': application.date.today().isoformat(),
                'meal_type': '午餐',
            })
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.get_json()['message'], '已成功通知 2/2 人')
        self.assertEqual(captured['combined'], [('蛋炒饭', 2)])

        with application.app.app_context():
            self.assertEqual(db.session.get(Order, breakfast_id).status, 'pending')
            self.assertEqual(db.session.get(Order, lunch_id).status, 'sent')

    def test_future_date_bootstrap_aggregates_quantities(self):
        self.login()
        member_id, partner_id, item_id = self.seed_pair()
        target = (date.today() + timedelta(days=5)).isoformat()
        self.create_order(member_id, item_id, '晚餐', 2, target)
        self.create_order(partner_id, item_id, '晚餐', 3, target)
        response = self.client.get(f'/api/app/bootstrap?date={target}')
        self.assertEqual(response.status_code, 200)
        dinner = next(meal for meal in response.get_json()['meals'] if meal['meal_type'] == '晚餐')
        self.assertEqual(len(dinner['orders']), 2)
        self.assertEqual(dinner['items'], [{'name': '蛋炒饭', 'quantity': 5}])

    def test_quick_clone_uses_target_date_and_snapshot(self):
        self.login()
        member_id, _, item_id = self.seed_pair()
        source = self.create_order(member_id, item_id, quantity=2).get_json()['order']
        target = (date.today() + timedelta(days=1)).isoformat()
        response = self.client.post(
            f"/api/orders/{source['id']}/clone",
            headers=self.csrf_headers(),
            json={'target_date': target},
        )
        self.assertEqual(response.status_code, 200)
        clone = response.get_json()['order']
        self.assertEqual(clone['order_date'], target)
        self.assertEqual(clone['items'][0]['name'], '蛋炒饭')
        self.assertEqual(clone['items'][0]['quantity'], 2)

    def test_shared_favorite_and_two_person_confirmation(self):
        self.login()
        member_id, partner_id, item_id = self.seed_pair()
        for who in (member_id, partner_id):
            response = self.client.post('/api/favorites', headers=self.csrf_headers(), json={
                'member_id': who, 'menu_item_id': item_id, 'favorite': True,
            })
            self.assertEqual(response.status_code, 200)
        plan_response = self.client.post('/api/plans', headers=self.csrf_headers(), json={
            'date': date.today().isoformat(), 'meal_type': '晚餐', 'created_by_id': member_id,
        })
        plan = plan_response.get_json()['plan']
        self.assertEqual(plan['status'], 'pending')
        response = self.client.post(
            f"/api/plans/{plan['id']}/confirm",
            headers=self.csrf_headers(),
            json={'member_id': partner_id, 'confirmed': True},
        )
        self.assertEqual(response.get_json()['plan']['status'], 'confirmed')
        bootstrap = self.client.get(f"/api/app/bootstrap?date={date.today().isoformat()}").get_json()
        dish = next(item for item in bootstrap['menu'] if item['id'] == item_id)
        self.assertEqual(set(dish['favorite_member_ids']), {member_id, partner_id})

    def test_random_recommendation_returns_available_dishes(self):
        self.login()
        member_id, _, item_id = self.seed_pair()
        response = self.client.get(f'/api/recommendations?count=3&member_id={member_id}')
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.get_json()[0]['id'], item_id)

    def test_photo_memory_appears_in_monthly_recap(self):
        self.login()
        member_id, _, _ = self.seed_pair()
        png = b'\x89PNG\r\n\x1a\n' + b'fake-image-content'
        response = self.client.post('/api/memories', headers=self.csrf_headers(), data={
            'date': date.today().isoformat(),
            'meal_type': '晚餐',
            'caption': '第一次一起做蛋炒饭',
            'created_by_id': str(member_id),
            'photo': (io.BytesIO(png), 'dinner.png'),
        })
        self.assertEqual(response.status_code, 200)
        memory = response.get_json()['memory']
        media_response = self.client.get(memory['photo_url'])
        self.assertEqual(media_response.status_code, 200)
        media_response.close()
        month = date.today().strftime('%Y-%m')
        recap = self.client.get(f'/api/recap?month={month}').get_json()
        self.assertEqual(recap['memory_count'], 1)
        self.assertEqual(recap['cover_photo_url'], memory['photo_url'])

    def test_vue_history_and_settings_apis_cover_legacy_features(self):
        self.login()
        member_id, partner_id, item_id = self.seed_pair()
        self.create_order(member_id, item_id, '午餐', 2)
        month = date.today().strftime('%Y-%m')
        history = self.client.get(
            f'/api/orders/history?month={month}&member_id={member_id}'
        ).get_json()
        self.assertEqual(len(history), 1)
        self.assertEqual(history[0]['items'][0]['quantity'], 2)
        self.assertEqual(
            self.client.get(f'/api/orders/history?month={month}&member_id={partner_id}').get_json(),
            [],
        )

        response = self.client.put(f'/api/members/{member_id}', headers=self.csrf_headers(), json={
            'name': '新昵称', 'wechat_open_id': 'new-openid', 'notify': False,
        })
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.get_json()['member']['wechat_open_id'], 'new-openid')

        response = self.client.put(f'/api/menu/{item_id}', headers=self.csrf_headers(), json={
            'name': '黄金蛋炒饭', 'category': '主食', 'description': '粒粒分明',
        })
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.get_json()['item']['description'], '粒粒分明')

        tail = self.client.post('/api/tails', headers=self.csrf_headers(), json={
            'content': '一起吃很多很多顿饭',
        }).get_json()['tail']
        response = self.client.put(
            f"/api/tails/{tail['id']}", headers=self.csrf_headers(), json={'enabled': False}
        )
        self.assertFalse(response.get_json()['tail']['enabled'])
        self.assertIn('wechat_configured', self.client.get('/api/settings/status').get_json())

    def test_all_vue_routes_and_built_assets_are_available(self):
        self.login()
        html = None
        for path in ('/', '/menu', '/summary', '/history', '/admin', '/memories', '/recap'):
            response = self.client.get(path)
            self.assertEqual(response.status_code, 200, path)
            self.assertIn(b'id="app"', response.data, path)
            html = response.get_data(as_text=True)

        self.assertIn('rel="manifest" href="/manifest.webmanifest"', html)
        self.assertIn('/static/pwa/register-sw.js', html)

        asset_paths = re.findall(r'(?:src|href)="(/static/vue/[^"]+)"', html)
        self.assertGreaterEqual(len(asset_paths), 2)
        for asset_path in asset_paths:
            response = self.client.get(asset_path)
            self.assertEqual(response.status_code, 200, asset_path)
            response.close()

        manifest_path = Path(application.app.static_folder) / 'vue' / '.vite' / 'manifest.json'
        manifest = json.loads(manifest_path.read_text(encoding='utf-8'))
        page_entries = [key for key in manifest if key.startswith('src/pages/')]
        self.assertEqual(len(page_entries), 6)
        for entry in manifest.values():
            response = self.client.get(f"/static/vue/{entry['file']}")
            self.assertEqual(response.status_code, 200, entry['file'])
            response.close()

        response = self.client.get('/static/css/login.css')
        self.assertEqual(response.status_code, 200)
        response.close()


if __name__ == '__main__':
    unittest.main()
