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

    favorites = db.relationship('MenuFavorite', backref='menu_item', cascade='all,delete-orphan')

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
    active = db.Column(db.Boolean, nullable=False, default=True)
    created_at = db.Column(db.DateTime, default=datetime.now)

    def to_dict(self):
        return {
            'id': self.id,
            'name': self.name,
            'wechat_open_id': self.wechat_open_id,
            'notify': self.notify,
            'active': self.active,
        }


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
    name_snapshot = db.Column(db.String(100), nullable=False, default='')
    quantity = db.Column(db.Integer, default=1)

    menu_item = db.relationship('MenuItem')

    @property
    def display_name(self):
        return self.name_snapshot or (self.menu_item.name if self.menu_item else self.custom_name)

    def to_dict(self):
        return {
            'menu_item_id': self.menu_item_id,
            'custom_name': self.custom_name,
            'name': self.display_name,
            'quantity': self.quantity,
        }


class MenuFavorite(db.Model):
    __tablename__ = 'menu_favorite'
    __table_args__ = (db.UniqueConstraint('member_id', 'menu_item_id', name='uq_member_menu_favorite'),)

    id = db.Column(db.Integer, primary_key=True)
    member_id = db.Column(db.Integer, db.ForeignKey('family_member.id'), nullable=False, index=True)
    menu_item_id = db.Column(db.Integer, db.ForeignKey('menu_item.id'), nullable=False, index=True)
    created_at = db.Column(db.DateTime, default=datetime.now)

    member = db.relationship('FamilyMember', backref=db.backref('menu_favorites', cascade='all,delete-orphan'))

    def to_dict(self):
        return {'member_id': self.member_id, 'menu_item_id': self.menu_item_id}


class MealPlan(db.Model):
    __tablename__ = 'meal_plan'
    __table_args__ = (db.UniqueConstraint('plan_date', 'meal_type', name='uq_meal_plan_slot'),)

    id = db.Column(db.Integer, primary_key=True)
    plan_date = db.Column(db.Date, nullable=False, index=True)
    meal_type = db.Column(db.String(20), nullable=False)
    created_by_id = db.Column(db.Integer, db.ForeignKey('family_member.id'), nullable=False)
    status = db.Column(db.String(20), nullable=False, default='pending')
    created_at = db.Column(db.DateTime, default=datetime.now)

    created_by = db.relationship('FamilyMember')
    confirmations = db.relationship(
        'MealPlanConfirmation', backref='plan', cascade='all,delete-orphan', lazy='selectin'
    )

    def to_dict(self):
        return {
            'id': self.id,
            'date': self.plan_date.isoformat(),
            'meal_type': self.meal_type,
            'created_by_id': self.created_by_id,
            'status': self.status,
            'confirmed_member_ids': [item.member_id for item in self.confirmations],
        }


class MealPlanConfirmation(db.Model):
    __tablename__ = 'meal_plan_confirmation'
    __table_args__ = (db.UniqueConstraint('plan_id', 'member_id', name='uq_plan_member_confirmation'),)

    id = db.Column(db.Integer, primary_key=True)
    plan_id = db.Column(db.Integer, db.ForeignKey('meal_plan.id'), nullable=False, index=True)
    member_id = db.Column(db.Integer, db.ForeignKey('family_member.id'), nullable=False)
    confirmed_at = db.Column(db.DateTime, default=datetime.now)

    member = db.relationship('FamilyMember')


class MealMemory(db.Model):
    __tablename__ = 'meal_memory'

    id = db.Column(db.Integer, primary_key=True)
    memory_date = db.Column(db.Date, nullable=False, index=True)
    meal_type = db.Column(db.String(20), nullable=False)
    caption = db.Column(db.String(300), default='')
    photo_filename = db.Column(db.String(120), nullable=False)
    created_by_id = db.Column(db.Integer, db.ForeignKey('family_member.id'), nullable=False)
    created_at = db.Column(db.DateTime, default=datetime.now)

    created_by = db.relationship('FamilyMember')

    def to_dict(self):
        return {
            'id': self.id,
            'date': self.memory_date.isoformat(),
            'meal_type': self.meal_type,
            'caption': self.caption,
            'photo_url': f'/media/{self.photo_filename}',
            'created_by_id': self.created_by_id,
            'created_by': self.created_by.name if self.created_by else '',
        }
