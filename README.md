# 取件助手

> 取件码自动识别，包裹一眼找到。

一个面向大学生与取件高频用户的极简安卓 App：自动从取件通知和短信里识别取件码，按「区域 → 货架 → 层位」三级定位，到驿站不用翻聊天记录、不用手抄，一眼找到包裹。

**纯本地运行 · 无广告 · 无联网权限 · 数据不上传。**

| 项目 | 信息 |
|---|---|
| 当前版本 | **v5.0**（versionCode 41） |
| 包名 | `com.student.qujian` |
| 系统要求 | Android 8.0（API 26）及以上 |
| 技术栈 | Kotlin · Jetpack Compose · Material 3 |
| 仓库 | https://github.com/Turboxxxwt/qujian-helper |

---

## 下载安装

前往 [Releases 页面](https://github.com/Turboxxxwt/qujian-helper/releases) 下载最新版 APK 直接安装：

- **[Qujian-v5.0.apk](https://github.com/Turboxxxwt/qujian-helper/releases/download/v5.0/Qujian-v5.0.apk)**（Android 8.0+）

每次发版都会在 Releases 提供对应 APK，可覆盖安装升级（签名与历史版本一致）。源码不附带 APK，统一从 Release 下载。

---

## 功能详解

### 1. 取件码自动识别

通过 Android 官方 `NotificationListenerService` 读取**用户主动授权后**的取件通知，自动解析出取件码并落到首页卡片。通知、短信两条通道都能识别，不用再手工抄码。

- 支持拼多多、淘宝、京东、菜鸟、近邻宝等主流平台的取件通知。
- OCR 鲁棒性增强：兼容全角数字、「取件码」被拆字、数字被空格切开、O/0 与 l/1 混淆等变体，并有裸码兜底——即使截图里「取件码」三字没识别出来，加粗的码值也能入库。
- 置信度过滤，无关通知不会误入。
- 识别规则集中在 `core/CodeParser.kt`，新增平台只需补一条规则与对应测试用例。

### 2. 历史短信扫描

首页「扫描短信」可按需补扫最近 1/3/7 天或指定日期之前的历史短信，从中提取取件码（需用户授权短信权限）。这一路专门兼容一加 15 等会拦截静态广播的定制系统——即使实时广播收不到，也能从系统短信里把码捞出来。

### 3. 自定义识别规则

各驿站短信模板千差万别，内置规则难免漏识别。遇到识别不出来的短信时：

- 粘贴一条失败的短信原文，填入正确取件码，App 自动提炼关键词锚点生成匹配规则。
- 也支持高级模式直接编辑正则表达式，并可实时预览能否抓回正确取件码。
- 规则支持启用开关、编辑、删除，纯本地保存，优先级高于内置规则，同类文案即可识别。

### 4. 图片识别批量导入

首页支持从相册**一次选择多张截图**，用 ML Kit 中文文字识别（模型内置于 AAR，**纯本地离线**，不依赖 Google Play 服务下载）逐张识别并汇总提取取件码，识别过程中显示「第 x/y 张」进度，多张图片间的相同取件码自动去重。适合一次拿到多张取件通知截图的场景。

### 5. 快递公司识别

识别取件码的同时，可从通知、短信或图片中同步提取对应的**快递公司**（如「中通」），并默认显示在取件码后面，无需额外设置：

- 支持中通、圆通、韵达、申通、顺丰、京东、极兔、EMS、邮政等主流快递公司。
- 真快递公司优先于取件点（菜鸟/丰巢/近邻宝），多条取件码时按各自位置就近匹配，不会串台。

### 6. 三级定位

取件码不只是数字，还会解析出包裹位置，按「**区域 → 货架 → 层位**」三级展示：

```
室内货架区 · 004 货架 · 6 排 6007
```

- 货架号统一为三位数字（如 `004`），避免 `004-6-6007` 与 `04-6-6007` 重复识别。
- 近邻宝「3号柜 · D23」等柜号多级定位也能正确解析。
- 位置按数字自然排序，不看字符串字典序（2 号柜排在 10 号柜前）。

### 7. 一键分享取件码

取件列表每条都带分享按钮，也支持「分享全部」，通过系统分享面板发给好友，方便代取。分享内容**仅含取件码、位置与快递公司**，不含商品信息、快递单号、原始短信或身份码，代取更安心。

### 8. 桌面小组件

标准安卓 AppWidget 机制，显示待取包裹数量与最近三条取件码，点击整张卡片直达 App，数据随取件码增删实时刷新。适配 ColorOS（OPPO/一加/realme）、EMUI、MIUI、FuntouchOS 等主流 ROM。添加方式：桌面空白处长按 → 添加小组件/插件 → 找到「取件助手」拖到桌面；详细引导见 App 内「设置 → 功能介绍 → 桌面小组件」。

### 9. 后台实时守护

开启后通过前台常驻服务提升进程优先级，让「不打开 App 也能实时识别取件通知与短信」在多数机型上成立；支持开机自启与回到前台自动补拉，并提供电池优化白名单引导。

- 常驻通知**只显示待取包裹数量，不显示具体取件码**，避免锁屏或下拉通知栏时泄露取件信息。
- 点击通知直达取件助手，也可在通知栏直接点「关闭守护」。
- 入口：设置 → 取件来源 → 后台识别保持功能。

### 10. 主题与外观

设置 → 外观可切换**跟随系统 / 浅色 / 深色**三种模式，切换即时生效，覆盖全 App 界面与桌面小组件。

### 11. 取件管理与日志

- 完成取件只需点击对勾，并弹出二次确认，避免误触；确认后自动归档到取件日志，可用 Snackbar「撤销」。
- 取件日志支持长按删除单条记录；新增取件码时会比对日志，对曾取过的码给出提醒，避免重复取件。

### 12. 功能介绍

设置中的功能介绍做成「一本书」：先有目录，点击章节跳转，逐章详解身份码、自动识别、手动获取、取件管理、自定义规则、后台守护、桌面小组件、外观与隐私等全部功能，支持上一章/下一章翻阅。

---

## 编译运行

1. 用 Android Studio（Ladybug 或更新版本）打开本目录。
2. 首次打开会自动下载 Gradle 与依赖。
3. 连接手机（开发者选项 + USB 调试），点击运行。

命令行：

```bash
./gradlew assembleDebug   # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew test            # 运行单元测试
```

要求 JDK 17、Android SDK 35。APK 由 Release 统一分发，仓库源码不含构建产物。

---

## 项目结构

```
app/src/main/java/com/student/qujian/
├── MainActivity.kt                        # 导航与页面路由
├── core/
│   ├── CodeParser.kt                      # 取件码解析核心（正则/置信度/OCR 归一化）
│   ├── CustomRuleGenerator.kt             # 从失败样例自动生成识别规则
│   ├── PickupStore.kt                     # 本地数据仓库（StateFlow + SharedPreferences）
│   ├── ShareHelper.kt                     # 取件码分享文本构建
│   ├── NotificationHelper.kt / ImageRecognizer.kt / AppLinks.kt / GuardHelper.kt / ShortcutHelper.kt
├── model/
│   ├── Pickup.kt / PickupLog.kt           # 取件码与日志模型
│   ├── CustomRule.kt / ThemeMode.kt       # 自定义规则与主题模式
├── service/
│   ├── PickupNotificationListener.kt      # 通知监听服务
│   ├── GuardService.kt                    # 后台常驻服务与通知
│   ├── PickupWidgetProvider.kt            # 桌面小组件
│   ├── BootReceiver.kt / SmsMonitor.kt / SmsReceiver.kt
└── ui/
    ├── HomeScreen.kt / SettingsScreen.kt / SourceSettingsScreen.kt
    ├── FeatureIntroScreen.kt / CustomRuleScreen.kt
    ├── PickupLogScreen.kt / AboutScreen.kt / LegalScreen.kt
    ├── FirstRunDialogs.kt / ReleaseNotes.kt / ReleaseNotesScreen.kt / SplashScreen.kt
    ├── Theme.kt / Motion.kt / BouncyButtons.kt / IosComponents.kt / IosSnackbar.kt
app/src/test/java/com/student/qujian/core/
├── CodeParserTest.kt / CustomRuleTest.kt / ShareHelperTest.kt
```

---

## 隐私与安全

- **无网络权限**：Manifest 未声明 `INTERNET`，App 无法联网。
- **本地存储**：取件码、设置项、自定义规则只存本机，不上传、不共享。
- **最小权限**：通知监听、短信、自启动均需用户主动授权，可随时在系统设置中关闭。
- **分享过滤**：分享取件码时只含码值、位置、快递公司，不含商品、单号或原始短信。
- **通知脱敏**：后台常驻通知只显示待取数量，不显示具体取件码。
- **OCR 离线**：文字识别模型随包内置，图片不会离开设备。
- **开源透明**：核心解析逻辑（`CodeParser.kt`）开源可审。

---

## 常见问题

**Q：为什么收不到取件通知？**
A：确认已授予「通知使用权」（系统设置 → 通知 → 通知使用权 → 取件助手），并开启「后台识别保持」。国产机型建议同时把 App 加入电池优化白名单。

**Q：一加手机收不到短信广播怎么办？**
A：用首页「扫描短信」从系统短信中扫描提取，不依赖静态广播；也可开启通知读取走通知通道。

**Q：某条取件短信总是识别不出来？**
A：用「设置 → 识别规则」粘贴失败短信与正确取件码，App 会自动生成一条专属规则，之后同类文案即可识别。

**Q：取件码显示的货架号为什么是三位？**
A：为统一格式、避免 `004` 与 `04` 重复识别，货架号归一化为三位数字。

**Q：退出 App 后还会识别吗？**
A：开启「后台识别保持」后，退出只关闭界面，后台守护继续工作；关闭该开关则退出后停止识别。

**Q：取件码会被上传吗？**
A：不会。App 没有网络权限，所有数据只存本机。

---

## 更新日志

### v5.0（versionCode 41）
- 动效全面升级：全 App 按钮统一接入弹性缩放 + 轻触觉反馈；页面进出改为物理弹簧转场，加入轻微缩放淡入层次。

### v4.9（versionCode 40）
- 设置板块按「功能介绍 → 更新公告 → 外观 → 取件来源 → 识别规则 → 取件日志 → 关于APP」依次排开。

### v4.8（versionCode 39）
- 修复返回动画中间态两页露半屏与层级抖动，改为更流畅的覆盖式整屏转场。

### v4.7（versionCode 38）
- 移除短信库；取件完成改为对勾点击 + 二次确认。
- 通知栏只显示待取数量、不显示具体取件码；桌面小组件保留但不再在设置中单独显示。
- 功能介绍书籍化（目录 + 章节），设置板块重新排列。

### v4.6（versionCode 37）
- 一键分享取件码（单条与全部，隐私过滤）。
- 主题模式：跟随系统 / 浅色 / 深色。
- 后台守护常驻通知显示待取数量，点击直达，通知栏可直接关闭守护。

### v4.5（versionCode 36）
- 自定义识别规则：从失败样例自动生成规则，优先级高于内置。
- 桌面小组件，适配 ColorOS/EMUI/MIUI 等主流 ROM。

### v4.4（versionCode 35）
- 修复通知读取权限状态显示异常，返回前台实时刷新真实授权状态。

### v4.3（versionCode 34）
- OCR 能力系统增强：全角/拆字/空格/混淆字符兼容，新增裸码兜底，近邻宝「3号柜·D23」多级定位。

### v4.2（versionCode 33）
- 修复近邻宝「【3号柜】包裹柜D23号格口」三级定位识别。

### v4.1（versionCode 32）
- 新增快递公司识别，默认显示在取件码后。
- 图片识别支持一次选择多张批量导入、去重。

完整的逐版本公告见 App 内「设置 → 更新公告」。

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
