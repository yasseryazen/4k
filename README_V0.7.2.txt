YS NEO4K GLASS — V0.7.2 Connection/Login Patch

Purpose
- Separate account authentication from catalog loading.
- Verify the Xtream-compatible account first using the player_api.php user_info response.
- After successful authentication, enter the app immediately and load live TV, movies and series asynchronously in the background.
- Show a background catalog-loading indicator and a retry action if catalog loading fails.
- Preserve the simplified V0.7.1 login UI and encrypted credential storage from V0.7.

Why this addresses the long connection wait
The previous flow called CatalogApi.load() before leaving the login screen. That method authenticated and then waited for all live, movie and series category/catalog requests. Large catalogs or slow server responses could therefore keep the login spinner visible even after the credentials had already been accepted. V0.7.2 separates these phases.

Files in this patch
- app/src/main/java/com/ys/neo4kglass/MainActivity.kt
- app/src/main/java/com/ys/neo4kglass/Catalog.kt
- app/build.gradle.kts

Apply
Extract this ZIP into the root of the existing YS-NEO4K-GLASS repository and replace the matching files. Do not delete SessionStore.kt, LiveBrowser.kt, AndroidManifest.xml, resources, or the GitHub Actions workflow. Commit and push the changes, then wait for the GitHub Actions build to finish.

Server
http://tv.business-cloud-4.ru remains configured in the existing Credentials/SessionStore code. No username or password is included in this patch.

Verification status
Source changes were reviewed and the ZIP structure was checked. This environment does not have the complete Android Gradle project/Android SDK, so an APK build and live server test have not been performed. The app must be built and tested on the user's device.
