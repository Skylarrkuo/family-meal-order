# 双人份 · Deux

> 两个人，一日三餐，很多很多年。

一个给两个人共同使用的私人点餐与吃饭记录应用。

它不只记录“今天吃什么”，还把共同收藏、双人确认、历史复刻、照片日记和月度回忆放在同一张餐桌上。应用采用 Flask API + Vue 3 前端，Vue 在发布前构建为静态资源，由 Flask 直接提供；生产环境不需要运行 Node 或 Vite dev server。

## 现在可以做什么

### 日常点餐

- 按日期安排早餐、午餐和晚餐，支持未来日期
- 预设菜单与临时自定义菜品混合点餐
- 自定义菜品自动加入菜单，并按名称去重
- 同餐次自动合并菜品和数量，方便准备食材
- 编辑、删除已有订单，按日期快速复刻历史订单
- 菜单改名或下架后，历史订单仍保留当时的菜名快照
- 根据双方收藏和最近 14 天记录进行加权随机推荐

### 两个人的功能

- 每个人维护自己的收藏，两人都收藏后显示为“共同喜欢”
- 一顿饭支持双方分别确认，两人确认后显示为已约定
- 上传 JPG、PNG 或 WebP 吃饭照片并配一句话
- 按月生成回忆卡片，汇总点餐天数、次数、照片和常吃菜品
- 当前操作成员保存在浏览器本地，切换成员无需重复登录

### 使用体验

- 首次进入应用会展示四步聚光灯引导，依次介绍成员身份、日期选择、点餐入口和底部导航
- 完成或跳过引导后会在当前浏览器中记住状态，不会重复打扰
- 随时点击顶部的 `?` 可以重新查看使用引导
- 成员选择使用带头像和选中状态的自定义下拉菜单，并支持点击外部或按 `Esc` 关闭
- 成员、餐次和筛选下拉框共用统一组件，展开面板、选中反馈、键盘操作及移动端体验保持一致

### 管理与通知

- 成员添加、编辑、停用与重新启用
- 菜单添加、编辑、上架与下架
- 成员停用或菜品下架不会破坏历史记录
- 按日期和餐次聚合微信公众号模板通知
- 支持成员 OpenID、通知开关和自定义温馨寄语
- 通知结果区分成功、部分成功和失败

### 隐私与安全

- 共享密码登录，适合部署为仅两个人使用的私人应用
- 登录会话使用 HttpOnly、SameSite Cookie
- 所有写操作进行 CSRF 校验
- 后端校验成员、日期、餐次、菜品、数量和文本长度
- 照片限制为 8 MB，并检查扩展名和文件内容特征
- 照片文件通过登录保护路由访问，不直接暴露上传目录

> 该项目使用一个共享登录密码，不是多租户账号系统。不要把它作为允许陌生用户注册的公开服务。

## 页面

| 地址 | 页面 | 用途 |
| --- | --- | --- |
| `/` | 餐桌 | 日期点餐、餐次汇总、随机推荐、双人确认与通知 |
| `/history` | 历史 | 按月份和成员筛选，复刻过去的一顿 |
| `/menu` | 喜欢 | 个人收藏与共同收藏 |
| `/memories` | 回忆 | 上传和浏览吃饭照片 |
| `/recap` | 月报 | 查看当月回忆卡片 |
| `/admin` | 设置 | 管理成员、菜单、通知和温馨寄语 |

以上登录后页面使用同一套 Vue 应用；Flask 负责登录、API、数据库和静态资源。

## 架构

```mermaid
flowchart LR
    A["Vue 页面与组件"] -->|"npm run build"| B["Vite 静态资源"]
    B --> C["static/vue"]
    B --> D["templates/app.html"]
    C --> E["Flask / Gunicorn"]
    D --> E
    E --> F["SQLite"]
    E --> G["私有照片目录"]
    E --> H["微信公众号 API"]
```

- Vue 页面使用动态导入，生产构建会生成独立页面 chunk
- Vite manifest 用于生成带正确哈希文件名的 Flask 模板
- Flask 启动时创建缺失的数据表，并兼容已有 SQLite 数据库
- Docker 镜像通过多阶段构建生成前端，最终运行镜像只包含 Python 服务

## 推荐：Docker 部署

### 1. 准备配置

```bash
cp .env.example .env
```

至少修改下面两项，不能保留示例值：

```env
SECRET_KEY=请替换为足够长的随机字符串
APP_PASSWORD=请替换为你们的共享登录密码
```

可以生成随机密钥：

```bash
python -c "import secrets; print(secrets.token_hex(32))"
```

### 2. 构建并启动

```bash
docker compose up -d --build
```

访问 `http://服务器地址:5000`。Compose 使用 `5000:5000` 端口映射。

```bash
docker compose ps
docker compose logs -f meal-app
```

### 3. 数据持久化

Docker 将以下内容保存在 `meal-data` 命名卷：

- `/app/instance/meal_order.db`：SQLite 数据库
- `/app/instance/meal_memories/`：照片日记

普通停止不会删除数据：

```bash
docker compose down
```

不要在需要保留数据时执行 `docker compose down -v`，`-v` 会删除数据库和照片所在的命名卷。升级或迁移前建议先备份该卷。

## 本地运行

仓库已经包含构建后的 Vue 静态文件，因此只运行应用时不需要安装 Node.js。

```bash
python -m venv .venv

# Linux / macOS
source .venv/bin/activate

# Windows PowerShell
.venv\Scripts\Activate.ps1

pip install -r requirements.txt
cp .env.example .env
# 编辑 .env，配置 SECRET_KEY 和 APP_PASSWORD
python app.py
```

访问 `http://localhost:5000`。

直接执行 `python app.py` 使用 Flask 内置服务器，只适合本地使用。Docker 镜像使用 Gunicorn 作为生产服务器。

## 环境变量

| 变量 | 必需 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `SECRET_KEY` | 是 | 无 | Flask 会话签名密钥，建议使用 32 字节以上随机值 |
| `APP_PASSWORD` | 是 | 无 | 两个人共用的登录密码 |
| `DATABASE_URL` | 否 | `sqlite:///meal_order.db` | SQLAlchemy 数据库地址；相对 SQLite 路径位于 Flask `instance/` 目录 |
| `SESSION_COOKIE_SECURE` | 否 | `false` | 通过公网 HTTPS 部署时设为 `true` |
| `WECHAT_APP_ID` | 通知功能 | 无 | 微信公众号 AppID |
| `WECHAT_APP_SECRET` | 通知功能 | 无 | 微信公众号 AppSecret |
| `WECHAT_TEMPLATE_ID` | 通知功能 | 无 | 模板消息 ID |

`.env` 已被 Git 和 Docker 构建上下文忽略，不要提交真实密码、密钥或 OpenID。

### 公网部署建议

- 在 Flask/Gunicorn 前使用 Nginx、Caddy 或其他 HTTPS 反向代理
- HTTPS 正常工作后设置 `SESSION_COOKIE_SECURE=true`
- 不要直接公开 SQLite 文件、`instance/` 目录或照片目录
- 定期备份数据库和照片

## Vue 前端开发

前端源码位于 `frontend/`，结构如下：

```text
frontend/
├─ src/
│  ├─ pages/          # 餐桌、历史、收藏、回忆、月报、设置
│  ├─ components/     # 顶部栏、底部导航、订单编辑器、首次使用引导等
│  ├─ composables/    # 共享状态与业务操作
│  ├─ services/       # API 请求与 CSRF 处理
│  ├─ App.vue         # 应用外壳和页面装配
│  └─ style.css       # 全局响应式样式
├─ scripts/           # 根据 Vite manifest 生成 Flask 模板
└─ vite.config.js
```

需要 Node.js `20.19+` 或 `22.12+`。当前锁定 Vue `3.5.40` 和 Vite `8.2.0`。

```bash
cd frontend
npm ci
npm run build
```

`npm run build` 会：

1. 清理并重新生成 `static/vue/`
2. 输出带哈希文件名的 JS、CSS 和页面 chunk
3. 生成 `static/vue/.vite/manifest.json`
4. 根据 manifest 重写 `templates/app.html`

修改前端后，需要同时提交源码、`static/vue/` 和 `templates/app.html`。生产环境只启动 Flask/Gunicorn，不要把 `npm run dev` 当作线上服务。

## 数据库与升级

默认数据库为 `instance/meal_order.db`。应用启动时会：

- 创建缺失的数据表
- 为旧成员表补充启用状态字段
- 为旧订单项补充菜名快照字段
- 使用现有菜单或自定义菜名回填历史快照

这些兼容操作不会主动删除旧订单。尽管如此，升级前仍建议备份 SQLite 文件。

主要数据包括成员、菜单、订单、订单项、收藏、用餐计划、双方确认、照片回忆和自定义寄语。

## 微信模板消息

模板需要提供以下字段：

| 字段 | 内容 |
| --- | --- |
| `date` | 点餐日期 |
| `meal_type` | 早餐、午餐或晚餐 |
| `summary` | 按成员整理的点餐详情 |
| `all_items` | 合并数量后的菜品清单 |
| `tail` | 随机温馨寄语 |

示例模板：

```text
🌿 今日美食播报 🌿
━━━━━━━━━━━━━━
📅 日期：{{date.DATA}}
🍽️ 餐次：{{meal_type.DATA}}
📝 点餐详情：{{summary.DATA}}

🥘 今日全部菜单
━━━━━━━━━━━━━━
{{all_items.DATA}}

💌 温馨寄语
━━━━━━━━━━━━━━
{{tail.DATA}}
```

只有同时满足以下条件的成员才会收到通知：成员处于启用状态、打开通知开关并填写了 OpenID。

## 测试与检查

后端和主要业务流程使用 Python 标准库 `unittest`：

```bash
python -m unittest discover -s tests -v
```

前端生产构建检查：

```bash
cd frontend
npm ci
npm run build
```

测试覆盖登录保护、后端校验、成员停用、菜名快照、订单编辑、未来日期、数量聚合、快捷复刻、随机推荐、共同收藏、双人确认、照片回忆、月度汇总、Vue 路由和静态构建资源。

## Android APK（PWA + TWA）

项目提供 PWA Manifest、根作用域 Service Worker、离线提示页和 Digital Asset Links 接口。Service Worker 只缓存带哈希的 Vue JS/CSS、图标和离线页，不缓存 API、照片、登录页或含 CSRF Token 的动态 HTML。

公网部署时必须使用有效 HTTPS，并配置：

```env
SESSION_COOKIE_SECURE=true
TWA_PACKAGE_ID=按自有域名倒序生成的安卓包名
TWA_SHA256_CERT_FINGERPRINT=release-keystore的SHA-256证书指纹
```

Android 构建工作区和完整签名步骤见 [`mobile/README.md`](mobile/README.md)。由于包名、证书指纹与最终域名互相绑定，必须先部署站点并生成 release keystore，再生成签名 APK。

## 原生 Android 客户端（分阶段替换 TWA）

[`mobile-native/`](mobile-native/) 提供 Kotlin + Jetpack Compose 原生工程，不依赖浏览器或 WebView。已迁移登录、点餐、推荐、收藏、双人确认、通知、历史复刻、月报、照片和完整设置管理；Debug 包可与现有 TWA 并存安装。

## 项目结构

```text
.
├─ app.py                 # Flask 页面、API、安全校验与兼容迁移
├─ models.py              # SQLAlchemy 数据模型
├─ config.py              # 环境配置
├─ wechat.py              # 微信 access token 与模板消息发送
├─ frontend/              # Vue 3 源码和 Vite 构建配置
├─ mobile/                # Bubblewrap / Android TWA 构建工作区
├─ mobile-native/         # Kotlin / Jetpack Compose 原生 Android 客户端
├─ static/vue/            # 已构建的前端静态资源
├─ static/css/login.css   # 登录页样式
├─ templates/app.html     # Vite 构建生成的 Vue 挂载模板
├─ templates/login.html   # Flask 登录模板
├─ tests/                 # 自动化测试
├─ Dockerfile             # Node + Python 多阶段镜像
├─ compose.yaml           # 端口、环境变量与持久化卷
└─ requirements.txt       # Python 依赖
```

## 技术栈

- 后端：Flask 3、Flask-SQLAlchemy、SQLite、Gunicorn
- 前端：Vue 3、Vite 8、原生 Fetch API
- 部署：Docker Compose，多阶段镜像构建
- 外部服务：微信公众号模板消息 API

## License

[GNU General Public License v3.0](LICENSE)
