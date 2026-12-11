# YS NEO4K GLASS — V0.8.1 Alpha

V0.8.1 aligns movie artwork with the series presentation: both sections use portrait-first poster artwork, identical horizontal category shelves, and larger posters on the home screen. The Xtream API fallback fields remain available for services that only provide `stream_icon`.

## V0.8.1 UI changes

- Glass-style top header with search, microphone and notification glyphs, account access, subscription status, and clock.
- Refined translucent sidebar and existing YS NEO4K GLASS branding.
- Larger cinematic hero typography and a quality badge only when the service supplies a matching quality value.
- Larger poster cards with clearer focus feedback, image framing, and quality labels.
- Movies and series now use Netflix-style horizontal shelves grouped by categories already loaded from the service.
- Category content remains on-demand: choosing a category loads it from the service. This avoids fetching every large catalog at startup and preserves the safer V0.7.4.4 loading strategy.
- Small visual refinements to the three-column Live TV browser. Category selection, channel selection, and direct playback logic are retained.

## Preserved functionality

- Existing HTTP service endpoint and cleartext network configuration.
- Existing account authentication and encrypted local credential storage using Android Keystore.
- Existing catalog API parsing, category loading, channel logos, direct playback, series episode retrieval, favorites, and watch history.
- Existing PICO 4 Ultra / Android TV remote-focus behavior and landscape layout approach.

The API and credential-storage source files are unchanged from V0.7.4.4. This update does not include server credentials.

## Build

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0, Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21.

Build from the project root:

```bash
gradle :app:assembleDebug --no-daemon
```

The APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The existing GitHub Actions workflow also builds the debug APK on pushes to `main` and on manual workflow dispatch.

## Validation note

The source changes were reviewed for Kotlin syntax and the catalog/authentication code was kept unchanged. A full Android Gradle build and device test were not available in the current execution environment; use the repository's GitHub Actions build to verify the APK before installing it.
