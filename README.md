<p align="center">
  <img src="docs/banner.svg" alt="Clock 常亮时钟" width="100%">
</p>

<h1 align="center">Clock · 常亮时钟</h1>

<p align="center">把一台闲置的旧手机或旧平板，变成床头钟、厨房钟、工位信息屏。</p>

<p align="center">
  <a href="https://github.com/GJR787878/Clock/releases/latest"><img src="https://img.shields.io/github/v/release/GJR787878/Clock?label=release&color=4C8DFF" alt="release"></a>
  <a href="https://github.com/GJR787878/Clock/blob/main/LICENSE"><img src="https://img.shields.io/github/license/GJR787878/Clock?color=4C8DFF" alt="license"></a>
  <img src="https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84?logo=android&logoColor=white" alt="android">
  <img src="https://img.shields.io/badge/APK-1.0%20MB-4C8DFF" alt="size">
  <img src="https://img.shields.io/badge/languages-68-8A63D2" alt="languages">
</p>

---

## 下载

最新版在 [Releases](https://github.com/GJR787878/Clock/releases/latest)，直接装即可，覆盖升级不需要卸载。

| 项目 | 值 |
| --- | --- |
| 包名 | `com.gjr.clock` |
| 最低系统 | Android 12（API 31） |
| 体积 | 约 1.0 MB |
| 权限 | 无（不联网、不读存储、不要定位） |

所有版本共用同一把签名证书，指纹 `3D:BB:9D:BD:C0:9F:C1:10:57:07:3F:DE:86:3B:72:01:74:C9:67:CF:DC:52:79:E0:9F:7C:88:A7:CD:9B:F1:5E`，跨版本覆盖安装不会冲突。

## 特性

- **屏幕常亮**：窗口 `FLAG_KEEP_SCREEN_ON` 与布局 `keepScreenOn` 双保险，没有关闭入口——这是它存在的意义
- **全屏沉浸**：隐状态栏与导航栏，边缘上滑可临时调出，切前台自动重新进入
- **字号就地调节**：点主界面的时间，时间下方浮出滑块，拖动即时生效，停手 5 秒收起；滑块与交换箭头常驻占位，出现时不会推挤时间、也不遮挡任何文字
- **表盘 / 数字互换**：中间的圆形玻璃箭头一点就换位，竖屏上下换、横屏左右换，状态持久化
- **日间 / 夜间 / 自动**：自动模式在 21:00–07:00 切夜间；两套配色都单独做了对比度
- **24 / 12 小时制**：12 小时制的「上午 / 下午」独立成行，不挤主时间串导致字号跳变
- **日期随语言**：用系统 FULL 日期格式，中文「2026年12月9日星期三」、英文「Tuesday, December 9, 2026」、俄文「вторник, 9 декабря 2026 г.」
- **平板适配**：`sw600dp` 横屏左右排布、`sw600dp-port` 竖屏上下排布，内容宽度上限 760dp，设置页在平板上是右侧滑入面板
- **防烧屏**：每分钟把内容偏移 1–3dp，减轻 OLED 长期静止的残影
- **亮度**：可跟随系统，也可自定义 10–100%，边拖边生效

## 界面语言

内置 **68 种**，跟随系统语言自动切换，Android 13+ 也能在「设置 → 应用 → 时钟 → 语言」里单独指定。

<details>
<summary>展开完整语言列表</summary>

中文、English、日本語、한국어、Русский、Українська、Français、Deutsch、Español、Português、Italiano、Nederlands、Polski、Čeština、Slovenčina、Magyar、Română、Български、Ελληνικά、Türkçe、العربية、فارسی、עברית、हिन्दी、বাংলা、اردو、தமிழ்、తెలుగు、മലയാളം、ಕನ್ನಡ、मराठी、ગુજરાતી、ਪੰਜਾਬੀ、नेपाली、සිංහල、ไทย、Tiếng Việt、Bahasa Indonesia、Bahasa Melayu、Filipino、ខ្មែរ、ລາວ、မြန်မာ、ქართული、Հայերեն、Azərbaycan、Қазақша、Oʻzbekcha、Кыргызча、Монгол、Kiswahili、አማርኛ、Afrikaans、Shqip、Hrvatski、Српски、Slovenščina、Lietuvių、Latviešu、Eesti、Suomi、Svenska、Norsk bokmål、Dansk、Íslenska、Català、Galego、Euskara

</details>

## 构建

推送 `main` 由 GitHub Actions 自动编译，打 `v*` tag 自动发布 Release。

```bash
gradle assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。CI 从仓库 Secrets 还原固定 keystore 签名，并在打包后断言证书指纹，防止签名漂移导致用户无法覆盖升级。

> 本地只能构建 debug 包用于联调；正式包请走 tag 流水线，`versionCode` 每次必须递增。

## 项目结构

```
app/
├── src/main/java/com/gjr/clock/
│   ├── ClockActivity.java      主界面：时钟渲染、临时控件显隐、表盘与时间互换
│   ├── SettingsActivity.java   设置页：手机二级页 / 平板右侧滑入面板
│   ├── ClockSettings.java      偏好存取与取值范围
│   ├── TimeFormatter.java      时间与日期格式化（随系统语言）
│   ├── TimeTextFitter.java     字号严格按滑块值渲染，宽度不够只压窄字宽
│   └── GlassClockFaceView.java 自绘玻璃表盘
└── src/main/res/
    ├── layout/ layout-land/ layout-sw600dp/ layout-sw600dp-port/
    ├── values/ values-zh/ values-<67 种语言>/  文案
    └── xml/locales_config.xml                  Android 13+ 应用语言清单
glassbutton/                    玻璃拟态按钮组件（源码内联，含浅色背景适配）
docs/banner.svg                 README 横幅
```

## 几个设计取舍

- **不推挤时间**：字号滑块与交换箭头常驻布局，只切 `VISIBLE/INVISIBLE`。`INVISIBLE` 仍占位，所以出现和消失都不改变布局，代价是表盘与时间之间保留一个空档。
- **字号不设屏幕上限**：不用 `autoSize`（那是等比缩小，会被屏宽卡死在 80sp 左右），改为严格按滑块值渲染，超宽只做 `setTextScaleX` 横向压缩，等宽数字 `tnum` 消除秒跳抖动。
- **包体**：出 `release` 包并开 R8 + 资源收缩；界面没有任何 Material 控件，主题从 `Theme.MaterialComponents` 换成 `Theme.AppCompat` 后整个 material 依赖都省了。11.3MB → 1.0MB。
- **语言**：默认 `values` 用英文兜底，其余语言各建一个 `values-<code>`；`resConfigs` 只保留真正翻过的语言，避免依赖库里上百种语言撑大资源表。

## 版本

| 版本 | 变更 |
| --- | --- |
| 1.5.0 (10) | 界面语言扩到 68 种，跟随系统语言，Android 13+ 可单独指定 |
| 1.4.4 (9) | 界面语言随系统切换；日期改用系统 FULL 格式并单行居中 |
| 1.4.3 (8) | 日期语言与写法跟随系统，过长等比缩小不换行 |
| 1.4.2 (7) | 出 release 包（R8 + 资源收缩 + 去 material），体积降到 1MB 级；设置齿轮与交换箭头统一为圆形玻璃片 |
| 1.4.1 (6) | 字号条、交换箭头、设置齿轮同一时机出现/收起，出现时不推挤、不遮字 |
| 1.4.0 (5) | 字号改为点时间就地调节；侧拉面板宽度钉死；横屏补交换箭头 |
| 1.3.0 (4) | 字号全程有效（压窄字宽）；亮度跟随改独立开关；平板侧拉面板；竖屏交换箭头 |
| 1.2.0 (3) | 设置收进右上角菜单；沉浸全屏；日间配色修复；平板重排；固定签名 |

## License

MIT
