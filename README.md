# Family Meal Order - 家庭点餐系统

一个漫画风格的家庭点餐系统，支持移动端网页点餐，自定义菜品自动加入菜单，通过微信公众号模板消息发送点餐通知。

## 功能

- 漫画风格 UI，柔和描边与黄色阴影
- 移动端网页点餐，药丸选择器 + 菜品卡片数量控制
- 自定义菜品支持选择分类，点餐后自动加入菜单（含去重）
- 按分类浏览菜品，支持早/午/晚餐
- 菜单管理：添加、编辑、上架/下架（下架不会破坏历史记录）
- 成员管理：添加、编辑、停用/启用，历史订单不会因停用丢失
- 点餐汇总与历史记录，支持成员筛选
- 订单编辑与菜名快照，菜单改名或下架后历史仍保持原样
- 按餐次聚合的微信公众号通知，内置 16 条温馨寄语 + 自定义
- 共享密码登录、会话保护与 CSRF 防护
- 未来日期点餐、早餐/午餐/晚餐数量聚合与一键复刻
- 结合共同收藏和近期记录的随机推荐
- 双人确认：两个人分别盖章后锁定一顿饭
- 个人收藏与共同喜欢
- 吃饭照片日记和月度回忆卡片
- Vue 3 移动端界面，Vite 构建后由 Flask 直接提供
- 漫画气泡 Toast 提示与确认弹窗

## 快速开始

```bash
# 安装依赖
pip install -r requirements.txt

# 复制配置文件
cp .env.example .env
# 编辑 .env，至少设置 SECRET_KEY 和 APP_PASSWORD

# 启动服务
python app.py
```

访问 http://localhost:5000 开始使用。

## 配置

在 `.env` 文件中配置：

| 变量 | 说明 |
|------|------|
| SECRET_KEY | 长随机 Flask 密钥，必须设置 |
| APP_PASSWORD | 两个人共用的登录密码，必须设置 |
| SESSION_COOKIE_SECURE | 通过公网 HTTPS 部署时设为 `true` |
| WECHAT_APP_ID | 微信公众号 AppID |
| WECHAT_APP_SECRET | 微信公众号 AppSecret |
| WECHAT_TEMPLATE_ID | 微信模板消息 ID |

可以用下面的命令生成随机密钥：

```bash
python -c "import secrets; print(secrets.token_hex(32))"
```

已有 SQLite 数据库会在启动时自动增加成员状态和菜名快照字段，并为现有订单回填菜名，无需手动删库。

## 测试

```bash
python -m unittest discover -s tests -v
```

## Vue 前端开发

前端源码位于 `frontend/`。生产环境不需要运行 Node 服务：Vite 会把带哈希的资源构建到 `static/vue/`，并根据构建清单自动生成 Flask 使用的 `templates/app.html`。

源码按职责拆分：`src/pages/` 存放独立页面，`src/components/` 存放通用界面，`src/composables/` 负责共享状态与业务操作，`src/services/` 负责请求。页面采用动态导入，生产构建后形成独立静态 chunk，进入对应页面时按需加载。

前端构建需要 Node.js `20.19+` 或 `22.12+`；当前锁定 Vue `3.5.40`、Vite `8.2.0`，避免后续安装时被 `latest` 意外升级。

```bash
cd frontend
npm install
npm run build
```

提交代码时需要同时提交 `frontend/package-lock.json`、`static/vue/` 和生成后的 `templates/app.html`，这样服务器只安装 Python 依赖也能直接启动。线上只启动 Flask，**不要运行 `npm run dev`**；Vite 开发服务器只用于本机调试，不是生产服务依赖。

照片日记上传文件保存在 `instance/meal_memories/`，该目录不进入 Git，并且照片路由需要登录后才能访问。单张请求最大为 8 MB，支持 JPG、PNG 和 WebP。

## Docker 部署

镜像使用多阶段构建：Node 阶段执行 Vue/Vite 生产构建，Python 阶段只保留 Flask、Gunicorn 和构建后的静态文件。容器运行时不包含 Node 服务，也不会使用 Vite dev server。

```bash
cp .env.example .env
# 修改 .env，至少配置 SECRET_KEY 和 APP_PASSWORD
docker compose up -d --build
```

启动后访问 `http://服务器地址:5000`。Compose 将宿主机端口 `5000` 映射到容器端口 `5000`，数据库和照片保存在 `meal-data` 命名卷中。查看状态和日志：

```bash
docker compose ps
docker compose logs -f meal-app
```

停止服务不会删除数据：

```bash
docker compose down
```

不要在仍需保留数据时执行 `docker compose down -v`，该命令会同时删除 SQLite 数据库和照片卷。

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
- **前端**: Vue 3 + Vite（构建产物嵌入 Flask 模板）
- **字体**: Bangers + Comic Neue (Google Fonts)

## License

GPL v3
