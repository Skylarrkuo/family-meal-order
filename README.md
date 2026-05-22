# Family Meal Order - 家庭点餐系统

一个漫画风格的家庭点餐系统，支持移动端网页点餐，自定义菜品自动加入菜单，通过微信公众号模板消息发送点餐通知。

## 功能

- 漫画风格 UI，柔和描边与黄色阴影
- 移动端网页点餐，药丸选择器 + 菜品卡片数量控制
- 自定义菜品支持选择分类，点餐后自动加入菜单（含去重）
- 按分类浏览菜品，支持早/午/晚餐
- 菜单管理：添加、编辑、上架/下架、删除
- 成员管理：添加、编辑昵称与 OpenID、通知开关
- 点餐汇总与历史记录，支持成员筛选
- 微信公众号模板消息通知，内置 16 条温馨寄语 + 自定义
- 漫画气泡 Toast 提示与确认弹窗

## 快速开始

```bash
# 安装依赖
pip install -r requirements.txt

# 复制配置文件
cp .env.example .env
# 编辑 .env 填入微信公众号配置

# 启动服务
python app.py
```

访问 http://localhost:5000 开始使用。

## 配置

在 `.env` 文件中配置：

| 变量 | 说明 |
|------|------|
| SECRET_KEY | Flask 密钥 |
| WECHAT_APP_ID | 微信公众号 AppID |
| WECHAT_APP_SECRET | 微信公众号 AppSecret |
| WECHAT_TEMPLATE_ID | 微信模板消息 ID |

## 微信模板消息格式

模板需要包含以下字段：
- `date` - 日期
- `meal_type` - 餐次
- `summary` - 点餐汇总
- `all_items` - 菜品列表
- `tail` - 温馨寄语

示例:
```json
🌿 今日美食播报 🌿
━━━━━━━━━━━━━━
📅 日期：{{date.DATA}}
🍽️ 餐次：{{meal_type.DATA}}
📝 点餐详情：{{summary.DATA}}

🥘 今日全部菜单
━━━━━━━━━━━━━━
> {{all_items.DATA}}

💌 温馨寄语
━━━━━━━━━━━━━━
> {{tail.DATA}}
```

## 技术栈

- **后端**: Flask + SQLAlchemy + SQLite
- **前端**: Jinja2 模板 + 原生 CSS/JS
- **字体**: Bangers + Comic Neue (Google Fonts)

## License

GPL v3
