import os
from dotenv import load_dotenv

load_dotenv()


class Config:
    SECRET_KEY = os.getenv('SECRET_KEY', '')
    SQLALCHEMY_DATABASE_URI = os.getenv('DATABASE_URL', 'sqlite:///meal_order.db')
    SQLALCHEMY_TRACK_MODIFICATIONS = False

    # Private app authentication
    APP_PASSWORD = os.getenv('APP_PASSWORD', '')
    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SAMESITE = 'Lax'
    SESSION_COOKIE_SECURE = os.getenv('SESSION_COOKIE_SECURE', 'false').lower() == 'true'
    PERMANENT_SESSION_LIFETIME = 60 * 60 * 24 * 30
    MAX_CONTENT_LENGTH = 8 * 1024 * 1024

    # Trusted Web Activity / Digital Asset Links
    TWA_PACKAGE_ID = os.getenv('TWA_PACKAGE_ID', 'com.starin.qin.deux')
    TWA_SHA256_CERT_FINGERPRINT = os.getenv('TWA_SHA256_CERT_FINGERPRINT', '')

    # WeChat
    WECHAT_APP_ID = os.getenv('WECHAT_APP_ID', '')
    WECHAT_APP_SECRET = os.getenv('WECHAT_APP_SECRET', '')
    WECHAT_TEMPLATE_ID = os.getenv('WECHAT_TEMPLATE_ID', '')
