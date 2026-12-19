# Development guide

## Quick start (5 minutes)

```bash
git clone https://github.com/wized2/Fern.git
cd Fern
git checkout beta          # all new work starts here
./gradlew :app:assembleBetaDebug
./gradlew :app:testStableDebugUnitTest
```

Install the APK from:

`app/build/outputs/apk/beta/debug/`

Package id: **`com.endroid.fern.beta`** (can sit next to the stable app).

### Requirements

- JDK **17**
- Android SDK **35** (Android Studio Ladybug+ is fine)
- Optional: [Shizuku](https://shizuku.rikka.app/) for Advanced mode

## Branch & packages

| Git branch | Product flavor | Application id | Use |
|------------|----------------|----------------|-----|
| `beta` | `beta` | `com.endroid.fern.beta` | Default for PRs |
| `main` | `stable` | `com.endroid.fern` | Releases only |

```bash
./gradlew assembleBetaDebug
./gradlew assembleStableRelease
./gradlew testStableDebugUnitTest
```

## Where to change what

| Want to… | Look at |
|----------|---------|
| Dashboard UI | `app/.../ui/FernApp.kt` |
| Theme / seed colors | `app/.../ui/theme/` |
| Sampling loop / prefs | `FernViewModel.kt`, `data/Prefs.kt` |
| CPU / RAM / battery readouts | `monitor/SystemMetrics.kt` |
| Tap-for-details sheets | `ui/MetricDetailSheet.kt`, `monitor/MetricDetailsReader.kt`, `monitor/DetailMath.kt` |
| Details cards (camera, OS, features) | `ui/CameraSection.kt`, `ui/OsSection.kt`, `ui/FeaturesSection.kt` |
| Installed apps | `ui/InstalledAppsScreen.kt`, `monitor/AppMath.kt` |
| Sensors and tests | `ui/SensorsScreen.kt`, `ui/TestsScreen.kt`, `monitor/SensorMath.kt`, `monitor/TestMath.kt` |
| **Pure parsers (easy tests)** | `monitor/MetricsParse.kt` |
| History CSV | `monitor/HistoryExport.kt` |
| Shizuku / root | `monitor/AdvancedAccess.kt`, `AdvancedMetrics.kt` |
| Overlay island | `overlay/OverlayService.kt` |
| Widgets | `widget/MetricWidgets.kt` (providers), `widget/WidgetPainter.kt` (drawing), `widget/WidgetMath.kt` (layout rules) |
| App language (Settings > Language) | `data/AppLanguage.kt`, `ui/LanguageCard.kt`, `res/xml/locales_config.xml` |
| Widget picker previews | `res/drawable-nodpi/` and `res/drawable-night-nodpi/` (`widget_preview_*.png`) |
| Strings | `res/values/strings.xml` (+ `values-xx/`) |

## Test builds (CI)
Every pull request and every push to `beta` builds the beta flavor and uploads it as the `Fern-beta` artifact of that run (Actions tab, a GitHub login is needed to download). It installs as `com.endroid.fern.beta`, next to the real Fern. Pull requests get a debug-signed build; pushes to `beta` are signed with a separate beta key, so new builds update over old ones. `Fern-debug` is the stable debug build (`com.endroid.fern.debug`). Releases come only from `main` and carry only the stable `Fern-release.apk`.

## Tests

Prefer **pure functions** (no `Context`) so CI stays fast:

```text
app/src/test/java/com/endroid/fern/   (one *Test.kt per *Math / *Parse helper)
```

Add cases next to the helper you change, for example `DetailMathTest`, `WidgetMathTest` or `SystemMetricsParseTest`. CI runs them on every pull request, and a change that only touches Markdown, `assets/**` or `api/**` does not start CI.

## PR flow

1. `git checkout beta && git pull`
2. `git checkout -b feat/short-name`
3. Code + tests
4. Open PR **→ `beta`** (not `main`)
5. Wait for CI green

Stable: maintainers merge `beta` → `main` when cutting a release.
