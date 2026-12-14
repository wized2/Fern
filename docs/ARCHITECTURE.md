# Architecture (short)

Fern is a single-module Android app (`:app`), Kotlin + Jetpack Compose + Material 3.

```text
UI (Compose)  →  FernViewModel  →  SystemMetrics / Advanced*
                      ↓
                   Prefs (SharedPreferences)
```

- **No network stack and no INTERNET permission.** Metrics stay on the device.
- **Elevated path** (optional): Shizuku or `su` for richer `/proc` and per-app stats.
- **Product flavors** `stable` / `beta` only change `applicationId` and the version suffix. The `namespace` stays `com.endroid.fern`.
- **Pure helpers.** Anything that can be a plain function lives in a `*Math.kt` / `*Parse.kt` file with no `Context`, so it runs in JVM unit tests (`AppMath`, `CameraMath`, `DetailMath`, `DisplayMath`, `OsMath`, `SensorMath`, `TestMath`, `WidgetMath`, `MetricsParse`). The Android readers (`CameraInfoReader`, `OsInfoReader`, `MetricDetailsReader`) call them.

### Metrics path

1. `FernViewModel` ticks every `refreshMs`.
2. `SystemMetrics` reads battery intents, meminfo, loadavg, `/proc/stat` (via `MetricsParse`), storage and network. CPU load prefers per-core idle residency and falls back to a labelled clock-speed estimate.
3. If Advanced mode is on, `AdvancedAccess` may enrich CPU and per-app data.
4. History rings feed the charts; `HistoryExport` turns series into CSV.

### Detail sheets

`MetricDetailSheet` is one `ModalBottomSheet` with a `DetailKind` (CPU, RAM, thermal, storage, battery, network). `MetricDetailsReader` reads the one-off technical values (voltage, swap, filesystem, link speed and so on); `DetailSummary` builds the *Copy summary* text. Home cards open it through `TapCard` in `Gauges.kt`.

### Details screen

`DetailsScreen` is a list of foldable cards. Larger cards live in their own files: `CameraSection`, `OsSection`, `FeaturesSection`. Camera and operating-system data are read without extra permissions.

### Background surfaces

- `OverlayService`: the optional on-screen island (needs the overlay permission).
- App widgets (`widget/`): `MetricWidgets.kt` holds the providers (Battery, RAM, Storage, Overview). `WidgetPainter` draws each widget into one bitmap at its real size, so every launcher shows the same thing and resizing never stretches a corner. `WidgetMath` chooses pill or tile by size. Colours come from `fern_widget_*` resources, which follow the wallpaper on Android 12+. Preview images for the picker are in `drawable-nodpi` and `drawable-night-nodpi`.
