YS NEO4K GLASS — V0.8.0 Alpha

This is a UI-only refinement based on the working V0.7.4.4 source.

Changes:
- Liquid Glass top header with search, mic, notifications, account, subscription status, and clock.
- Refined sidebar and home hero banner.
- Larger movie and series posters with focus glow and server-provided quality labels.
- Netflix-style horizontal category shelves on the Movies and Series pages.
- Category loading remains on-demand to avoid large startup requests and memory pressure.
- Minor Live TV glass-panel styling improvements; category/channel loading and direct channel playback are retained.

Preserved:
- HTTP service integration and cleartext configuration.
- Encrypted saved account using Android Keystore.
- Existing Catalog API, authentication, channel playback, favorites, history, and series episodes.

Version: versionCode 16 / versionName 0.8.0-alpha.

Patch files to replace in the GitHub repository:
1. app/build.gradle.kts
2. app/src/main/java/com/ys/neo4kglass/MainActivity.kt
3. app/src/main/java/com/ys/neo4kglass/LiveBrowser.kt
4. README.md (optional documentation update)

Build through GitHub Actions or with Gradle 8.9 and Android SDK 35:
gradle :app:assembleDebug --no-daemon

The current environment did not have Gradle/Android SDK installed, so no APK build is claimed here. Run the GitHub Actions workflow and verify the APK on the PICO 4 Ultra before replacing the installed version.
