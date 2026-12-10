# Clock

**English** · [简体中文](README.zh-CN.md)

[![Build](https://github.com/GJR787878/Clock/actions/workflows/build-android.yml/badge.svg)](https://github.com/GJR787878/Clock/actions/workflows/build-android.yml)
[![Release](https://img.shields.io/github/v/release/GJR787878/Clock?color=4C8DFF)](https://github.com/GJR787878/Clock/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Android 12+](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84)
![APK ~1.0 MB](https://img.shields.io/badge/APK-1.0%20MB-4C8DFF)
![Languages 68](https://img.shields.io/badge/languages-68-8A63D2)

Turn an idle old phone or tablet into a **bedside clock, kitchen timer-display, or desk info screen**. Full-screen, always on, no permissions, about 1 MB.

![Clock](docs/banner.svg)

## What it does

- **Screen stays on** — `FLAG_KEEP_SCREEN_ON` on the window plus `keepScreenOn` on the layout, belt and braces, and deliberately no way to turn it off. That is the point of the app.
- **Immersive full screen** — status and navigation bars hidden; swipe from the edge to reveal them temporarily, they hide again when the app comes back to the foreground.
- **Font size adjusted in place** — tap the time, a slider appears underneath it, dragging applies immediately and the slider retracts 5 seconds after you stop. The slider and the swap arrow keep their space at all times, so nothing shifts and no text is covered.
- **Analog / digital swap** — the round glass arrow in the middle swaps them: top/bottom in portrait, left/right in landscape. The choice is persisted.
- **Day / night / auto** — auto switches to night between 21:00 and 07:00. Both palettes have their own contrast pass.
- **24 / 12-hour** — in 12-hour mode the AM/PM marker is a separate line, so the main string never changes length and the font size never jumps.
- **Dates follow the language** — `DateFormat.FULL` in the system locale: `Tuesday, December 9, 2026`, `2026年12月9日星期三`, `вторник, 9 декабря 2026 г.`
- **Tablet layouts** — `sw600dp` puts the clock and controls side by side, `sw600dp-port` stacks them, content width is capped at 760dp, and the settings page becomes a panel that slides in from the right.
- **Burn-in mitigation** — the whole content is offset by 1–3dp once a minute so a static OLED does not retain the digits.
- **Brightness** — follow the system, or set 10–100% with live preview while dragging.

## Requirements

| Item | Value |
| --- | --- |
| Package | `com.gjr.clock` |
| minSdk | 31 (Android 12) |
| targetSdk / compileSdk | 34 |
| Size | ~1.0 MB (R8 + resource shrinking) |
| Permissions | **none** — no network, no storage, no location |
| Signature | one fixed certificate across all releases, SHA-256 `3D:BB:9D:BD:C0:9F:C1:10:57:07:3F:DE:86:3B:72:01:74:C9:67:CF:DC:52:79:E0:9F:7C:88:A7:CD:9B:F1:5E` |

## Install

Download the latest APK from [Releases](https://github.com/GJR787878/Clock/releases/latest) and install it. Upgrading over an existing install works because every release shares the same certificate — no uninstall needed.

## Languages

68 UI languages, following the system language. On Android 13+ the language can also be picked per app under **Settings → Apps → Clock → Language**.

<details>
<summary>Full language list</summary>

Chinese, English, 日本語, 한국어, Русский, Українська, Français, Deutsch, Español, Português, Italiano, Nederlands, Polski, Čeština, Slovenčina, Magyar, Română, Български, Ελληνικά, Türkçe, العربية, فارسی, עברית, हिन्दी, বাংলা, اردو, தமிழ், తెలుగు, മലയാളം, ಕನ್ನಡ, मराठी, ગુજરાતી, ਪੰਜਾਬੀ, नेपाली, සිංහල, ไทย, Tiếng Việt, Bahasa Indonesia, Bahasa Melayu, Filipino, ខ្មែរ, ລາວ, မြန်မာ, ქართული, Հայերեն, Azərbaycan, Қазақша, Oʻzbekcha, Кыргызча, Монгол, Kiswahili, አማርኛ, Afrikaans, Shqip, Hrvatski, Српски, Slovenščina, Lietuvių, Latviešu, Eesti, Suomi, Svenska, Norsk bokmål, Dansk, Íslenska, Català, Galego, Euskara

</details>

## Build

Pushing to `main` builds the APK in GitHub Actions; pushing a `v*` tag builds it and publishes a Release.

```bash
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

CI restores a fixed keystore from repository secrets and, after packaging, asserts the certificate fingerprint, so a signature drift can never ship a build that users cannot upgrade onto.

Local builds without the keystore produce a debug-signed APK for poking around only. **Real releases go through the tag pipeline, and `versionCode` must be incremented every time** — otherwise Android installs the new APK as a fresh install instead of an upgrade.

## Project structure

```
app/                              application module (Java, no Kotlin, no Compose)
├── ClockActivity.java            clock rendering, transient controls, face/time swap
├── SettingsActivity.java         settings: second page on phones, side panel on tablets
├── ClockSettings.java            preference storage and valid ranges
├── TimeFormatter.java            time and date formatting, follows system locale
├── TimeTextFitter.java           renders exactly the slider size, compresses width when needed
├── GlassClockFaceView.java       hand-drawn glass clock face
└── res/layout*                   layout / layout-land / layout-sw600dp / layout-sw600dp-port
    res/values/                   English fallback
    res/values-<68 locales>/      translations
    res/xml/locales_config.xml    per-app language list for Android 13+
glassbutton/                      GlassButtons component library, inlined (10 classes)
docs/banner.svg                   README banner
```

## Design notes

- **Nothing pushes the time around.** The size slider and the swap arrow are always in the layout, toggled between `VISIBLE` and `INVISIBLE`. `INVISIBLE` still occupies space, so showing and hiding never re-lays out — the cost is a permanent gap between the face and the time.
- **No screen-imposed size ceiling.** `autoSize` is proportional shrinking and gets stuck around 80sp on a phone, so the time is rendered exactly at the slider value; when it is too wide, only the glyph width is compressed with `setTextScaleX`. Tabular figures (`tnum`) stop the seconds from jittering.
- **Package size.** Release builds run R8 with resource shrinking, and the UI uses no Material widgets: switching the theme from `Theme.MaterialComponents` to `Theme.AppCompat` removed the whole Material dependency. 11.3 MB → 1.0 MB.
- **Component library.** `glassbutton/` is the current Java implementation of [GlassButtons](https://github.com/GJR787878/GlassButtons) — liquid-glass surface, AGSL lens refraction, glass dialog / radio / nav bar — vendored in-tree so CI never depends on JitPack. Clock adds one branch upstream does not have: a light-mode palette (`setGlassOnLight`), because upstream's highlights and text colours assume a dark backdrop and vanish on white.
- **Languages.** The default `values` is English and every other locale gets its own `values-<code>`; `resConfigs` lists only the languages actually translated, because the AndroidX libraries ship hundreds of locales that would otherwise bloat the resource table.

## Verification

The CI pipeline (`.github/workflows/build-android.yml`) does, in order: restore the keystore from secrets → `assembleRelease` with R8 and resource shrinking → `apksigner verify` and assert the SHA-256 fingerprint → upload the APK as a build artifact → on a `v*` tag, attach it to a Release.

What is not automated: the visual result on a real device (immersive mode transitions, slider feel, brightness ramp, burn-in offset). Those are checked by hand before every tag.

## Scope

What this app deliberately does not do: it is not an alarm, timer or reminder app; it does not collect data, request permissions or talk to the network; it is a single screen that stays on and looks good doing it.

## License

MIT. See [LICENSE](LICENSE). Release history: [CHANGELOG.md](CHANGELOG.md).
