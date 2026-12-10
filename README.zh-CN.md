# Clock · 常亮时钟

[English](README.md) · **简体中文**

[![Build](https://github.com/GJR787878/Clock/actions/workflows/build-android.yml/badge.svg)](https://github.com/GJR787878/Clock/actions/workflows/build-android.yml)
[![Release](https://img.shields.io/github/v/release/GJR787878/Clock?color=4C8DFF)](https://github.com/GJR787878/Clock/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Android 12+](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84)
![APK ~1.0 MB](https://img.shields.io/badge/APK-1.0%20MB-4C8DFF)
![Languages 68](https://img.shields.io/badge/languages-68-8A63D2)

把一台闲置的旧手机或旧平板，变成**床头钟、厨房钟或工位信息屏**：全屏、常亮、零权限、约 1 MB。

![Clock](docs/banner.svg)

## 特性

- **屏幕常亮**：窗口 `FLAG_KEEP_SCREEN_ON` 与布局 `keepScreenOn` 双保险，并且刻意没有关闭入口——这就是它存在的意义。
- **全屏沉浸**：隐去状态栏与导航栏，从边缘上滑可临时调出，切回前台自动重新隐藏。
- **字号就地调节**：点主界面的时间，时间下方浮出滑块，拖动即时生效，停手 5 秒收起。滑块与交换箭头常驻占位，出现时不推挤时间，也不遮挡任何文字。
- **表盘 / 数字互换**：中间的圆形玻璃箭头一点就换位，竖屏上下换、横屏左右换，状态持久化。
- **日间 / 夜间 / 自动**：自动模式在 21:00–07:00 切夜间；两套配色都单独做过对比度。
- **24 / 12 小时制**：12 小时制的「上午 / 下午」独立成行，不挤主时间串，字号不会跳变。
- **日期随语言**：用系统 `DateFormat.FULL`，中文「2026年12月9日星期三」、英文「Tuesday, December 9, 2026」、俄文「вторник, 9 декабря 2026 г.」。
- **平板适配**：`sw600dp` 横屏左右排布、`sw600dp-port` 竖屏上下排布，内容宽度上限 760dp，设置页在平板上是右侧滑入面板。
- **防烧屏**：每分钟把内容偏移 1–3dp，减轻 OLED 长期静止的残影。
- **亮度**：可跟随系统，也可自定义 10–100%，边拖边生效。

## 环境要求

| 项目 | 值 |
| --- | --- |
| 包名 | `com.gjr.clock` |
| minSdk | 31（Android 12） |
| targetSdk / compileSdk | 34 |
| 体积 | 约 1.0 MB（R8 + 资源收缩） |
| 权限 | **无**——不联网、不读存储、不要定位 |
| 签名 | 所有版本共用同一把证书，SHA-256 `3D:BB:9D:BD:C0:9F:C1:10:57:07:3F:DE:86:3B:72:01:74:C9:67:CF:DC:52:79:E0:9F:7C:88:A7:CD:9B:F1:5E` |

## 下载

最新版在 [Releases](https://github.com/GJR787878/Clock/releases/latest)，直接装即可。所有版本共用同一把签名证书，**覆盖升级不需要卸载**。

## 界面语言

内置 **68 种**，跟随系统语言自动切换；Android 13+ 也能在「设置 → 应用 → 时钟 → 语言」里单独指定。

<details>
<summary>展开完整语言列表</summary>

中文、English、日本語、한국어、Русский、Українська、Français、Deutsch、Español、Português、Italiano、Nederlands、Polski、Čeština、Slovenčina、Magyar、Română、Български、Ελληνικά、Türkçe、العربية、فارسی、עברית、हिन्दी、বাংলা、اردو、தமிழ்、తెలుగు、മലയാളം、ಕನ್ನಡ、मराठी、ગુજરાતી、ਪੰਜਾਬੀ、नेपाली、සිංහල、ไทย、Tiếng Việt、Bahasa Indonesia, Bahasa Melayu、Filipino、ខ្មែរ、ລາວ、မြန်မာ、ქართული、Հայերեն、Azərbaycan、Қазақша、Oʻzbekcha、Кыргызча、Монгол、Kiswahili、አማርኛ、Afrikaans、Shqip、Hrvatski、Српски、Slovenščina、Lietuvių、Latviešu、Eesti、Suomi、Svenska、Norsk bokmål、Dansk、Íslenska、Català、Galego、Euskara

</details>

## 构建

推送 `main` 由 GitHub Actions 自动编译；打 `v*` tag 会自动发布 Release。

```bash
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

CI 从仓库 Secrets 还原固定 keystore 签名，并在打包后断言证书指纹，防止签名漂移导致用户无法覆盖升级。

本地没有 keystore 时只能出 debug 签名包，仅供联调。**正式包请走 tag 流水线，且 `versionCode` 每次必须递增**——不递增的话 Android 会当成全新安装，而不是升级。

## 项目结构

```
app/                              应用模块（Java，无 Kotlin、无 Compose）
├── ClockActivity.java            主界面：时钟渲染、临时控件显隐、表盘与时间互换
├── SettingsActivity.java         设置页：手机二级页 / 平板右侧滑入面板
├── ClockSettings.java            偏好存取与取值范围
├── TimeFormatter.java            时间与日期格式化（随系统语言）
├── TimeTextFitter.java           严格按滑块值渲染，宽度不够只压窄字宽
├── GlassClockFaceView.java       自绘玻璃表盘
└── res/layout*                   layout / layout-land / layout-sw600dp / layout-sw600dp-port
    res/values/                   英文兜底
    res/values-<68 种语言>/       各语言文案
    res/xml/locales_config.xml    Android 13+ 应用语言清单
glassbutton/                      GlassButtons 组件库，源码内联（10 个类）
docs/banner.svg                   README 横幅
```

## 设计取舍

- **不推挤时间**：字号滑块与交换箭头常驻布局，只在 `VISIBLE` / `INVISIBLE` 之间切换。`INVISIBLE` 仍占位，所以出现和消失都不改变布局，代价是表盘与时间之间保留一个空档。
- **字号不设屏幕上限**：不用 `autoSize`（那是等比缩小，会被屏宽卡在 80sp 左右），改为严格按滑块值渲染，超宽只做 `setTextScaleX` 横向压缩；等宽数字（`tnum`）消除秒跳抖动。
- **包体**：release 开 R8 + 资源收缩；界面没有任何 Material 控件，主题从 `Theme.MaterialComponents` 换成 `Theme.AppCompat` 后整个 material 依赖都省了。11.3 MB → 1.0 MB。
- **组件库**：`glassbutton/` 就是 [GlassButtons](https://github.com/GJR787878/GlassButtons) 当前的 Java 实现——液态玻璃表面、AGSL 透镜折射、玻璃对话框 / 单选 / 导航栏——源码内联，CI 不依赖 JitPack。Clock 在它上面补了一条上游没有的浅色分支（`setGlassOnLight`）：上游的亮边和文字色是按深色底设计的，白底上会看不见。
- **语言**：默认 `values` 用英文兜底，其余语言各建一个 `values-<code>`；`resConfigs` 只列真正翻过的语言，避免 AndroidX 库里上百种语言撑大资源表。

## 验证

CI（`.github/workflows/build-android.yml`）按顺序做：从 Secrets 还原 keystore → `assembleRelease`（R8 + 资源收缩）→ `apksigner verify` 并断言 SHA-256 指纹 → 上传 APK 产物 → 打 `v*` tag 时附到 Release。

没有自动化的部分：真机上的观感（沉浸模式进出、滑块跟手、亮度渐变、防烧屏位移），每次发包前人工确认。

## 边界

刻意不做：不是闹钟 / 计时 / 提醒类应用，不收集数据、不申请权限、不联网；就是一个一直亮着、并且尽量好看的时钟。

## 许可

MIT，见 [LICENSE](LICENSE)。版本历史见 [CHANGELOG.md](CHANGELOG.md)。
