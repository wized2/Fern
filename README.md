<p align="center">
  <img src="assets/home-dark.png" width="230" alt="Fern home screen, dark theme"/>
</p>

<h1 align="center">Fern</h1>

<p align="center">English · <a href="README.es.md">Español</a></p>

<p align="center">
  <b>A live system pulse for Android.</b><br/>
  CPU, RAM, battery, storage and network in a calm Material You app.<br/>
  Offline · No ads · No trackers · Optional Shizuku / root
</p>

<p align="center">
  <a href="https://github.com/wized2/Fern/actions/workflows/build.yml"><img src="https://get-fern.vercel.app/api/badge?type=build" alt="Build status" height="20"/></a>
  <a href="https://github.com/wized2/Fern/releases/latest"><img src="https://get-fern.vercel.app/api/badge?type=release" alt="Latest release" height="20"/></a>
  <a href="LICENSE"><img src="https://get-fern.vercel.app/api/badge?type=license" alt="MIT license" height="20"/></a>
  <img src="https://get-fern.vercel.app/api/badge?type=android" alt="Android 8.0+" height="20"/>
  <img src="https://get-fern.vercel.app/api/badge?type=material" alt="Material You 3" height="20"/>
  <a href="https://github.com/wized2/Fern/stargazers"><img src="https://get-fern.vercel.app/api/badge?type=stars" alt="Stars" height="20"/></a>
</p>

<p align="center">
  <a href="https://github.com/wized2/Fern/releases/latest"><img src="assets/badges/download.svg" alt="Download APK" height="40"/></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.endroid.fern%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fwized2%2FFern%22%2C%22author%22%3A%22wized2%22%2C%22name%22%3A%22Fern%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%7D%22%7D"><img src="assets/badges/obtainium.svg" alt="Add to Obtainium" height="40"/></a>
  <a href="https://get-fern.vercel.app"><img src="assets/badges/website.svg" alt="Website" height="40"/></a>
  <a href="docs/DEVELOPMENT.md"><img src="assets/badges/docs.svg" alt="Docs" height="40"/></a>
</p>

## Screenshots

| Home (dark) | Home (light) | Details | Active apps | More |
|:---:|:---:|:---:|:---:|:---:|
| <img src="assets/home-dark.png" width="160" alt="Home, dark"/> | <img src="assets/home-light.png" width="160" alt="Home, light"/> | <img src="assets/details.png" width="160" alt="Details"/> | <img src="assets/apps.png" width="160" alt="Active apps"/> | <img src="assets/more.png" width="160" alt="More"/> |

## Why Fern

Most system monitors are full of ads or need root for the basics. Fern is a clean, offline monitor that explains what it sees in plain words, and only goes deeper (per-app stats, finer CPU sampling) when you opt in with Shizuku or root.

## Features

**Monitor**
- **Live dashboard:** CPU, RAM, battery, storage and network at a glance
- **Trends card on Home:** one scrubbable chart with a CPU / RAM / Net / Battery switcher, a live value, a rising / falling / steady chip and a low / average / peak strip
- **Trends screen:** touch to read any moment, compare with the previous period, see the busiest hour of the day, charging speed per session, and export history as CSV
- **Details on tap:** tap any Home card for live technical readings and a session low, average and high, with a *Copy summary* button
- **Hardware details:** foldable cards for processor, memory, display, cameras, operating system, connectivity and more
- **Active apps:** process view, with per-app CPU and RAM when elevated access is on
- **Installed apps:** every user and system app, with search, filters, a detail sheet (versions, SDKs, installer, size, signing certificate, permissions) and CSV export of the list

**Friendly by design**
- **Insights:** a mood badge and plain-language notes ("Storage is almost full") instead of raw numbers
- **Charging reminder:** a nudge to unplug at 80 / 90 / 95%, gentler on the battery
- **Material You:** seed colors (or type a hex code), light / dark / system, and an AMOLED-friendly dark theme
- **Compact home:** tighter spacing for small screens

**Always at hand**
- **Overlay** (optional): a compact temperature and RAM readout over other apps, with a quick settings tile
- **Details on tap, in Live trends:** tap the big number for the matching details; the Net tab shows signal, link speed, band, Wi-Fi standard, IP, SIM and roaming
- **Home-screen widgets:** Battery, RAM, Storage and a three-row Overview. Material You pills that follow your wallpaper and become tiles when resized taller; tap to refresh
- **Copy any value:** long-press a spec row to put its value on the clipboard
- **Sensors and tests:** search your sensors, open a live chart for any of them, and keep a saved list of hardware tests (touch, display, audio, sensors and more), tucked under *More* so Home stays clean
- **Languages:** English, Spanish, German, French, Brazilian Portuguese, Arabic and Turkish. Follow the system language or pick one under *Settings > Language*. Screens that are not translated yet stay in English

**Private**
- No account, no analytics, no ads, and nothing leaves your device

## Install

| Source | How |
|---|---|
| **GitHub** | Download `Fern-release.apk` from the [latest release](https://github.com/wized2/Fern/releases/latest) |
| **Obtainium** | [One-tap add](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.endroid.fern%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fwized2%2FFern%22%2C%22author%22%3A%22wized2%22%2C%22name%22%3A%22Fern%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%7D%22%7D), or add `https://github.com/wized2/Fern` as an app source |
| **F-Droid** | Submitted to the official repository, review pending |

Requires **Android 8.0 (API 26)** or newer.

### Verify the signature

Every release is signed with the same key. The SHA-256 of the signing certificate is:

```text
a97be3e0460cdae458250b8261d62b5abf79a06e4a6d9fe6d94b04daff513ed2
```

Check it with `apksigner verify --print-certs Fern-release.apk`. Releases are built to be reproducible, so a build from source can match the published APK byte for byte.

### Stable and beta

| Channel | Branch | Application id |
|---|---|---|
| Stable | `main` | `com.endroid.fern` |
| Beta | `beta` | `com.endroid.fern.beta` |

Both can be installed side by side.

## Elevated access

Open **Settings → Advanced mode** and grant Fern access in [Shizuku](https://shizuku.rikka.app/), or use root. Once connected you get finer CPU sampling and per-app memory and CPU on *Active apps*. Fern only runs what you switch on.

Having trouble? See [docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md).

## Privacy

There is no analytics SDK, and metrics stay on your device. See the [privacy policy](https://get-fern.vercel.app/privacy.html).

<details>
<summary><b>Permissions explained</b></summary>

Every permission in `app/src/main/AndroidManifest.xml`, in plain words:

| Permission | Used for | Optional? |
|---|---|---|
| `ACCESS_NETWORK_STATE` | Shows the network type (Wi-Fi, mobile, Ethernet) on the dashboard | No |
| `ACCESS_WIFI_STATE` | Wi-Fi signal, speed and band on the Network details | No |
| `VIBRATE` | A short buzz when you refresh by hand, and the vibration test | Yes, turn off *Haptic feedback* in Settings |
| `SYSTEM_ALERT_WINDOW` | Draws the floating overlay over other apps | Yes, only if you turn on the overlay |
| `FOREGROUND_SERVICE` | Keeps the overlay running while it is on screen | Yes, only while the overlay runs |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Same, for the overlay service | Yes, only while the overlay runs |
| `POST_NOTIFICATIONS` | Shows the small "overlay is running" notice | Yes, only while the overlay runs |
| `QUERY_ALL_PACKAGES` | Lists every installed app on *Installed apps*. Granted at install, no prompt; nothing leaves your device | No |
| `PACKAGE_USAGE_STATS` | Lists your active apps with their CPU and RAM use | Yes, only if you grant Usage access for *Active apps* |

</details>

## Build from source

You need JDK 17 and the Android SDK (compile SDK 35).

```bash
git clone https://github.com/wized2/Fern.git
cd Fern

./gradlew assembleStableDebug          # debug build
./gradlew testStableDebugUnitTest      # unit tests
./gradlew assembleStableRelease        # release build (see below)
```

Release builds use the signing key from the `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` environment variables. Without them, a local release build falls back to the debug key and is only for testing.

More detail: [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) · [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · [docs/ACCESSIBILITY.md](docs/ACCESSIBILITY.md)

## Contributing

First-time contributors are welcome.

1. Read [CONTRIBUTING.md](CONTRIBUTING.md) and [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for a quick setup.
2. Branch from **`beta`** and open your pull request against **`beta`**. Small docs fixes may target `main`.
3. Pick a [good first issue](https://github.com/wized2/Fern/labels/good%20first%20issue), [help wanted](https://github.com/wized2/Fern/labels/help%20wanted) or [contributor hunt](https://github.com/wized2/Fern/labels/contributor-hunt) item and say you're on it.

Good first pull requests: accessibility labels, empty states, unit tests, translations, and OEM quirks.

AI-assisted coding is welcome. You are responsible for what you submit, so review and test it before opening the pull request.

Stable releases are promoted from `beta` to `main`. Please follow the [Code of Conduct](CODE_OF_CONDUCT.md), and report security problems as described in [SECURITY.md](SECURITY.md).

### Feedback and ideas

Fern has no analytics and no internet permission, so your feedback is how it improves. Share what works, what confuses you and what you want next in [Discussions](https://github.com/wized2/Fern/discussions) or the [Ideas and feedback thread](https://github.com/wized2/Fern/issues/78), or open a [bug report](https://github.com/wized2/Fern/issues/new?template=bug_report.md) or [feature request](https://github.com/wized2/Fern/issues/new?template=feature_request.md).

## Related

**[Latch](https://github.com/wized2/Latch)** is a privacy-first, Tasker-style automation app on the same stack: local rules and optional Shizuku.

## License

[MIT](LICENSE) · Project Endroid

---

<p align="center">If Fern is useful, a ⭐ helps others find it.</p>
