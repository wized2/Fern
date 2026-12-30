# Changelog

All notable changes to Fern are listed here. Versions follow the Android `versionName`.

## 1.18.4

A better Dynamic Island and a fixed quick settings tile.

**New**
* **Choose what each side of the island shows:** CPU, RAM, temperature or battery
* The island fits around the camera cutout, with sliders to fine-tune it
* Material You colours, turning amber at 40 °C and red at 45 °C battery temperature
* Tap the island to open Fern, long-press to hide it
* The island comes back after a reboot or app update
* **Indonesian** translation

**Fixed**
* The *Floating stats* tile now switches the island that is actually on screen, and confirms each tap
* The island's notification shows readable text and a *Turn off* button instead of an empty card

**Improved**
* The island uses your temperature unit
* Reviewed Arabic wording

## 1.18.3

Small improvements across the app.

**New**
* **Export the installed app list** as a CSV file from *Installed apps*. It follows the filter, sort and search you have on screen
* **Search sensors** by type, model or maker
* **Long-press any spec row** to copy its value

**Improved**
* History CSV export now shares a real `.csv` file instead of pasted text
* TalkBack: charts have spoken summaries, tappable rows announce as buttons, section titles are headings, and colour presets have names (#4)
* *More*, *Installed apps* and *Sensors* list screens are translated into all supported languages (#64)

## 1.18.2

You can now choose Fern's language.

**New**
* **Language setting.** Settings > Language: follow the system language, or pick English, Spanish, German, French, Brazilian Portuguese, Arabic (العربية) or Turkish (Türkçe). On Android 13 and later it also appears under Settings > Apps > Fern > Language, and both stay in sync. Only text that is already translated changes for now (navigation, Home labels, widgets and the Language card); the other screens stay in English until they are translated, and help is welcome (#64)
* **Feedback and ideas.** GitHub Discussions are open, and there is an Ideas and feedback thread (#78) for anything that is not a bug or a specific feature

**For contributors**
* Pull requests and pushes to `beta` now build the beta flavor in CI as `com.endroid.fern.beta` (artifact `Fern-beta`). Releases still carry only the stable APK

**Good to know**
* No new permissions. Fern still has no internet permission

## 1.18.1

A small release with two new languages and a stronger test suite. Thank you to everyone who contributed.

**New**
* **Arabic (العربية)** translation, with right-to-left layouts, by eg-program-01
* **Turkish (Türkçe)** translation by alacran-8
* Fern now ships in seven languages: English, Spanish, German, French, Brazilian Portuguese, Arabic and Turkish. Any string that is not translated yet appears in English

**Improved**
* More unit tests for the installed-apps list, widget sizing and the hardware tests, by ThanhNg224. They run on every pull request

**Good to know**
* Nothing else changed from 1.18.0: no new permissions, still no internet permission

## 1.18.0

A big one: Fern now explains what it measures. Tap almost anything for the technical details, and More has grown into a proper toolbox.

**New**
* **Details on tap.** Tap CPU, RAM, thermal, storage or battery on Home, or the big number in Live trends, for a live sheet with the technical readings and a session low, average and high. The Net tab opens network details: signal, link speed, band, Wi-Fi standard, IP address, SIM, roaming and more. Every sheet has *Copy summary*, and the CPU sheet says where its load figure comes from
* **Installed apps** (More): every user and system app, with search, filters, sorting and a detail sheet (package id, versions, SDKs, installer, dates, size, APK path, signing certificate hash, permissions and an App info shortcut). It uses the `QUERY_ALL_PACKAGES` permission, which Android grants at install with no prompt. Nothing leaves your device
* **Widgets, redesigned.** Material You pill widgets for Battery, RAM and the new Storage, plus a three-row Overview. The fill shows usage, they follow your wallpaper colours on Android 12 and later, and they turn into tiles when you resize them taller. Tap a widget to refresh it, tap its icon to open Fern. The widget picker has new light and dark previews
* **Sensors** are live: tap one for a chart of its x, y and z values and an info card (maker, model, resolution, range, power, wake-up)
* **Tests** is now a list with saved pass or fail marks and a Reset button. New free tests: flashlight, vibration pad, volume buttons, multitouch, full-screen display colours, touch grid, backlight, light, proximity, accelerometer, gyroscope, compass, barometer, charging, speakers (left, right, both) and headset
* **Details has new cards**, all read without extra permissions: Camera (resolution, sensor and pixel size, shutter and ISO ranges, flash, stabilization, video modes), Operating system (Android version and codename, build, Treble, Mainline, dynamic partitions, seamless updates, verified boot, bootloader state, runtime, uptime and deep sleep) and Connectivity & features (Wi-Fi, Bluetooth LE, NFC, UWB, GPS, USB host, fingerprint, face unlock, infrared, audio features)
* Display shows screen size, aspect ratio, supported refresh rates, HDR and wide colour gamut
* The colour palette picker has a **Hex color** box: type or paste a code like `#1B7A3D` and the palette follows

**Changed**
* Details cards fold: tap a header to open or close it, and a one-line summary shows while it is closed. Processor and Memory stay open, the rest start folded
* More > Trends is now called **History**
* New Lucide icons for the bottom bar and the More menu. About credits Lucide and Material Icons

**Fixed**
* Back from a sensor returns to the sensor list instead of jumping to the More tab

**Good to know**
* Fern still has no internet permission and no location permission. It does not show your Wi-Fi name

## 1.17.3

**Fixed**
* Power draw was shown about 1000 times too high
* Battery time left is smoothed, so one busy moment no longer swings it
* RAM is shown in decimal GB, matching the size on the box and other apps

**Changed**
* Home opens with one greeting card; battery time and power moved into the Battery card
* Details shows the system partition next to data storage

## 1.17.2

**Changed**
* CPU now reads real per-core idle time where the phone allows it, which gives true load without Shizuku or root
* When it can't, the gauge is labelled "Clock speed" (share of max clock) and no longer turns red, since clock speed is not load

## 1.17.1

**Changed**
* Release builds are now reproducible: the APK no longer carries a signed dependency list or a git revision stamp, so F-Droid can publish the same signed APK as GitHub
* Added F-Droid store metadata

## 1.17.0

**New**
* **Live trends, redesigned**: Home now has one sleek chart card with a CPU / RAM / Net / Battery switcher, a big live value, a rising / falling / steady chip and a low / average / peak strip. Touch and drag on the chart to read any moment
* **Trends screen**: scrub the chart to read any time, see when the low and high happened, compare against the previous period ("↑ 4% vs before"), see which hour of the day a metric usually peaks (or battery bottoms out), and charging speed in %/hour for each session
* **Settings**: "Live trends on Home" and "Session stats on Home" switches
* Clearing saved history or the alert log now asks first

**Fixed**
* **Compact home** did nothing; it now tightens spacing and shortens the trends chart
* Exporting a long history could fail in the share sheet; it is now shared as a CSV file
* The range and metric chips on Trends no longer run off the edge on narrow screens

**Faster**
* The status-bar / navigation-bar setup ran after every sample; it now runs only when the theme changes
* Removed a duplicate Shizuku status check on start and published launcher shortcuts once per launch instead of on every foreground

**Tests**
* Unit tests for the chart math (axis, scrubbing, trend direction, labels) and the new history analytics

## 1.16.0

**New**
* **A friendlier Home**: Fern greets you by the time of day and a softly breathing badge shows how your phone is doing at a glance
* **Insights**: plain-language notes instead of raw numbers, such as "Storage is almost full", "Running warm" or "Memory is under pressure", with what to do about it. Temperatures follow your °C / °F setting
* **Charging reminder**: pick 80%, 90% or 95% in Settings and Fern nudges you to unplug (at most once every 30 minutes) to be gentle on the battery
* **Charge cycles** in Details → Power, and a heads-up when the battery has done 800+ cycles (Android 14+ phones that report it)

**Polish**
* The low-memory banner is now one of the Insights, so Home is calmer
* Warmer wording while Fern takes its first reading

**Tests**
* Unit tests for the insight rules, the charging reminder and its cooldown

## 1.15.1

**New**
* Details: per-core CPU clock now shows as bars (relative to the max clock) instead of one line of text

**Faster**
* Governor, display info and external storage are cached for a few seconds instead of re-read every sample
* Shizuku / package status checks run off the main thread (no UI stall if Shizuku hangs)

**Fixed**
* Tapping refresh right after a sample no longer skews CPU/network readings, and short windows no longer show a false 0 KB/s dip

## 1.15.0

**New**
* **Charging sessions** in Trends: start and end %, duration and average temperature of your recent charges
* **Export history as CSV** from Trends
* **Alert limit line**: Trends draws your alert threshold as a dashed line on the chart
* Home and Battery/RAM widgets now refresh every ~15 minutes from the background sampler, not every 30+

**Fixed**
* Alerts no longer repeat every tick when two kinds (for example CPU and low memory) alternate: each kind has its own 10-minute cooldown, and several alerts can fire together
* Background history survives a reboot
* Trends no longer shows a stale "Now" value after recording stopped, and background-only history draws connected lines
* Possible crash in the Sensors list on devices that report duplicate sensors
* Active Apps: stale loads can no longer overwrite a newer window selection; polling stops while the app is in the background
* Session CSV export timestamps now end at "now" instead of the future

**Faster**
* No file IO on the main thread for alerts or the background sampler
* App icons in Active Apps load off the main thread (no scroll jank)
* Gauges no longer recompose every animation frame
* Trends only refreshes while visible and caches its calculations

## 1.14.0

**New**
* **Trends** (More → Trends): battery, RAM, CPU and battery-temperature history for the last 1 h, 6 h, 24 h or 7 days, with min / average / max. History is saved on the device and survives closing the app
* **Background history**: Fern records battery, RAM and temperature about every 15 minutes while closed (Settings → Alerts, can be turned off), so the charts cover the whole day
* **Battery drain and time left**: drain per hour and an estimated time left on the Trends screen, and a "Battery lasts about…" strip on Home
* **Real alert notifications**: CPU, RAM, battery temperature, low memory and the new "battery low" limit now post a notification (asks for permission on Android 13+), also from the background sampler
* **Alert log**: every alert is kept with its time so you can see what happened while you were away

**Changed**
* The same kind of alert repeats at most every 10 minutes (was a 45 s toast)

**Tests**
* Unit tests for history encoding, windows, stats, drain, alert rules and the alert log

## 1.13.0

**New**
* Temperature unit setting: show battery and thermal temperatures in °C or °F (Settings → Temperature in °F). Alert thresholds and exports stay in °C
* French and Brazilian Portuguese translations of the app's string resources

**Tests**
* Unit tests for the temperature formatter and for CSV export edge cases (no samples, series of different lengths)

## 1.12.1

**Fixes**
* CSV and Markdown exports no longer change with the phone language (a decimal comma used to split CSV columns on German/Spanish devices)
* Device names containing `|` or line breaks no longer break the Markdown snapshot table

**Tests & docs**
* More MetricsParse unit tests (meminfo, loadavg, package names)
* Privacy and permissions table in the README; clearer screenshot captions on the website

**Website & docs**
* Custom 404 page, security headers and asset caching (`vercel.json`)
* New `docs/TROUBLESHOOTING.md`

**Accessibility**
* Gauges, peak chips and spec rows are announced as one item by TalkBack (e.g. "CPU 42 percent, 8 cores") instead of separate fragments
* Decorative icons no longer read out "Decorative"

**UI**
* Tabs and sub-screens slide in the direction of travel; Home, Details and More cards fade and lift in one after another
* Live chip has a pulsing dot, the refresh icon spins on tap, and the first load shows placeholder cards instead of plain text
* CPU/RAM gauges count up with the arc and turn amber at 75% and red at 90%; storage and battery bars warn the same way (battery stays neutral while charging)
* Active apps rows animate when the list changes; the selected nav icon bounces slightly; the low-memory banner fades in
* Dark mode no longer flashes white at launch, and the Android 12+ splash screen uses the app background

## 1.12.0

**Security**
* Force-stop and clear-cache now validate the package name against a strict Android package-name pattern before it reaches the Shizuku/root shell. Previously a name containing `;`, `|`, `$()` or a newline could have injected commands.

**Performance and battery**
* Preferences are written with `apply()` instead of a synchronous `commit()` on the UI thread
* UI state is collected with `collectAsStateWithLifecycle`, so nothing recomposes while the app is in the background
* One sysfs pass per refresh for CPU frequencies (was three); static device info (kernel, security patch, CPU topology, max MHz, sensor count) is read once
* `/proc/stat` and `/proc/loadavg` are skipped for 60 s after repeated failures, and the `cat` subprocess fallback (blocked by the same SELinux policy) is removed
* Overlay pill reads only battery temperature and RAM instead of a full capture on the main thread, pauses while the screen is off, and repositions on rotation

**UI**
* Status and navigation bar icons follow the selected theme (dark-on-dark in dark mode before)

**Build and release**
* Pull requests build the stable flavor only; beta and signed builds run on `main` and tags
* On the official repository a release fails if the signing secrets are missing, and the APK signature is verified (not the debug key) before publishing. Forks without secrets still build debug-signed APKs
* Gradle build cache directory is no longer tracked; R8 mapping files are kept as a CI artifact

## 1.11.3
- Active apps: clearer empty state with Advanced mode guidance
- Settings: TalkBack labels on key switches
- Details: copy snapshot to clipboard
- Tests: more MetricsParse / HistoryExport edge cases
- Docs: first contribution in 15 minutes
- Details: share plain text, **Markdown snapshot**, and **session history CSV**
- Richer bottom navigation content descriptions (accessibility)
- HistoryExport helpers + unit tests for CSV/Markdown

## 1.11.0

* **Advanced mode performance**: phased shell work (Lite/Balanced/Full), 3–15s interval, probe cache, mutex — stops lag from stacking dumpsys
* Manual Refresh still runs a full heavy sample when you need immediate per-app data
* Active Apps search; RAM alert threshold; ZRAM + process count on elevated snapshot
* Core MHz sysfs cached 3s; shorter elevated CPU dwell
* CI: paths-ignore for site/docs-only changes; release body from `RELEASE_NOTES.md`
* Website primary: https://get-fern.vercel.app

## 1.10.1

* Fix CI: AppSort enum must not carry @Composable; ActiveApps is @Composable again
* Primary website: https://get-fern.vercel.app

## 1.10.0

* **Per-app CPU & RAM (Shizuku/root):** multi-strategy parsers (`dumpsys cpuinfo`, `top`, `ps`, `dumpsys meminfo`) so elevated metrics actually populate
* Active Apps: sort by **Recent / CPU / RAM**, shell status line, process count, Refresh elevated
* Color picker: preset swatches are true **circles** (aspect-ratio cells), more presets
* Advanced snapshot: process count, more resilient shell probe/bind
* Docs: README, CONTRIBUTING, release notes; website SEO pass

## 1.9.1
- Fix: Prefs alert/trends/compact properties were outside the class (CI red)
- Charts: smooth cubic trends with soft gradient fill, guides, end glow
- Longer session history (48 samples) for richer timelines
- Accessibility polish on icons and nav labels
- Docs: contributing notes

## 1.9.0
- Home: session avg CPU/RAM, uptime chip, low-memory banner, battery power (W)
- Settings: CPU and temperature alerts (local toasts)
- Share snapshot includes session averages and power
- Metrics: ActivityManager lowMemory + battery mW estimate
- Docs cleanup

## 1.7.7
- Shizuku UserService shell (real elevated exec — not stripped newProcess alone)
- System back on Settings/Tests/Sensors/About returns to More (does not exit app)
- Active Apps: real Refresh button when elevated
- Status shows svc=/shell=; probe uses echo FERN_OK

## 1.7.6
- Fix CI: add missing lookupLong/lookupFloat used by Active Apps

## 1.7.5
- Per-app RAM via IActivityManager (works when shell is blocked by R8)
- Keep rules so Shizuku.newProcess is not stripped in release
- Stronger shell probe; package name fuzzy match for RAM/CPU rows
- Force-stop toast; status shows np=/shell=

## 1.7.4
- CRITICAL: 1.7.3 never shipped (Prefs compile error) — fixed
- Refresh rate now applies immediately (fast loop; elevated metrics on separate 3s loop)
- Toast confirms refresh interval when changed
- Skip blocking dumpsys cpuinfo that forced ~5s updates
- Shizuku: private newProcess reflection + main-thread Grant + Toast feedback
- Force-stop via IActivityManager; per-app RAM/CPU when elevated shell works

## 1.7.3
- Fix Advanced/Shizuku for real: binder newProcess shell + IActivityManager force-stop
- Grant button shows Toast feedback; opens Shizuku if service is down
- When elevated: accurate CPU (no est.), per-app RAM/CPU, working Stop
- Settings (refresh rate etc.) persist with commit and re-apply immediately

## 1.7.2
- Shizuku: permission cache + auto-sync on binder (Grant works after allow in Shizuku)
- Diagnostic line shows package / binder / version / perm
- Active Apps: per-app CPU % and RAM when elevated
- Clearer Advanced status when service is up but not yet granted

## 1.7.1
- Fix Shizuku: register ShizukuProvider so the binder is delivered
- Binder received/dead listeners + sticky refresh
- Clearer Advanced status when service is up but permission is missing
- More reliable elevated shell (service + reflection)

## 1.7.0
- Advanced mode (optional): Shizuku or root — off by default in Settings
- When elevated: thermal zones for Home Thermal bar, per-app memory on Active Apps, force-stop
- Honest status labels (Shizuku / Root / Unavailable)

## 1.6.2
- Home: Thermal bar under CPU/RAM (battery °C)
- < 40°C Normal · 40–50°C Overheating · 50°C+ Extreme
- Color-coded progress + system thermal label when available

## 1.6.1
- Icons: storage folder, battery full/charging (no more star/menu)
- Tabs: always show labels; Details uses Memory icon
- Details: section icons, peak chips, cleaner SpecRows
- Tests: removed duplicate sensors list (use More → Sensors)
- More: dedicated About screen; About removed from Settings

## 1.6.0
- Navigation: Home · Details · Active Apps · More
- Active Apps: optional Usage access — recent foreground apps, time windows, system filter
- More menu: Tests, Settings, Sensors (data-driven list)
- Sensors: full device list with details + optional live values
- Honest UI: no per-app CPU/RAM claims; open system App info on tap

## 1.5.35
- Overview: soft Live status chip, roomier Trends, taller sparklines
- Sleep-friendly density: slightly larger card padding, quieter progress tracks
- Gauge/bar motion remains 900ms ease-out for calm updates

## 1.5.34
- Details: clearer hardware section header and subtitle

## 1.5.33
- UI: calmer Overview hierarchy, zero-elevation cards, smoother gauge/bar motion
- UI: refined top bar + status bar contrast, roomier metric spacing
- Theme: OLED-friendlier dark surfaces, consistent corner radii


## 1.5.22 — 2026-09-17

### Widgets
- Glass-style panel, thicker ring, mint accents
- Battery shows temp when available; RAM titled Memory

### UI / UX
- Overview section label, refined gauge captions

## 1.5.21 — 2026-09-17

### Metrics
- CPU layering: `/proc/stat` deltas → `dumpsys cpuinfo` → loadavg
- Clock: average `scaling_cur_freq` across cores; max from highest `cpuinfo_max_freq`

### UI
- Soft surface elevation, larger gauge percentage, refined top bar

## 1.5.20 — 2026-09-17

### Docs
- Release notes on GitHub Releases expanded for the 1.5.x line

## 1.5.19 — 2026-09-17

### UX
- Home trends: only CPU, RAM, and network (dropped slow battery/storage sparks)
- Tighter gauges, bars, and spark heights — less visual noise

## 1.5.18 — 2026-09-16

### UX
- Light haptic when switching tabs (if haptics enabled in Settings)
- Home status line: Live / Updated … without duplicating the app title under the top bar
- Softer sparkline strokes and fills; trend history capped at 36 samples

### Docs
- README aligned with current tabs, metrics, and UX
- This changelog added for release notes

## 1.5.17 — 2026-09-16

### UX
- Leaner Home header and clearer “Live / Updated” wording
- Thermal shown only when meaningful

## 1.5.16 — 2026-09-16

### UI
- Refined Material 3 green palette (light + near-black dark)
- Custom typography scale
- Center-aligned top app bar
- Fade transitions between tabs
- Navigation bar labels only when selected
- Calmer `surfaceContainer` cards; thinner progress tracks

## 1.5.15 — 2026-09-16

### Tests
- Live magnetometer readout (µT)

## 1.5.14 — 2026-09-16

### Tests
- Ambient light sensor (lx)
### Docs
- README feature table expanded

## 1.5.13 — 2026-09-16

### Features
- **Tests** tab: full-screen color panels, vibration, accel/gyro, touch counter, sensor list
- `VIBRATE` permission for the hardware vibration check
### Fix
- Restored Material Icons Extended so Battery / Science icons resolve in CI

## 1.5.12 — 2026-09-16

### Features
- Free RAM, sensor count, locale, timezone
- Optional external storage when distinct from internal

## 1.5.11 — 2026-09-16

### Features (DevInfo-style details)
- Battery voltage (mV), current (mA), technology
- Display resolution, DPI, refresh rate
- Security patch, kernel version
- Current CPU MHz and governor

## 1.5.10 — 2026-09-16

### Fix
- CPU no longer stuck at “0% est.”: multi-path `/proc/stat`, dual-sample + cross-tick, loadavg fallback
### About
- Launcher leaf artwork; link to GitHub repo

## Earlier

- Live gauges and sparklines for CPU, RAM, battery, storage, network
- Material 3 themes (Auto / Light / Dark)
- Widgets, share snapshot, pause sampling in background
- CI debug/release APKs on Releases
