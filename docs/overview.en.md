# Project overview

> Why this app exists, what it trades away, and where its boundaries are. For the feature list see the [README](../README.md); for release constraints see [AGENTS.md](../AGENTS.md). 中文版：[overview.md](overview.md)。

## In one sentence

Turn an idle old phone or tablet into an always-on bedside clock, kitchen clock, or desk info screen.

## What it solves

Retired devices usually end up in a drawer. They still have a working screen, a clock that is accurate enough, and a set of sensors (light, orientation, battery) — what they lack is an app that is **willing to stay on, does not nag, does not touch the network, and asks for no permissions**.

The category's usual failures go the other way: ads or an "upgrade to Pro" bar, the screen dimming after a few minutes, or a permission list nobody can justify. This app is deliberately the opposite: **one clock, nothing else**, about 1 MB, an empty permission list.

## What it does

| Layer | Contents |
| --- | --- |
| Display | Digital time, glass clock face, date via `DateFormat.FULL` in the system locale, AM/PM on its own line |
| Always on, full screen | `FLAG_KEEP_SCREEN_ON` plus `keepScreenOn`; immersive mode hides the system bars, an edge swipe brings them back temporarily |
| In-place adjustment | Tap the time for a size slider that applies live; the glass arrow in the middle swaps face and digits |
| Appearance | Separate day and night palettes with automatic switching 21:00–07:00; brightness follows the system or 10–100% by hand |
| Device layouts | Phone portrait/landscape, tablet `sw600dp` (side by side) and `sw600dp-port` (stacked), content capped at 760dp |
| Screen protection | 1–3dp offset once a minute to reduce OLED burn-in |
| Languages | 68, following the system; per-app language on Android 13+ |

## Architecture and trade-offs

**Java and plain Views — no Compose, no Kotlin.** The UI is one block of time text plus a few custom-drawn controls; Compose's runtime and startup cost buys nothing here. The theme is `Theme.AppCompat` rather than `Theme.MaterialComponents` purely to drop the whole Material dependency — that single change took the APK from 11.3 MB to about 1 MB.

**No `autoSize` for the time.** `autoSize` shrinks proportionally and on a phone gets stuck around 80sp, so dragging the slider to the end changes nothing. The time is rendered exactly at the slider value; when it is too wide, only the glyph width is compressed with `setTextScaleX`, and tabular figures (`tnum`) keep the seconds from jittering.

**Controls are always present, sometimes invisible.** The size slider, swap arrow and settings gear stay in the layout and toggle between `VISIBLE` and `INVISIBLE`. `INVISIBLE` still reserves space, so showing and hiding neither pushes the time nor covers the date — at the cost of a permanent gap between the face and the time. That gap is deliberate.

**A `resConfigs` whitelist for languages.** AndroidX ships hundreds of locales; bundling them all would bloat the resource table for nothing. `resConfigs` lists only the 68 translated languages, `values` is the English fallback, and each other locale has its own `values-<code>`. Adding a language means changing both places, otherwise it either does not apply or wastes space.

**A fixed signature is a product feature.** Upgrading on an old device must not require uninstalling (that would lose settings), so every release shares one certificate and CI asserts the fingerprint. If `versionCode` is not incremented, Android treats the build as a fresh install — hence that rule is written down as a hard constraint.

## Verification

| Gate | Catches |
| --- | --- |
| GitHub Actions (`.github/workflows/build-android.yml`) | Compile failures, post-R8 crashes, over-aggressive resource shrinking, signature drift (`apksigner` plus a fingerprint assertion) |
| Tag release pipeline | Whether the artifact really lands on the Release, whether version and notes agree |
| Manual device pass, every release | Immersive transitions, slider feel, brightness ramp, all four layouts, RTL languages, day/night contrast |

There are no automated UI tests and no screenshot diffing: the matrix of device shapes and OS versions is too wide, and a human pass is currently the better trade.

## Boundaries

- **Not an alarm, timer, or reminder app.** No `AlarmManager`, no notifications, no background service.
- **No network, no storage, no location.** The empty permission list is intentional, not "not yet added".
- **No support below Android 12.** Immersive mode and `locales_config` behave too differently on older systems; a single code path is more reliable.
- **No home-screen widget.** Always-on full screen is the only form.

## Possible next steps

1. A device-matrix checklist (languages × form factors) to cut the repetition out of each release.
2. Font choices (mono, serif, handwriting) so an old device looks more like an object and less like a phone.
3. Minimal display modes — date only, face only, sunrise/sunset switching — all under the same "no new permissions" rule.
