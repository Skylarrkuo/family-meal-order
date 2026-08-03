import hmac
import os
import random
import secrets
import uuid
from collections import OrderedDict
from flask import Flask, render_template, request, jsonify, redirect, session, url_for, send_from_directory
from datetime import date, datetime, timedelta
from sqlalchemy import func, inspect, text
from sqlalchemy.exc import IntegrityError
from config import Config
from models import (
    db, MenuItem, FamilyMember, Order, OrderItem, CustomTail,
    MenuFavorite, MealPlan, MealPlanConfirmation, MealMemory,
)
import wechat

app = Flask(__name__)
app.config.from_object(Config)
config_has_secret = bool(app.config.get('SECRET_KEY'))
config_has_password = bool(app.config.get('APP_PASSWORD'))
if not config_has_secret:
    # Only used to render the setup screen; authentication stays disabled.
    app.config['SECRET_KEY'] = secrets.token_hex(32)
db.init_app(app)

PUBLIC_GET_ENDPOINTS = {
    'login', 'native_auth_session', 'static', 'web_manifest', 'service_worker',
    'offline_page', 'asset_links',
}


def ensure_schema_compatibility():
    """Add the two backwards-compatible columns needed by existing SQLite installs."""
    schema = inspect(db.engine)
    member_columns = {column['name'] for column in schema.get_columns('family_member')}
    item_columns = {column['name'] for column in schema.get_columns('order_item')}
    with db.engine.begin() as connection:
        if 'active' not in member_columns:
            connection.execute(text(
                'ALTER TABLE family_member ADD COLUMN active BOOLEAN NOT NULL DEFAULT 1'
            ))
        if 'name_snapshot' not in item_columns:
            connection.execute(text(
                "ALTER TABLE order_item ADD COLUMN name_snapshot VARCHAR(100) NOT NULL DEFAULT ''"
            ))
        connection.execute(text("""
            UPDATE order_item
            SET name_snapshot = COALESCE(
                (SELECT name FROM menu_item WHERE menu_item.id = order_item.menu_item_id),
                custom_name,
                ''
            )
            WHERE name_snapshot = ''
        """))


with app.app_context():
    db.create_all()
    ensure_schema_compatibility()


def _csrf_token():
    if 'csrf_token' not in session:
        session['csrf_token'] = secrets.token_urlsafe(32)
    return session['csrf_token']


@app.context_processor
def inject_security_context():
    return {'csrf_token': _csrf_token()}


@app.before_request
def protect_private_app():
    if request.method in {'GET', 'HEAD'} and request.endpoint in PUBLIC_GET_ENDPOINTS:
        return None
    _csrf_token()
    if request.method in {'POST', 'PUT', 'PATCH', 'DELETE'}:
        supplied = request.headers.get('X-CSRF-Token') or request.form.get('csrf_token', '')
        if not hmac.compare_digest(supplied, session['csrf_token']):
            if request.path.startswith('/api/'):
                return jsonify({'error': '页面验证已过期，请刷新后重试'}), 403
            return render_template('login.html', error='页面验证已过期，请重新登录', configured=True), 403

    if request.endpoint in {'login', 'native_auth_login', 'static'}:
        return None
    if not session.get('authenticated'):
        if request.path.startswith('/api/'):
            return jsonify({'error': '请先登录'}), 401
        return redirect(url_for('login', next=request.full_path if request.query_string else request.path))
    return None


@app.route('/login', methods=['GET', 'POST'])
def login():
    configured = config_has_secret and config_has_password
    error = None
    if request.method == 'POST':
        if not configured:
            error = '请先在 .env 中配置 SECRET_KEY 和 APP_PASSWORD'
        elif hmac.compare_digest(
            request.form.get('password', '').encode('utf-8'),
            app.config['APP_PASSWORD'].encode('utf-8'),
        ):
            session.clear()
            session['authenticated'] = True
            session['csrf_token'] = secrets.token_urlsafe(32)
            session.permanent = True
            next_url = request.form.get('next', '')
            if not next_url.startswith('/') or next_url.startswith('//'):
                next_url = url_for('index')
            return redirect(next_url)
        else:
            error = '密码不正确'
    return render_template('login.html', error=error, configured=configured)


@app.route('/logout', methods=['POST'])
def logout():
    session.clear()
    return redirect(url_for('login'))


@app.route('/api/auth/session')
def native_auth_session():
    """Return the cookie/CSRF state needed by non-browser clients."""
    return jsonify({
        'authenticated': bool(session.get('authenticated')),
        'csrf_token': _csrf_token(),
    })


@app.route('/api/auth/login', methods=['POST'])
def native_auth_login():
    """Authenticate the native client while retaining Flask session cookies."""
    if not (config_has_secret and config_has_password):
        return jsonify({'error': '请先在服务端配置 SECRET_KEY 和 APP_PASSWORD'}), 503
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        return jsonify({'error': '请求数据格式不正确'}), 400
    password = data.get('password', '')
    if not isinstance(password, str) or not hmac.compare_digest(
        password.encode('utf-8'), app.config['APP_PASSWORD'].encode('utf-8')
    ):
        return jsonify({'error': '密码不正确'}), 401
    session.clear()
    session['authenticated'] = True
    session['csrf_token'] = secrets.token_urlsafe(32)
    session.permanent = True
    return jsonify({
        'success': True,
        'authenticated': True,
        'csrf_token': session['csrf_token'],
    })


@app.route('/api/auth/logout', methods=['POST'])
def native_auth_logout():
    session.clear()
    return jsonify({'success': True})


class ValidationError(ValueError):
    pass


MEAL_TYPES = {'早餐', '午餐', '晚餐'}
MEAL_ORDER = {'早餐': 0, '午餐': 1, '晚餐': 2}
UPLOAD_FOLDER = os.path.join(app.instance_path, 'meal_memories')


def json_body():
    data = request.get_json(silent=True)
    if not isinstance(data, dict):
        raise ValidationError('请求数据格式不正确')
    return data


def clean_text(value, field, max_length, required=False):
    if value is None:
        value = ''
    if not isinstance(value, str):
        raise ValidationError(f'{field}格式不正确')
    value = value.strip()
    if required and not value:
        raise ValidationError(f'{field}不能为空')
    if len(value) > max_length:
        raise ValidationError(f'{field}不能超过{max_length}个字符')
    return value


def validate_boolean(value, field):
    if not isinstance(value, bool):
        raise ValidationError(f'{field}格式不正确')
    return value


def validate_member(member_id, allow_inactive_id=None):
    if isinstance(member_id, bool) or not isinstance(member_id, int):
        raise ValidationError('请选择有效的点餐人')
    member = db.session.get(FamilyMember, member_id)
    if not member or (not member.active and member.id != allow_inactive_id):
        raise ValidationError('点餐人不存在或已停用')
    return member


def validate_meal_type(value):
    if value not in MEAL_TYPES:
        raise ValidationError('餐次只能选择早餐、午餐或晚餐')
    return value


def validate_date(value, field='日期'):
    value = clean_text(value, field, 10, required=True)
    try:
        parsed = date.fromisoformat(value)
    except ValueError as exc:
        raise ValidationError(f'{field}格式不正确') from exc
    if not date.today() - timedelta(days=3650) <= parsed <= date.today() + timedelta(days=730):
        raise ValidationError(f'{field}超出可用范围')
    return parsed


def build_order_items(raw_items):
    if not isinstance(raw_items, list) or not raw_items:
        raise ValidationError('请至少选择一个菜品')
    if len(raw_items) > 50:
        raise ValidationError('一次最多选择50个菜品')

    normalized = []
    for raw in raw_items:
        if not isinstance(raw, dict):
            raise ValidationError('菜品数据格式不正确')
        quantity = raw.get('quantity', 1)
        if isinstance(quantity, bool) or not isinstance(quantity, int) or not 1 <= quantity <= 99:
            raise ValidationError('菜品数量必须是1到99之间的整数')

        menu_item_id = raw.get('menu_item_id')
        custom_name = clean_text(raw.get('custom_name', ''), '菜品名称', 100)
        if menu_item_id is not None:
            if isinstance(menu_item_id, bool) or not isinstance(menu_item_id, int):
                raise ValidationError('菜品编号格式不正确')
            menu_item = db.session.get(MenuItem, menu_item_id)
            if not menu_item or not menu_item.available:
                raise ValidationError('所选菜品不存在或已下架')
            normalized.append(('menu', menu_item, quantity, ''))
        elif custom_name:
            category = clean_text(raw.get('category', '其他'), '分类', 50) or '其他'
            normalized.append(('custom', custom_name, quantity, category))
        else:
            raise ValidationError('菜品名称不能为空')

    built = []
    custom_cache = {}
    for kind, value, quantity, category in normalized:
        if kind == 'menu':
            menu_item = value
            built.append(OrderItem(
                menu_item_id=menu_item.id,
                name_snapshot=menu_item.name,
                quantity=quantity,
            ))
            continue

        custom_name = value
        key = custom_name.casefold()
        menu_item = custom_cache.get(key)
        if not menu_item:
            menu_item = MenuItem.query.filter(func.lower(MenuItem.name) == custom_name.lower()).first()
        if not menu_item:
            menu_item = MenuItem(name=custom_name, category=category, available=True)
            db.session.add(menu_item)
            db.session.flush()
        elif not menu_item.available:
            menu_item.available = True
        custom_cache[key] = menu_item
        built.append(OrderItem(
            menu_item_id=menu_item.id,
            custom_name=custom_name,
            name_snapshot=custom_name,
            quantity=quantity,
        ))
    return built


def apply_order_payload(order, data, allow_inactive_id=None):
    member = validate_member(data.get('member_id'), allow_inactive_id)
    meal_type = validate_meal_type(data.get('meal_type', '午餐'))
    note = clean_text(data.get('note', ''), '备注', 200)
    items = build_order_items(data.get('items'))
    order.member = member
    order.meal_type = meal_type
    order.note = note
    if 'order_date' in data:
        order.order_date = validate_date(data['order_date'], '点餐日期')
    order.items.clear()
    order.items.extend(items)
    order.status = 'pending'


@app.errorhandler(ValidationError)
def handle_validation_error(error):
    db.session.rollback()
    return jsonify({'error': str(error)}), 400


@app.errorhandler(IntegrityError)
def handle_integrity_error(error):
    db.session.rollback()
    return jsonify({'error': '数据冲突，请刷新后重试'}), 409


@app.errorhandler(413)
def handle_upload_too_large(error):
    if request.path.startswith('/api/'):
        return jsonify({'error': '照片太大，请选择 8 MB 以内的图片'}), 413
    return error


# ─── Public PWA / TWA metadata ─────────────────────────────────────

@app.route('/manifest.webmanifest')
def web_manifest():
    response = jsonify({
        'id': '/',
        'name': '双人份 · Deux',
        'short_name': '双人份',
        'description': '两个人的私人点餐与吃饭记录',
        'lang': 'zh-CN',
        'start_url': '/',
        'scope': '/',
        'display': 'standalone',
        'display_override': ['window-controls-overlay', 'standalone'],
        'background_color': '#FFFDF5',
        'theme_color': '#7C3AED',
        'icons': [
            {'src': '/static/pwa/icon-192.png', 'sizes': '192x192', 'type': 'image/png'},
            {'src': '/static/pwa/icon-512.png', 'sizes': '512x512', 'type': 'image/png'},
            {
                'src': '/static/pwa/icon-maskable-512.png',
                'sizes': '512x512',
                'type': 'image/png',
                'purpose': 'maskable',
            },
        ],
    })
    response.mimetype = 'application/manifest+json'
    response.headers['Cache-Control'] = 'public, max-age=3600'
    return response


@app.route('/sw.js')
def service_worker():
    response = send_from_directory(
        os.path.join(app.static_folder, 'pwa'), 'sw.js', mimetype='application/javascript'
    )
    response.headers['Cache-Control'] = 'no-cache'
    response.headers['Service-Worker-Allowed'] = '/'
    return response


@app.route('/offline')
def offline_page():
    response = send_from_directory(app.static_folder, 'pwa/offline.html')
    response.headers['Cache-Control'] = 'public, max-age=3600'
    return response


@app.route('/.well-known/assetlinks.json')
def asset_links():
    package_id = app.config.get('TWA_PACKAGE_ID', '').strip()
    fingerprint = app.config.get('TWA_SHA256_CERT_FINGERPRINT', '').strip().upper()
    statements = []
    if package_id and fingerprint:
        statements.append({
            'relation': ['delegate_permission/common.handle_all_urls'],
            'target': {
                'namespace': 'android_app',
                'package_name': package_id,
                'sha256_cert_fingerprints': [fingerprint],
            },
        })
    response = jsonify(statements)
    response.headers['Cache-Control'] = 'public, max-age=300'
    return response


# ─── Pages ───────────────────────────────────────────────────────────

@app.route('/')
def index():
    return render_template('app.html')


@app.route('/menu')
def menu_page():
    return render_template('app.html')


@app.route('/summary')
def summary_page():
    return render_template('app.html')


@app.route('/history')
def history_page():
    return render_template('app.html')


@app.route('/admin')
def admin_page():
    return render_template('app.html')


@app.route('/memories')
def memories_page():
    return render_template('app.html')


@app.route('/recap')
def recap_page():
    return render_template('app.html')


# ─── API: Orders ─────────────────────────────────────────────────────

@app.route('/api/orders', methods=['POST'])
def create_order():
    data = json_body()
    order = Order(order_date=validate_date(data.get('order_date', date.today().isoformat()), '点餐日期'))
    apply_order_payload(order, data)
    db.session.add(order)
    db.session.commit()
    return jsonify({'success': True, 'order': order.to_dict()})


@app.route('/api/orders/<int:order_id>', methods=['PUT'])
def update_order(order_id):
    order = db.get_or_404(Order, order_id)
    apply_order_payload(order, json_body(), allow_inactive_id=order.member_id)
    db.session.commit()
    return jsonify({'success': True, 'order': order.to_dict()})


@app.route('/api/orders/summary')
def order_summary():
    today = request.args.get('date', date.today().isoformat())
    orders = Order.query.filter_by(order_date=today).all()
    return jsonify([o.to_dict() for o in orders])


@app.route('/api/orders/history')
def order_history():
    month = request.args.get('month', date.today().strftime('%Y-%m'))
    start, next_month = parse_month(month)
    member_id = request.args.get('member_id', type=int)
    query = Order.query.filter(Order.order_date >= start, Order.order_date < next_month)
    if member_id:
        member = db.session.get(FamilyMember, member_id)
        if not member:
            raise ValidationError('成员不存在')
        query = query.filter_by(member_id=member_id)
    orders = query.order_by(Order.order_date.desc(), Order.created_at.desc()).limit(200).all()
    return jsonify([serialize_order(order) for order in orders])


@app.route('/api/orders/<int:order_id>/delete', methods=['POST'])
def delete_order(order_id):
    order = db.get_or_404(Order, order_id)
    db.session.delete(order)
    db.session.commit()
    return jsonify({'success': True})


def serialize_order(order):
    return order.to_dict() | {'member_id': order.member_id}


def aggregate_meals(orders):
    groups = {meal: {'meal_type': meal, 'orders': [], 'items': OrderedDict()} for meal in MEAL_ORDER}
    for order in orders:
        group = groups[order.meal_type]
        group['orders'].append(serialize_order(order))
        for item in order.items:
            group['items'][item.display_name] = group['items'].get(item.display_name, 0) + item.quantity
    return [
        {
            'meal_type': meal,
            'orders': group['orders'],
            'items': [{'name': name, 'quantity': quantity} for name, quantity in group['items'].items()],
        }
        for meal, group in groups.items()
    ]


@app.route('/api/app/bootstrap')
def app_bootstrap():
    selected_date = validate_date(request.args.get('date', date.today().isoformat()))
    members = FamilyMember.query.order_by(FamilyMember.active.desc(), FamilyMember.name).all()
    menu = MenuItem.query.order_by(MenuItem.available.desc(), MenuItem.category, MenuItem.name).all()
    orders = Order.query.filter_by(order_date=selected_date).order_by(Order.created_at).all()
    plans = MealPlan.query.filter_by(plan_date=selected_date).all()
    for plan in plans:
        refresh_plan_status(plan)
    active_member_ids = {member.id for member in members if member.active}
    favorites = MenuFavorite.query.filter(MenuFavorite.member_id.in_(active_member_ids)).all()
    return jsonify({
        'date': selected_date.isoformat(),
        'members': [member.to_dict() for member in members],
        'menu': [item.to_dict() | {
            'favorite_member_ids': [
                favorite.member_id for favorite in item.favorites if favorite.member_id in active_member_ids
            ]
        } for item in menu],
        'meals': aggregate_meals(orders),
        'plans': [plan.to_dict() for plan in plans],
        'favorites': [favorite.to_dict() for favorite in favorites],
    })


@app.route('/api/orders/<int:order_id>/clone', methods=['POST'])
def clone_order(order_id):
    source = db.get_or_404(Order, order_id)
    data = json_body()
    target_date = validate_date(data.get('target_date'), '目标日期')
    meal_type = validate_meal_type(data.get('meal_type', source.meal_type))
    clone = Order(
        member_id=source.member_id,
        meal_type=meal_type,
        order_date=target_date,
        note=source.note,
        status='pending',
    )
    for item in source.items:
        menu_item = item.menu_item
        clone.items.append(OrderItem(
            menu_item_id=menu_item.id if menu_item and menu_item.available else None,
            custom_name=item.display_name if not menu_item or not menu_item.available else item.custom_name,
            name_snapshot=item.display_name,
            quantity=item.quantity,
        ))
    db.session.add(clone)
    db.session.commit()
    return jsonify({'success': True, 'order': serialize_order(clone)})


@app.route('/api/recommendations')
def recommendations():
    count = request.args.get('count', 3, type=int)
    count = min(max(count, 1), 10)
    viewer_id = request.args.get('member_id', type=int)
    if viewer_id:
        validate_member(viewer_id)

    recent_since = date.today() - timedelta(days=14)
    recent_ids = {
        row[0] for row in db.session.query(OrderItem.menu_item_id)
        .join(Order)
        .filter(Order.order_date >= recent_since, OrderItem.menu_item_id.isnot(None))
        .all()
    }
    favorite_counts = dict(
        db.session.query(MenuFavorite.menu_item_id, func.count(MenuFavorite.id))
        .group_by(MenuFavorite.menu_item_id).all()
    )
    viewer_favorites = {
        row[0] for row in db.session.query(MenuFavorite.menu_item_id)
        .filter_by(member_id=viewer_id).all()
    } if viewer_id else set()
    candidates = MenuItem.query.filter_by(available=True).all()
    pool = []
    for item in candidates:
        weight = 2 + favorite_counts.get(item.id, 0) * 4
        if item.id in viewer_favorites:
            weight += 3
        if item.id not in recent_ids:
            weight += 5
        pool.append((item, weight))

    chosen = []
    while pool and len(chosen) < count:
        item = random.choices([entry[0] for entry in pool], weights=[entry[1] for entry in pool], k=1)[0]
        chosen.append(item)
        pool = [entry for entry in pool if entry[0].id != item.id]
    return jsonify([item.to_dict() | {
        'favorite_count': favorite_counts.get(item.id, 0),
        'recently_eaten': item.id in recent_ids,
    } for item in chosen])


# ─── API: Couple features ────────────────────────────────────────────

@app.route('/api/favorites', methods=['POST'])
def set_favorite():
    data = json_body()
    member = validate_member(data.get('member_id'))
    menu_item_id = data.get('menu_item_id')
    if isinstance(menu_item_id, bool) or not isinstance(menu_item_id, int):
        raise ValidationError('菜品编号格式不正确')
    menu_item = db.session.get(MenuItem, menu_item_id)
    if not menu_item:
        raise ValidationError('菜品不存在')
    favorite = validate_boolean(data.get('favorite'), '收藏状态')
    existing = MenuFavorite.query.filter_by(member_id=member.id, menu_item_id=menu_item.id).first()
    if favorite and not existing:
        db.session.add(MenuFavorite(member_id=member.id, menu_item_id=menu_item.id))
    elif not favorite and existing:
        db.session.delete(existing)
    db.session.commit()
    return jsonify({'success': True, 'favorite': favorite})


def refresh_plan_status(plan):
    active_ids = {row[0] for row in db.session.query(FamilyMember.id).filter_by(active=True).all()}
    confirmed_ids = {item.member_id for item in plan.confirmations if item.member_id in active_ids}
    plan.status = 'confirmed' if active_ids and active_ids <= confirmed_ids else 'pending'


@app.route('/api/plans', methods=['POST'])
def create_plan():
    data = json_body()
    plan_date = validate_date(data.get('date'))
    meal_type = validate_meal_type(data.get('meal_type'))
    member = validate_member(data.get('created_by_id'))
    plan = MealPlan.query.filter_by(plan_date=plan_date, meal_type=meal_type).first()
    if not plan:
        plan = MealPlan(plan_date=plan_date, meal_type=meal_type, created_by_id=member.id)
        db.session.add(plan)
        db.session.flush()
    existing = MealPlanConfirmation.query.filter_by(plan_id=plan.id, member_id=member.id).first()
    if not existing:
        plan.confirmations.append(MealPlanConfirmation(member_id=member.id))
    refresh_plan_status(plan)
    db.session.commit()
    return jsonify({'success': True, 'plan': plan.to_dict()})


@app.route('/api/plans/<int:plan_id>/confirm', methods=['POST'])
def confirm_plan(plan_id):
    plan = db.get_or_404(MealPlan, plan_id)
    data = json_body()
    member = validate_member(data.get('member_id'))
    confirmed = validate_boolean(data.get('confirmed', True), '确认状态')
    existing = MealPlanConfirmation.query.filter_by(plan_id=plan.id, member_id=member.id).first()
    if confirmed and not existing:
        plan.confirmations.append(MealPlanConfirmation(member_id=member.id))
    elif not confirmed and existing:
        db.session.delete(existing)
        db.session.flush()
    refresh_plan_status(plan)
    db.session.commit()
    return jsonify({'success': True, 'plan': plan.to_dict()})


def parse_month(value):
    value = clean_text(value, '月份', 7, required=True)
    try:
        start = datetime.strptime(value, '%Y-%m').date().replace(day=1)
    except ValueError as exc:
        raise ValidationError('月份格式不正确') from exc
    next_month = (start.replace(day=28) + timedelta(days=4)).replace(day=1)
    return start, next_month


def detect_image_extension(header):
    if header.startswith(b'\xff\xd8\xff'):
        return '.jpg'
    if header.startswith(b'\x89PNG\r\n\x1a\n'):
        return '.png'
    if header.startswith(b'RIFF') and header[8:12] == b'WEBP':
        return '.webp'
    return None


@app.route('/api/memories', methods=['GET', 'POST'])
def memories_api():
    if request.method == 'GET':
        start, next_month = parse_month(request.args.get('month', date.today().strftime('%Y-%m')))
        memories = MealMemory.query.filter(
            MealMemory.memory_date >= start, MealMemory.memory_date < next_month
        ).order_by(MealMemory.memory_date.desc(), MealMemory.created_at.desc()).all()
        return jsonify([memory.to_dict() for memory in memories])

    memory_date = validate_date(request.form.get('date'))
    meal_type = validate_meal_type(request.form.get('meal_type'))
    member = validate_member(request.form.get('created_by_id', type=int))
    caption = clean_text(request.form.get('caption', ''), '回忆文字', 300)
    photo = request.files.get('photo')
    if not photo or not photo.filename:
        raise ValidationError('请选择一张吃饭照片')
    header = photo.stream.read(16)
    photo.stream.seek(0)
    extension = detect_image_extension(header)
    if not extension:
        raise ValidationError('照片仅支持 JPG、PNG 或 WebP 格式')
    os.makedirs(UPLOAD_FOLDER, exist_ok=True)
    filename = f'{uuid.uuid4().hex}{extension}'
    photo.save(os.path.join(UPLOAD_FOLDER, filename))
    memory = MealMemory(
        memory_date=memory_date,
        meal_type=meal_type,
        caption=caption,
        photo_filename=filename,
        created_by_id=member.id,
    )
    db.session.add(memory)
    db.session.commit()
    return jsonify({'success': True, 'memory': memory.to_dict()})


@app.route('/api/memories/<int:memory_id>', methods=['DELETE'])
def delete_memory(memory_id):
    memory = db.get_or_404(MealMemory, memory_id)
    filename = memory.photo_filename
    db.session.delete(memory)
    db.session.commit()
    path = os.path.join(UPLOAD_FOLDER, filename)
    if os.path.isfile(path):
        os.remove(path)
    return jsonify({'success': True})


@app.route('/media/<path:filename>')
def memory_media(filename):
    return send_from_directory(UPLOAD_FOLDER, filename)


@app.route('/api/recap')
def monthly_recap():
    start, next_month = parse_month(request.args.get('month', date.today().strftime('%Y-%m')))
    orders = Order.query.filter(Order.order_date >= start, Order.order_date < next_month).all()
    item_totals = OrderedDict()
    member_order_counts = OrderedDict()
    meal_days = set()
    for order in orders:
        meal_days.add(order.order_date)
        member_order_counts[order.member.name] = member_order_counts.get(order.member.name, 0) + 1
        for item in order.items:
            item_totals[item.display_name] = item_totals.get(item.display_name, 0) + item.quantity
    top_items = sorted(item_totals.items(), key=lambda entry: (-entry[1], entry[0]))[:5]
    memories = MealMemory.query.filter(
        MealMemory.memory_date >= start, MealMemory.memory_date < next_month
    ).order_by(MealMemory.memory_date.desc()).all()
    shared_favorite_count = db.session.query(MenuFavorite.menu_item_id).join(
        FamilyMember, FamilyMember.id == MenuFavorite.member_id
    ).filter(FamilyMember.active.is_(True)).group_by(
        MenuFavorite.menu_item_id
    ).having(func.count(MenuFavorite.member_id) >= 2).count()
    return jsonify({
        'month': start.strftime('%Y-%m'),
        'meal_days': len(meal_days),
        'order_count': len(orders),
        'memory_count': len(memories),
        'shared_favorite_count': shared_favorite_count,
        'top_items': [{'name': name, 'quantity': quantity} for name, quantity in top_items],
        'member_orders': [{'member': name, 'count': count} for name, count in member_order_counts.items()],
        'cover_photo_url': memories[0].to_dict()['photo_url'] if memories else None,
    })


# ─── API: Menu ───────────────────────────────────────────────────────

@app.route('/api/menu', methods=['GET'])
def get_menu():
    items = MenuItem.query.order_by(MenuItem.category, MenuItem.name).all()
    return jsonify([i.to_dict() for i in items])


@app.route('/api/menu', methods=['POST'])
def add_menu_item():
    data = json_body()
    name = clean_text(data.get('name'), '菜名', 100, required=True)
    category = clean_text(data.get('category', '其他'), '分类', 50) or '其他'
    description = clean_text(data.get('description', ''), '描述', 200)
    duplicate = MenuItem.query.filter(func.lower(MenuItem.name) == name.lower()).first()
    if duplicate:
        raise ValidationError('该菜品已存在，可以直接上架或编辑')
    item = MenuItem(
        name=name,
        category=category,
        description=description,
    )
    db.session.add(item)
    db.session.commit()
    return jsonify({'success': True, 'item': item.to_dict()})


@app.route('/api/menu/<int:item_id>', methods=['PUT'])
def update_menu_item(item_id):
    item = db.get_or_404(MenuItem, item_id)
    data = json_body()
    if 'name' in data:
        name = clean_text(data['name'], '菜名', 100, required=True)
        duplicate = MenuItem.query.filter(
            func.lower(MenuItem.name) == name.lower(), MenuItem.id != item.id
        ).first()
        if duplicate:
            raise ValidationError('该菜品已存在')
        item.name = name
    if 'category' in data:
        item.category = clean_text(data['category'], '分类', 50, required=True)
    if 'description' in data:
        item.description = clean_text(data['description'], '描述', 200)
    if 'available' in data:
        item.available = validate_boolean(data['available'], '上架状态')
    db.session.commit()
    return jsonify({'success': True, 'item': item.to_dict()})


@app.route('/api/menu/<int:item_id>', methods=['DELETE'])
def delete_menu_item(item_id):
    item = db.get_or_404(MenuItem, item_id)
    item.available = False
    db.session.commit()
    return jsonify({'success': True, 'archived': True})


# ─── API: Members ────────────────────────────────────────────────────

@app.route('/api/members', methods=['GET'])
def get_members():
    members = FamilyMember.query.order_by(FamilyMember.name).all()
    return jsonify([m.to_dict() for m in members])


@app.route('/api/members', methods=['POST'])
def add_member():
    data = json_body()
    name = clean_text(data.get('name'), '昵称', 50, required=True)
    open_id = clean_text(data.get('wechat_open_id', ''), '微信OpenID', 100)
    notify = validate_boolean(data.get('notify', True), '通知状态')
    member = FamilyMember(name=name, wechat_open_id=open_id, notify=notify, active=True)
    db.session.add(member)
    db.session.commit()
    return jsonify({'success': True, 'member': member.to_dict()})


@app.route('/api/members/<int:member_id>', methods=['PUT'])
def update_member(member_id):
    member = db.get_or_404(FamilyMember, member_id)
    data = json_body()
    if 'name' in data:
        member.name = clean_text(data['name'], '昵称', 50, required=True)
    if 'wechat_open_id' in data:
        member.wechat_open_id = clean_text(data['wechat_open_id'], '微信OpenID', 100)
    if 'notify' in data:
        member.notify = validate_boolean(data['notify'], '通知状态')
    if 'active' in data:
        member.active = validate_boolean(data['active'], '成员状态')
    db.session.commit()
    return jsonify({'success': True, 'member': member.to_dict()})


@app.route('/api/members/<int:member_id>', methods=['DELETE'])
def delete_member(member_id):
    member = db.get_or_404(FamilyMember, member_id)
    member.active = False
    member.notify = False
    db.session.commit()
    return jsonify({'success': True, 'deactivated': True})


# ─── API: Custom Tails ───────────────────────────────────────────────

@app.route('/api/tails', methods=['GET'])
def get_tails():
    tails = CustomTail.query.order_by(CustomTail.id).all()
    return jsonify([t.to_dict() for t in tails])


@app.route('/api/tails', methods=['POST'])
def add_tail():
    data = json_body()
    content = clean_text(data.get('content'), '内容', 200, required=True)
    tail = CustomTail(content=content)
    db.session.add(tail)
    db.session.commit()
    return jsonify({'success': True, 'tail': tail.to_dict()})


@app.route('/api/tails/<int:tail_id>', methods=['PUT'])
def update_tail(tail_id):
    tail = db.get_or_404(CustomTail, tail_id)
    data = json_body()
    if 'content' in data:
        tail.content = clean_text(data['content'], '内容', 200, required=True)
    if 'enabled' in data:
        tail.enabled = validate_boolean(data['enabled'], '启用状态')
    db.session.commit()
    return jsonify({'success': True, 'tail': tail.to_dict()})


@app.route('/api/tails/<int:tail_id>', methods=['DELETE'])
def delete_tail(tail_id):
    tail = db.get_or_404(CustomTail, tail_id)
    db.session.delete(tail)
    db.session.commit()
    return jsonify({'success': True})


@app.route('/api/settings/status')
def settings_status():
    return jsonify({
        'wechat_configured': all([
            app.config.get('WECHAT_APP_ID'),
            app.config.get('WECHAT_APP_SECRET'),
            app.config.get('WECHAT_TEMPLATE_ID'),
        ]),
        'https_cookie': bool(app.config.get('SESSION_COOKIE_SECURE')),
        'upload_limit_mb': app.config.get('MAX_CONTENT_LENGTH', 0) // (1024 * 1024),
    })


@app.route('/api/mobile/config')
def mobile_config():
    """Versioned capabilities contract for native clients."""
    return jsonify({
        'api_version': 1,
        'server_date': date.today().isoformat(),
        'meal_types': list(MEAL_ORDER),
        'upload': {
            'max_bytes': app.config.get('MAX_CONTENT_LENGTH', 0),
            'mime_types': ['image/jpeg', 'image/png', 'image/webp'],
        },
        'features': {
            'orders': True,
            'favorites': True,
            'meal_confirmation': True,
            'recommendations': True,
            'history_clone': True,
            'memories': True,
            'monthly_recap': True,
            'wechat_notification': True,
            'settings_management': True,
        },
    })


# ─── API: WeChat Notification ────────────────────────────────────────

@app.route('/api/notify', methods=['POST'])
def send_notification():
    data = json_body()
    meal_type = validate_meal_type(data.get('meal_type'))
    target_date = clean_text(data.get('date', date.today().isoformat()), '日期', 10, required=True)
    try:
        date.fromisoformat(target_date)
    except ValueError as exc:
        raise ValidationError('日期格式不正确') from exc

    orders = Order.query.filter_by(order_date=target_date, meal_type=meal_type).all()
    if not orders:
        return jsonify({'error': f'该日期没有{meal_type}点餐记录'}), 400

    notify_members = FamilyMember.query.filter_by(notify=True, active=True).all()
    summary = []
    combined_items = OrderedDict()
    for order in orders:
        items = []
        for item in order.items:
            item_data = {'name': item.display_name, 'quantity': item.quantity}
            items.append(item_data)
            combined_items[item.display_name] = combined_items.get(item.display_name, 0) + item.quantity
        summary.append({
            'member': order.member.name,
            'items': items,
            'note': order.note,
        })

    users = [m.wechat_open_id for m in notify_members if m.wechat_open_id]
    if not users:
        return jsonify({'error': '没有已启用且绑定 OpenID 的通知成员'}), 400
    app_id = app.config.get('WECHAT_APP_ID')
    app_secret = app.config.get('WECHAT_APP_SECRET')
    template_id = app.config.get('WECHAT_TEMPLATE_ID')

    if not all([app_id, app_secret, template_id]):
        return jsonify({'error': '微信配置不完整，请在管理页面配置'}), 400

    custom_tails = [t.content for t in CustomTail.query.filter_by(enabled=True).all()]
    try:
        results = wechat.send_to_all(
            app_id,
            app_secret,
            template_id,
            users,
            meal_type,
            target_date,
            summary,
            list(combined_items.items()),
            custom_tails,
        )
    except wechat.WeChatError as exc:
        return jsonify({'error': str(exc)}), 502

    success_count = sum(1 for result in results if result['success'])
    if success_count == len(results):
        new_status = 'sent'
    elif success_count:
        new_status = 'partial'
    else:
        new_status = 'pending'
    for order in orders:
        order.status = new_status
    db.session.commit()

    if not success_count:
        return jsonify({'error': '微信通知发送失败', 'results': results}), 502
    return jsonify({
        'success': success_count == len(results),
        'partial': success_count < len(results),
        'message': f'已成功通知 {success_count}/{len(results)} 人',
        'results': results,
    })


# ─── Run ─────────────────────────────────────────────────────────────

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=False)
