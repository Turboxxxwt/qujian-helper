# 取件助手

> 取件码自动识别，包裹一眼找到。

一个面向大学生与取件高频用户的极简安卓 App：自动从取件通知和短信里识别取件码，按「区域 → 货架 → 层位」三级定位，到驿站不用翻聊天记录、不用手抄，一眼找到包裹。

**纯本地运行 · 无广告 · 无联网权限 · 数据不上传。**

| 项目 | 信息 |
|---|---|
| 当前版本 | **v4.1**（versionCode 32） |
| 包名 | `com.student.qujian` |
| 系统要求 | Android 8.0（API 26）及以上 |
| 技术栈 | Kotlin · Jetpack Compose · Material 3 |
| 仓库 | https://github.com/Turboxxxwt/qujian-helper |

---

## 下载安装

前往 [Releases 页面](https://github.com/Turboxxxwt/qujian-helper/releases) 下载最新版 APK 直接安装：

- **[Qujian-v4.1.apk](https://github.com/Turboxxxwt/qujian-helper/releases/download/v4.1/Qujian-v4.1.apk)**（Android 8.0+）

每次发版都会在 Releases 提供对应 APK，可覆盖安装升级（签名与历史版本一致）。源码不附带 APK，统一从 Release 下载。

---

## 功能详解

### 1. 取件码自动识别

通过 Android 官方 `NotificationListenerService` 读取**用户主动授权后**的取件通知，自动解析出取件码并落到首页卡片。通知与短信两条通道都能识别，不用再手工抄码。

- 支持拼多多、淘宝、京东、菜鸟等主流平台的取件通知。
- 置信度过滤，无关通知不会误入。
- 识别规则集中在 `core/CodeParser.kt`，新增平台只需补一条规则与对应测试用例。

### 2. 短信库识别

除实时广播外，还能扫描**历史短信**提取取件码（需用户授权短信权限）。这一路专门兼容一加 15 等会拦截静态广播的定制系统——即使实时广播收不到，也能从短信库里把码捞出来。

### 3. 图片识别批量导入

首页支持从相册**一次选择多张截图**，用 ML Kit 中文文字识别（模型内置于 AAR，**纯本地离线**，不依赖 Google Play 服务下载）逐张识别并汇总提取取件码，识别过程中显示「第 x/y 张」进度，多张图片间的相同取件码自动去重。适合一次拿到多张取件通知截图的场景。

### 4. 快递公司识别

识别取件码的同时，可从通知、短信或图片中同步提取对应的**快递公司**（如「中通」），并默认显示在取件码后面，无需额外设置：

- 支持中通、圆通、韵达、申通、顺丰、京东、极兔、EMS、邮政等主流快递公司。
- 真快递公司优先于取件点（菜鸟/丰巢/近邻宝），多条取件码时按各自位置就近匹配，不会串台。

### 5. 三级定位

取件码不只是数字，还会解析出包裹位置，按「**区域 → 货架 → 层位**」三级展示：

```
室内货架区 · 004 货架 · 6 排 6007
```

- 货架号统一为三位数字（如 `004`），避免 `004-6-6007` 与 `04-6-6007` 重复识别。
- 位置按数字自然排序，不看字符串字典序。
- 已修复室内货架区三段码的重复识别问题。

### 6. 身份码一键直达

首页三个快捷入口，一键跳转到各平台的身份码 / 扫码界面：

- 拼多多身份码
- 淘宝身份码
- 微信扫一扫

身份码由各平台账号实时生成、不会出现在通知里，因此 App 只提供直达入口，不读取其内容。

### 7. 桌面长按快捷入口

长按桌面 App 图标（Android 8+），可直接进入「身份码 / 扫一扫」等常用功能，无需先打开 App。已为华为等机型适配多密度图标资源。

### 8. 后台识别保持

常驻前台服务 + 开机自启，未打开 App 也能持续识别取件通知：

- 退出时**只关闭界面并移除最近任务卡片**，后台守护不中断。
- 设置页可开关「后台识别保持功能」。
- 一键跳转电池优化白名单设置，适配华为/荣耀、小米/红米、OPPO/一加/realme、vivo/iQOO、三星、魅族等主流品牌。

### 9. 取件日志

所有识别到的取件码按日期分组记录，长按可删除单条。日志只存本机，随时可查。

### 10. 隐私合规

- 首次启动须阅读并同意《用户使用协议》与许可使用限制声明。
- 数据只存本机（`SharedPreferences` / `DataStore`），不上传、无埋点。
- **不申请网络权限**（`android.permission.INTERNET` 未声明）。
- 短信权限默认关闭，开启后也只解析取件码。

---

## 工作原理

拼多多、淘宝、京东等平台都没有开放取件码接口。本 App 走的是 Android 官方通知监听机制：

- 只读取用户主动授权后、系统推送出来的通知。
- 不反编译、不模拟点击、不读取其他 App 私有数据、不上传任何内容。
- 取件码解析后与本地规则匹配，提取码值与位置信息。

OCR 图片识别同样在本地完成，模型随包内置，不联网、不调用云端接口。

---

## 技术架构

| 层次 | 技术 |
|---|---|
| 语言 | Kotlin 2.0（JVM Target 17） |
| UI | Jetpack Compose + Material 3 + Core Splashscreen |
| 架构组件 | Activity Compose · Lifecycle Runtime KTX · DataStore Preferences |
| 序列化 | Kotlinx Serialization JSON 1.7.3 |
| OCR | ML Kit 中文文字识别 16.0.1（本地离线） |
| 后台 | Foreground Service · BootReceiver · NotificationListenerService |
| 构建 | Gradle Kotlin DSL · compileSdk 35 · targetSdk 35 · minSdk 26 |
| ABI | 仅 `arm64-v8a` / `armeabi-v7a`，剔除 x86 模拟器库以减小体积 |

---

## 项目结构

```
app/src/main/java/com/student/qujian/
├── MainActivity.kt                        # 页面路由 / 用户协议 / 更新公告 / 退出逻辑
├── QujianApp.kt                           # Application 入口
├── model/
│   └── Pickup.kt                          # 取件码数据模型
├── core/
│   ├── CodeParser.kt                      # 取件码解析与三级分类（核心）
│   ├── PickupStore.kt                     # 本地存储与去重
│   ├── AppLinks.kt                        # 身份码跳转 scheme
│   ├── GuardHelper.kt                     # 电池白名单多品牌跳转
│   ├── ShortcutHelper.kt                  # 桌面长按快捷入口
│   ├── ImageRecognizer.kt                 # ML Kit 本地 OCR
│   └── NotificationHelper.kt              # 通知构建
├── service/
│   ├── PickupNotificationListener.kt      # 通知监听服务
│   ├── GuardService.kt                    # 后台常驻服务
│   ├── BootReceiver.kt                    # 开机自启
│   ├── SmsMonitor.kt                      # 短信库扫描
│   └── SmsReceiver.kt                     # 短信实时广播
└── ui/                                    # Compose 界面
    ├── HomeScreen.kt                      # 首页（取件码卡片 / 身份码入口）
    ├── SettingsScreen.kt                  # 设置
    ├── PickupLogScreen.kt                 # 取件日志
    ├── SmsLibraryScreen.kt                # 短信库
    ├── AboutScreen.kt                     # 关于
    ├── FeatureIntroScreen.kt              # 功能介绍
    ├── LegalScreen.kt                     # 用户协议与声明
    ├── FirstRunDialogs.kt                 # 首次启动弹窗
    ├── ReleaseNotes.kt / ReleaseNotesScreen.kt  # 更新公告
    ├── SplashScreen.kt                    # 启动页
    ├── Theme.kt / Motion.kt               # 主题与动效
    └── IosComponents.kt / IosSnackbar.kt  # 通用组件与提示

app/src/test/java/com/student/qujian/core/
└── CodeParserTest.kt                      # 取件码解析单元测试
```

---

## 编译运行

1. 用 Android Studio（Ladybug 或更新版本）打开本目录。
2. 首次打开会自动下载 Gradle 与依赖。
3. 连接手机（开发者选项 + USB 调试），点击运行。

命令行：

```bash
./gradlew assembleDebug   # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew test            # 运行取件码解析器单元测试
```

要求 JDK 17、Android SDK 35。APK 由 Release 统一分发，仓库源码不含构建产物。

---

## 隐私与安全

- **无网络权限**：Manifest 未声明 `INTERNET`，App 无法联网。
- **本地存储**：取件码、设置项只存本机，不上传、不共享。
- **最小权限**：通知监听、短信、自启动均需用户主动授权，可随时在系统设置中关闭。
- **OCR 离线**：文字识别模型随包内置，图片不会离开设备。
- **开源透明**：核心解析逻辑（`CodeParser.kt`）开源可审。

---

## 常见问题

**Q：为什么收不到取件通知？**
A：确认已授予「通知使用权」（系统设置 → 通知 → 通知使用权 → 取件助手），并开启「后台识别保持」。国产机型建议同时把 App 加入电池优化白名单。

**Q：一加手机收不到短信广播怎么办？**
A：使用「短信库识别」功能，从历史短信中扫描提取，不依赖静态广播。

**Q：取件码显示的货架号为什么是三位？**
A：为统一格式、避免 `004` 与 `04` 重复识别，货架号归一化为三位数字。

**Q：退出 App 后还会识别吗？**
A：开启「后台识别保持」后，退出只关闭界面，后台守护继续工作；关闭该开关则退出后停止识别。

**Q：取件码会被上传吗？**
A：不会。App 没有网络权限，所有数据只存本机。

---

## 更新日志

### v4.1（versionCode 32）

- 新增快递公司识别，可从通知、短信或图片中同步提取，并默认显示在取件码后面。
- 图片识别支持一次选择多张照片批量导入，逐张本地识别后汇总去重。

### v4.0（versionCode 31）

- 应用图标全新重绘，iOS 风格圆角轮廓与渐变高光，同步桌面圆形图标。
- 新增首次启动《用户使用协议》与许可使用限制声明。
- 修复室内货架区取件码重复识别，货架号统一三位数字。
- 退出仅关闭界面并移除最近任务卡片，后台守护不受影响。
- 电池优化白名单适配华为/小米/OPPO/vivo/三星/魅族等主流品牌。
- 完善识别能力、隐私合规与功能介绍。

---

## 作者

| 项目 | 信息 |
|---|---|
| 作者 | **Turboxxxwt** |
| GitHub | [@Turboxxxwt](https://github.com/Turboxxxwt) |
| 邮箱 | turboxwt@outlook.com |
| 项目主页 | https://github.com/Turboxxxwt/qujian-helper |

欢迎通过 GitHub [Issues](https://github.com/Turboxxxwt/qujian-helper/issues) 反馈问题或提出建议。

---

> 本 App 仅供个人学习与便利使用，请遵守所在平台的服务条款。
