# 双人份 Android TWA

这个目录是 Android 签名 APK 的构建工作区。业务代码仍由公网 HTTPS 上的 Flask/Vue 应用提供，TWA 通过 Digital Asset Links 验证域名与 APK 的归属关系。

## 前置条件

1. 将网站部署到 `https://dc.starin.top`，并确认以下地址无需登录即可访问：
   - `https://dc.starin.top/manifest.webmanifest`
   - `https://dc.starin.top/sw.js`
   - `https://dc.starin.top/offline`
2. 安装 Node.js 20+。Bubblewrap 第一次运行时可代为安装兼容的 JDK 和 Android SDK。
3. 本项目包名固定为 `com.starin.qin.deux`。

## 生成 Android 工程

```powershell
cd mobile
npm ci
npm run update
```

如果新版网站还没有部署，可以启动本地 Flask 后执行：

```powershell
$env:TWA_ASSET_BASE_URL='http://127.0.0.1:5000'
npm run generate
```

此变量只决定生成阶段从哪里读取 Manifest 和图标；APK 的实际运行地址仍固定为 `https://dc.starin.top/`。

生成后的普通 Android/Gradle 工程可以提交，但 keystore、密码、`.bubblewrap/`、构建目录、APK 和 AAB 已由仓库 `.gitignore` 排除。

## 配置 Digital Asset Links

首次创建独立 release keystore，并将签名指纹同步到本地 `.env`：

```powershell
npm run signing:create
npm run assetlinks:sync
```

签名材料保存在仓库外的 `C:\Users\ZYSJ\Desktop\SK\family-meal-order-signing`。请把其中的 keystore 和恢复文件一起迁移到密码管理器或离线备份。

从 release keystore 读取 SHA-256 证书指纹：

```powershell
keytool -list -v -keystore C:\安全目录\deux-release.jks -alias deux
```

将完全一致的包名和指纹写入服务器 `.env`：

```env
SESSION_COOKIE_SECURE=true
TWA_PACKAGE_ID=com.starin.qin.deux
TWA_SHA256_CERT_FINGERPRINT=AA:BB:CC:...
```

重启服务后访问 `https://dc.starin.top/.well-known/assetlinks.json`，确认返回的包名和指纹与 APK 一致。验证失败时应用会退化为带地址栏的 Custom Tab。

## 构建与安装

```powershell
npm run build:signed
npm run install:device
```

签名 APK 输出为 `mobile/release/deux-1.0.0.apk`。只把 APK 私下发给两位使用者，不要分发 keystore 或密码。安卓侧载时需要允许当前文件管理器或浏览器“安装未知应用”。

后续升级必须使用同一 keystore，并依次增加 `versionCode`；第二版至少改为 `versionCode=2`。keystore 丢失后无法覆盖安装旧版本，因此必须制作离线备份。
