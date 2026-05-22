from flask import Flask, render_template, request, jsonify
from datetime import date, datetime
from sqlalchemy import func
from config import Config
from models import db, MenuItem, FamilyMember, Order, OrderItem, CustomTail
import wechat

app = Flask(__name__)
app.config.from_object(Config)
db.init_app(app)

with app.app_context():
    db.create_all()


# ─── Pages ───────────────────────────────────────────────────────────

@app.route('/')
def index():
    members = FamilyMember.query.order_by(FamilyMember.name).all()
    categories = (
        db.session.query(MenuItem.category)
        .filter_by(available=True)
        .distinct()
        .all()
    )
    categories = [c[0] for c in categories]
    menu_items = MenuItem.query.filter_by(available=True).order_by(MenuItem.category, MenuItem.name).all()
    return render_template('index.html', members=members, categories=categories, menu_items=menu_items)


@app.route('/menu')
def menu_page():
    items = MenuItem.query.order_by(MenuItem.category, MenuItem.name).all()
    return render_template('menu.html', items=items)


@app.route('/summary')
def summary_page():
    today = request.args.get('date', date.today().isoformat())
    orders = Order.query.filter_by(order_date=today).all()
    return render_template('summary.html', orders=orders, selected_date=today)


@app.route('/history')
def history_page():
    member_id = request.args.get('member_id', type=int)
    page = request.args.get('page', 1, type=int)
    query = Order.query
    if member_id:
        query = query.filter_by(member_id=member_id)
    pagination = query.order_by(Order.order_date.desc(), Order.created_at.desc()).paginate(page=page, per_page=20)
    members = FamilyMember.query.order_by(FamilyMember.name).all()
    return render_template('history.html', pagination=pagination, members=members, selected_member=member_id)


@app.route('/admin')
def admin_page():
    members = FamilyMember.query.order_by(FamilyMember.name).all()
    tails = CustomTail.query.order_by(CustomTail.id).all()
    config = {
        'wechat_app_id': app.config.get('WECHAT_APP_ID', ''),
        'wechat_app_secret': '***' if app.config.get('WECHAT_APP_SECRET') else '',
        'wechat_template_id': app.config.get('WECHAT_TEMPLATE_ID', ''),
    }
    return render_template('admin.html', members=members, tails=tails, config=config)


# ─── API: Orders ─────────────────────────────────────────────────────

@app.route('/api/orders', methods=['POST'])
def create_order():
    data = request.get_json()
    member_id = data.get('member_id')
    meal_type = data.get('meal_type', '午餐')
    note = data.get('note', '')
    items = data.get('items', [])

    if not member_id or not items:
        return jsonify({'error': '请选择点餐人和菜品'}), 400

    order = Order(
        member_id=member_id,
        meal_type=meal_type,
        order_date=date.today(),
        note=note,
    )
    for item in items:
        if item.get('menu_item_id'):
            order.items.append(OrderItem(menu_item_id=item['menu_item_id'], quantity=item.get('quantity', 1)))
        elif item.get('custom_name'):
            custom_name = item['custom_name'].strip()
            existing = MenuItem.query.filter(
                func.lower(MenuItem.name) == func.lower(custom_name)
            ).first()
            if existing:
                order.items.append(OrderItem(
                    menu_item_id=existing.id,
                    custom_name=custom_name,
                    quantity=item.get('quantity', 1)
                ))
            else:
                new_menu_item = MenuItem(
                    name=custom_name,
                    category=item.get('category', '一道菜'),
                    available=True
                )
                db.session.add(new_menu_item)
                db.session.flush()
                order.items.append(OrderItem(
                    menu_item_id=new_menu_item.id,
                    custom_name=custom_name,
                    quantity=item.get('quantity', 1)
                ))

    db.session.add(order)
    db.session.commit()
    return jsonify({'success': True, 'order': order.to_dict()})


@app.route('/api/orders/summary')
def order_summary():
    today = request.args.get('date', date.today().isoformat())
    orders = Order.query.filter_by(order_date=today).all()
    return jsonify([o.to_dict() for o in orders])


@app.route('/api/orders/<int:order_id>/delete', methods=['POST'])
def delete_order(order_id):
    order = Order.query.get_or_404(order_id)
    db.session.delete(order)
    db.session.commit()
    return jsonify({'success': True})


# ─── API: Menu ───────────────────────────────────────────────────────

@app.route('/api/menu', methods=['GET'])
def get_menu():
    items = MenuItem.query.order_by(MenuItem.category, MenuItem.name).all()
    return jsonify([i.to_dict() for i in items])


@app.route('/api/menu', methods=['POST'])
def add_menu_item():
    data = request.get_json()
    name = data.get('name', '').strip()
    if not name:
        return jsonify({'error': '菜名不能为空'}), 400
    item = MenuItem(
        name=name,
        category=data.get('category', '其他'),
        description=data.get('description', ''),
    )
    db.session.add(item)
    db.session.commit()
    return jsonify({'success': True, 'item': item.to_dict()})


@app.route('/api/menu/<int:item_id>', methods=['PUT'])
def update_menu_item(item_id):
    item = MenuItem.query.get_or_404(item_id)
    data = request.get_json()
    if 'name' in data:
        item.name = data['name']
    if 'category' in data:
        item.category = data['category']
    if 'description' in data:
        item.description = data['description']
    if 'available' in data:
        item.available = data['available']
    db.session.commit()
    return jsonify({'success': True, 'item': item.to_dict()})


@app.route('/api/menu/<int:item_id>', methods=['DELETE'])
def delete_menu_item(item_id):
    item = MenuItem.query.get_or_404(item_id)
    db.session.delete(item)
    db.session.commit()
    return jsonify({'success': True})


# ─── API: Members ────────────────────────────────────────────────────

@app.route('/api/members', methods=['GET'])
def get_members():
    members = FamilyMember.query.order_by(FamilyMember.name).all()
    return jsonify([m.to_dict() for m in members])


@app.route('/api/members', methods=['POST'])
def add_member():
    data = request.get_json()
    name = data.get('name', '').strip()
    if not name:
        return jsonify({'error': '昵称不能为空'}), 400
    member = FamilyMember(name=name, wechat_open_id=data.get('wechat_open_id', ''), notify=data.get('notify', True))
    db.session.add(member)
    db.session.commit()
    return jsonify({'success': True, 'member': member.to_dict()})


@app.route('/api/members/<int:member_id>', methods=['PUT'])
def update_member(member_id):
    member = FamilyMember.query.get_or_404(member_id)
    data = request.get_json()
    if 'name' in data:
        member.name = data['name']
    if 'wechat_open_id' in data:
        member.wechat_open_id = data['wechat_open_id']
    if 'notify' in data:
        member.notify = data['notify']
    db.session.commit()
    return jsonify({'success': True, 'member': member.to_dict()})


@app.route('/api/members/<int:member_id>', methods=['DELETE'])
def delete_member(member_id):
    member = FamilyMember.query.get_or_404(member_id)
    db.session.delete(member)
    db.session.commit()
    return jsonify({'success': True})


# ─── API: Custom Tails ───────────────────────────────────────────────

@app.route('/api/tails', methods=['GET'])
def get_tails():
    tails = CustomTail.query.order_by(CustomTail.id).all()
    return jsonify([t.to_dict() for t in tails])


@app.route('/api/tails', methods=['POST'])
def add_tail():
    data = request.get_json()
    content = data.get('content', '').strip()
    if not content:
        return jsonify({'error': '内容不能为空'}), 400
    tail = CustomTail(content=content)
    db.session.add(tail)
    db.session.commit()
    return jsonify({'success': True, 'tail': tail.to_dict()})


@app.route('/api/tails/<int:tail_id>', methods=['PUT'])
def update_tail(tail_id):
    tail = CustomTail.query.get_or_404(tail_id)
    data = request.get_json()
    if 'content' in data:
        tail.content = data['content']
    if 'enabled' in data:
        tail.enabled = data['enabled']
    db.session.commit()
    return jsonify({'success': True, 'tail': tail.to_dict()})


@app.route('/api/tails/<int:tail_id>', methods=['DELETE'])
def delete_tail(tail_id):
    tail = CustomTail.query.get_or_404(tail_id)
    db.session.delete(tail)
    db.session.commit()
    return jsonify({'success': True})


# ─── API: WeChat Notification ────────────────────────────────────────

@app.route('/api/notify', methods=['POST'])
def send_notification():
    data = request.get_json()
    meal_type = data.get('meal_type', '午餐')
    target_date = data.get('date', date.today().isoformat())

    orders = Order.query.filter_by(order_date=target_date).all()
    if not orders:
        return jsonify({'error': '该日期没有点餐记录'}), 400

    # 构建汇总
    notify_members = FamilyMember.query.filter_by(notify=True).all()
    summary = []
    for order in orders:
        items = [item.to_dict()['name'] for item in order.items]
        summary.append({
            'member': order.member.name,
            'items': items,
            'note': order.note,
        })

    users = [m.wechat_open_id for m in notify_members if m.wechat_open_id]
    app_id = app.config.get('WECHAT_APP_ID')
    app_secret = app.config.get('WECHAT_APP_SECRET')
    template_id = app.config.get('WECHAT_TEMPLATE_ID')

    if not all([app_id, app_secret, template_id]):
        return jsonify({'error': '微信配置不完整，请在管理页面配置'}), 400

    custom_tails = [t.content for t in CustomTail.query.filter_by(enabled=True).all()]
    results = wechat.send_to_all(app_id, app_secret, template_id, users, meal_type, target_date, summary, custom_tails)

    # 标记已发送
    for order in orders:
        order.status = 'sent'
    db.session.commit()

    return jsonify({'success': True, 'results': results})


# ─── Run ─────────────────────────────────────────────────────────────

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
