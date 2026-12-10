# AGENTS.md

给改这个仓库的人（或 AI Agent）看的地图与硬约束。做任何改动前先读第 3 节。

## 1. 仓库地图

| 路径 | 内容 |
| --- | --- |
| `app/` | 唯一应用模块（Java，无 Kotlin / 无 Compose） |
| `app/src/main/java/com/gjr/clock/ClockActivity.java` | 主界面：时钟渲染、沉浸全屏、临时控件显隐、表盘与时间互换 |
| `.../SettingsActivity.java` | 设置页：手机是二级页面，平板是右侧滑入面板 |
| `.../ClockSettings.java` / `SettingsManager.java` | 偏好存取、取值范围 |
| `.../TimeFormatter.java` | 时间与日期格式化，跟随系统语言 |
| `.../TimeTextFitter.java` | 严格按用户字号渲染，超宽只压窄字宽 |
| `.../GlassClockFaceView.java` | 自绘玻璃表盘（Canvas） |
| `app/src/main/res/layout*` | `layout` / `layout-land` / `layout-sw600dp` / `layout-sw600dp-port`，四处必须同步改 |
| `app/src/main/res/values*` | `values` 为英文兜底，`values-<code>` 为各语言 |
| `glassbutton/` | GlassButtons 组件库的源码内联副本（10 个类：胶囊、液态玻璃表面、AGSL 透镜、玻璃对话框 / 单选 / 导航栏） |
| `docs/` | `banner.svg` + 项目介绍（`overview.md` / `overview.en.md`） |
| `latest_version.txt` | CI 更新用，改动它不会触发构建（`paths-ignore`） |

## 2. 常用命令

```bash
./gradlew assembleDebug     # 本地联调（无 keystore 时是 debug 签名）
./gradlew assembleRelease   # 需要 CLOCK_KEYSTORE 等环境变量，否则不带签名
```

正式包**不要**本地出：走 tag 流水线，签名与指纹断言都在 CI 里。

## 3. 不变量（违反任何一条都算事故）

1. **`versionCode` 必须递增**。`versionName` 与 tag 对齐。不递增时 Android 视为全新安装，用户会看到"重新安装"而不是升级。
2. **签名必须固定**。证书 SHA-256 为 `3dbb9dbdc09fc11057073fde863b720174c967cfdc5279e09f7c88a7cd9bf15e`，CI 打包后会断言；换签名等于让所有存量用户无法覆盖升级。
3. **零权限**。`AndroidManifest.xml` 里不能出现 `<uses-permission>`；需要任何权限才能实现的功能一律不做。
4. **语言目录与 `resConfigs` 必须同步**。新增 `values-xx` 时同时把它加进 `app/build.gradle` 的 `resConfigs`，并补 `values`（英文）兜底文案；反之删语言要两边一起删。
5. **常亮双保险都要在**。窗口 `FLAG_KEEP_SCREEN_ON` 与布局 `keepScreenOn` 缺一不可，且不提供关闭开关。
6. **字号严格按滑块值**。不许改回 `autoSize`；超宽只允许 `setTextScaleX` 横向压缩。
7. **布局不许因临时控件显隐而重排**。字号滑块与交换箭头必须常驻并只在 `VISIBLE` / `INVISIBLE` 之间切换。
8. **四种布局目录同步改**。`layout` / `layout-land` / `layout-sw600dp` / `layout-sw600dp-port` 里同一控件 id 必须一致，否则运行时 `findViewById` 拿到 null。
9. **浅色分支不能丢**。上游 GlassButtons 的配色只有深色一套（亮边与白字按深色底设计），Clock 在 `GlassButtonDrawable` / `GlassCapsuleButton` / `GlassRadioButton` 上补了 `setGlassOnLight`；同步上游代码时必须把这条分支并回去，否则日间白底上按钮文字会消失。
10. **文档同步**。改特性要同时改 `README.md`、`README.zh-CN.md`、`CHANGELOG.md`；两份 README 结构必须一致，只是语言不同。

## 4. 发包前自查

1. `./gradlew assembleRelease` 本地 0 error。
2. `versionCode` 已 +1，`versionName` 与准备打的 tag 一致。
3. 四种布局都用真机或预览跑过一遍：竖屏、横屏、`sw600dp` 横、`sw600dp-port` 竖。
4. 字号滑块拉到两端，时间不溢出、不换行、不遮日期。
5. 日间 / 夜间两套配色下，时间、日期、滑块、箭头、齿轮都看得见。
6. 沉浸模式：上滑能临时调出系统栏，切后台再回来会重新隐藏。
7. 12 小时制下上午 / 下午独立成行，主时间串长度不变。
8. 至少抽查三种语言（中文 / 英文 / 一种 RTL 如阿拉伯语或希伯来语）的日期与文案。
9. `CHANGELOG.md` 已写清这一版改了什么，tag 发布说明从中取。

## 5. 发布流程

1. 提升 `versionCode` / `versionName`，更新 `CHANGELOG.md`，提交并推 `main`（CI 会先构建一次）。
2. `git tag v<versionName>` 并推送。
3. CI 出包 → 验签断言 → 自动创建 Release 并附 APK。
4. Release 说明要与 `CHANGELOG.md` 该版本一致，不要另写一套。
