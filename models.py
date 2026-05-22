from datetime import datetime, date
from flask_sqlalchemy import SQLAlchemy

db = SQLAlchemy()


class MenuItem(db.Model):
    __tablename__ = 'menu_item'
    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(100), nullable=False)
    category = db.Column(db.String(50), nullable=False, default='其他')
    description = db.Column(db.String(200), default='')
    available = db.Column(db.Boolean, default=True)
    created_at = db.Column(db.DateTime, default=datetime.now)

    def to_dict(self):
        return {
            'id': self.id,
            'name': self.name,
            'category': self.category,
            'description': self.description,
            'available': self.available,
        }


class FamilyMember(db.Model):
    __tablename__ = 'family_member'
    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(50), nullable=False)
    wechat_open_id = db.Column(db.String(100), default='')
    notify = db.Column(db.Boolean, default=True)
    created_at = db.Column(db.DateTime, default=datetime.now)

    def to_dict(self):
        return {'id': self.id, 'name': self.name, 'wechat_open_id': self.wechat_open_id, 'notify': self.notify}


class Order(db.Model):
    __tablename__ = 'order'
    id = db.Column(db.Integer, primary_key=True)
    member_id = db.Column(db.Integer, db.ForeignKey('family_member.id'), nullable=False)
    meal_type = db.Column(db.String(20), nullable=False, default='午餐')
    order_date = db.Column(db.Date, nullable=False, default=date.today)
    note = db.Column(db.String(200), default='')
    status = db.Column(db.String(20), default='pending')
    created_at = db.Column(db.DateTime, default=datetime.now)

    member = db.relationship('FamilyMember', backref='orders')
    items = db.relationship('OrderItem', backref='order', cascade='all,delete-orphan')

    def to_dict(self):
        return {
            'id': self.id,
            'member': self.member.name if self.member else '',
            'meal_type': self.meal_type,
            'order_date': self.order_date.isoformat(),
            'note': self.note,
            'status': self.status,
            'items': [item.to_dict() for item in self.items],
        }


class CustomTail(db.Model):
    __tablename__ = 'custom_tail'
    id = db.Column(db.Integer, primary_key=True)
    content = db.Column(db.String(200), nullable=False)
    enabled = db.Column(db.Boolean, default=True)
    created_at = db.Column(db.DateTime, default=datetime.now)

    def to_dict(self):
        return {'id': self.id, 'content': self.content, 'enabled': self.enabled}


class OrderItem(db.Model):
    __tablename__ = 'order_item'
    id = db.Column(db.Integer, primary_key=True)
    order_id = db.Column(db.Integer, db.ForeignKey('order.id'), nullable=False)
    menu_item_id = db.Column(db.Integer, db.ForeignKey('menu_item.id'), nullable=True)
    custom_name = db.Column(db.String(100), default='')
    quantity = db.Column(db.Integer, default=1)

    menu_item = db.relationship('MenuItem')

    def to_dict(self):
        name = self.menu_item.name if self.menu_item else self.custom_name
        return {'name': name, 'quantity': self.quantity}
