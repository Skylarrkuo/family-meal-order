# 双人份原生 Android 客户端

`mobile-native/` 是逐步替代 `mobile/` TWA 的 Kotlin + Jetpack Compose 工程。它直接调用现有 Flask API，不依赖 Chrome、Edge、WebView 或 Digital Asset Links。

## 当前阶段：完整业务迁移

已完成：

- 原生 Compose 品牌主题、启动页和安全区适配
- JSON 登录、Session Cookie 持久化、CSRF Header
- 冷启动会话恢复、会话过期返回登录页
- 日期切换、身份选择、随机推荐、点餐新增/编辑/删除
- 菜品收藏、共同喜欢、双人确认和微信通知
- 历史筛选、快捷复刻和月度明信片
- 系统相机、Photo Picker、8 MB/格式校验、照片上传与删除
- 成员、菜单、通知状态和温馨寄语完整管理
- 餐桌、喜欢、历史、回忆、设置五栏原生导航
- 原生退出登录和网络失败重试

发布前待完成：

1. 在生产服务部署最新原生认证和能力契约
2. 真机业务回归与 UI 自动化
3. 使用原 TWA release keystore 签名
4. `versionCode=2` 覆盖升级验证

## 构建

需要 JDK 17 和 Android SDK 36：

```powershell
cd mobile-native
./gradlew.bat :app:assembleDebug
```

Debug 包名为 `com.starin.qin.deux.native`，可与现有 TWA 同时安装。输出：

```text
app/build/outputs/apk/debug/app-debug.apk
```

Release 包名仍为 `com.starin.qin.deux`，`versionCode=2`。正式替换 TWA 时必须使用原 TWA 的同一 release keystore 签名，否则 Android 不允许覆盖安装。

## 服务端契约

原生认证新增以下端点：

- `GET /api/auth/session`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/mobile/config`

客户端先读取 Session/CSRF，再用 `X-CSRF-Token` 登录。能力接口提供 API 版本、服务器日期、上传上限/格式和功能开关。其余业务 API 与数据库模型均未改变。
