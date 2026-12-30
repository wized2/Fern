# CLAUDE.md

Fern is an offline Android system monitor: Kotlin, Jetpack Compose, Material 3, minSdk 26, compile/target SDK 35, JDK 17. Flavors are `stable` (`com.endroid.fern`) and `beta` (`com.endroid.fern.beta`); debug builds add `.debug`.

## Commands

```bash
./gradlew testStableDebugUnitTest     # unit tests
./gradlew assembleBetaDebug           # beta debug build
./gradlew assembleStableRelease       # release build
```

Building needs the Android SDK. Without it, CI (`.github/workflows/build.yml`) is the only compiler and test run, so push and wait for it. Pushes that touch only `**.md`, `assets/**`, `api/**` or `vercel.json` skip CI.

## Layout

Sources are under `app/src/main/java/com/endroid/fern/`:

- `ui/`: Compose screens
- `monitor/`: readers, plus pure `*Math` and `MetricsParse` helpers
- `data/`: preferences and app language
- `widget/`, `overlay/`, `shell/`: home-screen widgets, floating overlay, Shizuku service
- `FernViewModel.kt`: sampling loop and state

See `docs/DEVELOPMENT.md` for which file does what and `docs/ARCHITECTURE.md` for the design.

## Conventions

- Put logic in pure functions without `Context` and test it in `app/src/test/java/com/endroid/fern/`.
- Fern has no internet or location permission, no analytics and no ads. Keep it that way.
- Format exported numbers with `Locale.US`. Quote CSV text with `AppMath.csvField`.
- New UI text goes in `res/values/strings.xml` and every `values-*` translation. Much older text is still hardcoded.
- A new language must also be added to `resourceConfigurations` in `app/build.gradle.kts`, `res/xml/locales_config.xml` and `AppLanguages.supported`.

## Branches and releases

- Branch from `beta` and open pull requests against `beta`. Merge only when the maintainer says so.
- **A push to `main` publishes a GitHub release** for the `versionName` in the code. Never promote without bumping it, or the existing release APK is overwritten.
- A release bumps `versionCode` and `versionName` in `app/build.gradle.kts`, and updates `CHANGELOG.md`, `RELEASE_NOTES.md`, `softwareVersion` in `index.html`, and `fastlane/metadata/android/en-US/changelogs/` (`<versionCode>.txt` and `default.txt`).
- Releases carry only `Fern-release.apk`.
- While the F-Droid submission is pending, do not move tag `v1.17.1`, replace its release asset, or edit `docs/fdroid/`.
