# Dependencies

Everything Tentacle is built with, everything that ships inside it, and the tools that check it, with
exact versions and licences.

- **Generated:** 2026-12-19, for **Tentacle 0.8.0 (build 15)**: the move to AGP 9.5, Gradle 9.9, Kotlin
  2.5 and the newest stable libraries, plus a fix for a Guava advisory (see the
  [security assessment](SECURITY_ASSESSMENT.md#60-dependency-update-080)).
- **Verified:** every artifact, version and licence below was checked against the resolved graph and each
  artifact's POM, and the merged manifest against the release APK.
- **Source of every version:** the resolved Gradle dependency graph, not the requested versions.
- **Source of every licence:** the artifact's published POM.
- **Regenerating:** see [the end of this page](#regenerating-this-page).

**At a glance**

| | Count | Licences |
|---|---|---|
| Libraries in the release APK | **121** artifacts (12 declared directly, the rest transitive) | 121 Apache-2.0 |
| Test-only libraries | 2 | EPL-1.0, BSD-3-Clause |
| Gradle plugins | 2 (+ their build-time dependencies) | Apache-2.0 |
| Known vulnerabilities | **0** ([OSV](https://osv.dev), checked 2026-12-19) | |
| CI actions | 5 steps from 4 actions, each pinned to a commit SHA | MIT |
| Held back on purpose | None. Every library and tool is on its newest stable release (see [section 9](#9-held-back-versions)) | |

All licences are permissive and compatible with any licence you choose for Tentacle itself. Apache-2.0
asks you to keep the notices; see [Licence obligations](#licence-obligations).

---

## 1. Toolchain

| Component | Version | Where it's set | Notes |
|---|---|---|---|
| Gradle | **9.9.4** | `gradle/wrapper/gradle-wrapper.properties` | The wrapper verifies the distribution's SHA-256 (`distributionSha256Sum`) before running it. The wrapper JAR matches Gradle's published checksum. |
| Android Gradle Plugin (AGP) | **9.5.3** | `build.gradle.kts` | Needs Gradle 9.6+, JDK 17+ and Build-Tools 36. Bundles **R8 9.5.29** (from the release build's mapping file). |
| Kotlin (compiler) | **2.5.0** | `build.gradle.kts` (the Compose compiler plugin's version) | AGP 9 compiles Kotlin itself ("built-in Kotlin"): there is no `org.jetbrains.kotlin.android` plugin. AGP 9.5 asks for Kotlin Gradle plugin 2.2.10, and Gradle aligns it to the Compose plugin's 2.5.0. R8 9.5.29 reads Kotlin 2.5 metadata (clean release build). |
| Compose compiler | **2.5.0** | `build.gradle.kts` | Plugin `org.jetbrains.kotlin.plugin.compose`, versioned with Kotlin. |
| JDK used to build | **JetBrains Runtime 21.0.11** (local), **Temurin 21** (CI) | Android Studio → Gradle JDK, or `JAVA_HOME`; CI: `actions/setup-java` | JDK 17 or newer (AGP 9.5's minimum). |
| Java/Kotlin bytecode target | **17** | `app/build.gradle.kts` (`compileOptions`, `jvmTarget`) | |
| Gradle's embedded Kotlin (build scripts only) | 2.4.21 | Bundled with Gradle | Not used for app code. |

## 2. Android SDK

| Component | Version | Notes |
|---|---|---|
| `compileSdk` | **37.2** (Android 17, minor SDK 2) | Compose 1.13 needs 37.1+, and core 1.20 / lifecycle 2.11 need 37. Set with AGP 9's `compileSdk { version = release(37) { minorApiLevel = 2 } }`. AGP installs the platform automatically on the first build. Compiling against it doesn't change runtime behaviour. |
| `targetSdk` | **36** (Android 16) | What Google Play requires (since 2026-08-31). Moving to 37 opts the app into Android 17's behaviour changes, so it's a separate, tested change. |
| `minSdk` | **26** (Android 8.0) | |
| SDK Build-Tools | **36.0.0** | AGP 9.5.3's default and minimum. |
| SDK Platform | android-37.2 | android-34, android-36 and android-37.0 are also installed but unused. |
| Platform-Tools (adb) | 37.0.1 | For installing and debugging only. |
| Android Auto Desktop Head Unit | 2.0 | For testing Android Auto without a car. Optional. |

## 3. Gradle plugins

| Plugin ID | Version | Purpose |
|---|---|---|
| `com.android.application` | 9.5.3 | Builds the Android app (manifest merging, resources, Kotlin compilation, R8, signing, lint). |
| `org.jetbrains.kotlin.plugin.compose` | 2.5.0 | The Compose compiler (turns `@Composable` functions into UI code). Its version also sets the Kotlin version. |

These run only at build time. Their full dependency tree (about 330 lines, including AGP's internals such
as lint, bundletool and protobuf, and the Kotlin Gradle plugin) is in
[`dependency-tree/build-plugins.txt`](dependency-tree/build-plugins.txt). Nothing from it is packaged into
the app.

## 4. Declared dependencies (`app/build.gradle.kts`)

These are the 12 libraries Tentacle asks for directly. Everything else in section 5 is pulled in by them.

| Library | Version | Purpose in Tentacle |
|---|---|---|
| `org.jetbrains.kotlin:kotlin-stdlib` | 2.5.0 | Kotlin standard library (added by AGP's built-in Kotlin). |
| `androidx.core:core-ktx` | 1.20.0 | Android compatibility helpers: `SharedPreferences.edit {}`, `NotificationManagerCompat`, `ContextCompat`, window insets. |
| `com.squareup.okhttp3:okhttp` | 5.5.1 | HTTP client for all server calls and audio streaming. Redirects are disabled; an interceptor adds the token only for the signed-in server. OkHttp 5 ships its Android code as `okhttp-android`. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | Background work (network, disk) off the main thread. |
| `org.jetbrains.kotlinx:kotlinx-coroutines-guava` | 1.11.0 | Bridges coroutines and Guava `ListenableFuture`, which Media3's session API uses. |
| `androidx.media3:media3-exoplayer` | 1.11.1 | The audio player (ExoPlayer): streaming, buffering, gapless playback, audio focus. |
| `androidx.media3:media3-datasource-okhttp` | 1.11.1 | Lets ExoPlayer stream through Tentacle's OkHttp client (and its auth rules). |
| `androidx.media3:media3-session` | 1.11.1 | `MediaLibraryService`/`MediaSession`: Android Auto, lock screen, notification, Bluetooth, the phone app's controller. |
| `androidx.compose:compose-bom` | 2026.12.00 | Bill of materials that pins all Compose library versions. |
| `androidx.compose.ui:ui` | 1.13.1 (from the BOM) | Compose UI toolkit. |
| `androidx.compose.material3:material3` | 1.5.0 (from the BOM) | Material 3 components and theming (the green light/dark theme), including the secure password field on the sign-in screen. |
| `androidx.activity:activity-compose` | 1.13.1 | Hosts Compose in the activity; edge-to-edge and back handling. |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.1 | Lifecycle-aware state collection in Compose (`collectAsStateWithLifecycle`). |

**Version constraint:** `com.google.guava:guava` is required at **33.8.0-android** or later. Guava comes
in through Media3 and kotlinx-coroutines-guava, and Media3 1.11.1 still asks for 33.3.1, which is affected
by GHSA-xxph-c9ww-hj94 (CVE-2026-102554, fixed in 33.7.2-android).

Test-only (not in the app):

| Library | Version | Licence | Purpose |
|---|---|---|---|
| `junit:junit` | 4.13.2 | Eclipse Public License 1.0 | Unit test framework. |
| `org.hamcrest:hamcrest-core` | 1.3 | New BSD License | Matchers used by JUnit. |

## 5. Everything in the release APK (resolved)

All **121** artifacts on the release runtime classpath, at the version Gradle actually resolved. When two
libraries ask for different versions, the higher one wins. The full tree, showing who requires what, is in
[`dependency-tree/release-runtime.txt`](dependency-tree/release-runtime.txt).

Some artifacts are split per platform, for example `annotation` and `annotation-jvm`, or `ui` and
`ui-android`. Both halves are listed. `listenablefuture:9999.0-empty-to-avoid-conflict-with-guava` is an
intentionally empty placeholder that stops a duplicate of a class Guava already provides.

### 5.1 Media3 (playback and media session) — 9 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `androidx.media3` | `media3-common` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-container` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-database` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-datasource` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-datasource-okhttp` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-decoder` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-exoplayer` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-extractor` | 1.11.1 | Apache-2.0 |
| `androidx.media3` | `media3-session` | 1.11.1 | Apache-2.0 |

### 5.2 Jetpack Compose (phone UI) — 35 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `androidx.compose` | `compose-bom` | 2026.12.00 | Apache-2.0 |
| `androidx.compose.animation` | `animation` | 1.13.1 | Apache-2.0 |
| `androidx.compose.animation` | `animation-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.animation` | `animation-core` | 1.13.1 | Apache-2.0 |
| `androidx.compose.animation` | `animation-core-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.foundation` | `foundation` | 1.13.1 | Apache-2.0 |
| `androidx.compose.foundation` | `foundation-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.foundation` | `foundation-layout` | 1.13.1 | Apache-2.0 |
| `androidx.compose.foundation` | `foundation-layout-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.material` | `material-ripple` | 1.13.1 | Apache-2.0 |
| `androidx.compose.material` | `material-ripple-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.material3` | `material3` | 1.5.0 | Apache-2.0 |
| `androidx.compose.material3` | `material3-android` | 1.5.0 | Apache-2.0 |
| `androidx.compose.material3` | `material3-ripple` | 1.5.0 | Apache-2.0 |
| `androidx.compose.material3` | `material3-ripple-android` | 1.5.0 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-annotation` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-annotation-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-retain` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-retain-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-saveable` | 1.13.1 | Apache-2.0 |
| `androidx.compose.runtime` | `runtime-saveable-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-geometry` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-geometry-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-graphics` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-graphics-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-text` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-text-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-unit` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-unit-android` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-util` | 1.13.1 | Apache-2.0 |
| `androidx.compose.ui` | `ui-util-android` | 1.13.1 | Apache-2.0 |

### 5.3 Other AndroidX — 57 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `androidx.activity` | `activity` | 1.13.1 | Apache-2.0 |
| `androidx.activity` | `activity-compose` | 1.13.1 | Apache-2.0 |
| `androidx.activity` | `activity-ktx` | 1.13.1 | Apache-2.0 |
| `androidx.annotation` | `annotation` | 1.10.0 | Apache-2.0 |
| `androidx.annotation` | `annotation-experimental` | 1.4.1 | Apache-2.0 |
| `androidx.annotation` | `annotation-jvm` | 1.10.0 | Apache-2.0 |
| `androidx.arch.core` | `core-common` | 2.2.0 | Apache-2.0 |
| `androidx.arch.core` | `core-runtime` | 2.2.0 | Apache-2.0 |
| `androidx.autofill` | `autofill` | 1.0.0 | Apache-2.0 |
| `androidx.collection` | `collection` | 1.6.0 | Apache-2.0 |
| `androidx.collection` | `collection-jvm` | 1.6.0 | Apache-2.0 |
| `androidx.collection` | `collection-ktx` | 1.6.0 | Apache-2.0 |
| `androidx.concurrent` | `concurrent-futures` | 1.2.0 | Apache-2.0 |
| `androidx.core` | `core` | 1.20.0 | Apache-2.0 |
| `androidx.core` | `core-ktx` | 1.20.0 | Apache-2.0 |
| `androidx.core` | `core-viewtree` | 1.0.0 | Apache-2.0 |
| `androidx.customview` | `customview-poolingcontainer` | 1.0.0 | Apache-2.0 |
| `androidx.emoji2` | `emoji2` | 1.7.0 | Apache-2.0 |
| `androidx.exifinterface` | `exifinterface` | 1.3.6 | Apache-2.0 |
| `androidx.graphics` | `graphics-path` | 1.1.0 | Apache-2.0 |
| `androidx.graphics` | `graphics-shapes` | 1.0.1 | Apache-2.0 |
| `androidx.graphics` | `graphics-shapes-android` | 1.0.1 | Apache-2.0 |
| `androidx.interpolator` | `interpolator` | 1.0.0 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-common` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-common-java8` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-common-jvm` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-livedata-core` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-process` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-runtime` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-runtime-android` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-runtime-compose` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-runtime-compose-android` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-runtime-ktx` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-runtime-ktx-android` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-service` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-viewmodel` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-viewmodel-android` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-viewmodel-ktx` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-viewmodel-savedstate` | 2.11.1 | Apache-2.0 |
| `androidx.lifecycle` | `lifecycle-viewmodel-savedstate-android` | 2.11.1 | Apache-2.0 |
| `androidx.media` | `media` | 1.7.0 | Apache-2.0 |
| `androidx.navigationevent` | `navigationevent` | 1.1.0 | Apache-2.0 |
| `androidx.navigationevent` | `navigationevent-android` | 1.1.0 | Apache-2.0 |
| `androidx.navigationevent` | `navigationevent-compose` | 1.1.0 | Apache-2.0 |
| `androidx.navigationevent` | `navigationevent-compose-android` | 1.1.0 | Apache-2.0 |
| `androidx.profileinstaller` | `profileinstaller` | 1.4.0 | Apache-2.0 |
| `androidx.savedstate` | `savedstate` | 1.5.0 | Apache-2.0 |
| `androidx.savedstate` | `savedstate-android` | 1.5.0 | Apache-2.0 |
| `androidx.savedstate` | `savedstate-compose` | 1.5.0 | Apache-2.0 |
| `androidx.savedstate` | `savedstate-compose-android` | 1.5.0 | Apache-2.0 |
| `androidx.savedstate` | `savedstate-ktx` | 1.5.0 | Apache-2.0 |
| `androidx.startup` | `startup-runtime` | 1.2.0 | Apache-2.0 |
| `androidx.tracing` | `tracing` | 1.2.0 | Apache-2.0 |
| `androidx.versionedparcelable` | `versionedparcelable` | 1.1.1 | Apache-2.0 |
| `androidx.window` | `window` | 1.5.0 | Apache-2.0 |
| `androidx.window` | `window-core` | 1.5.0 | Apache-2.0 |
| `androidx.window` | `window-core-android` | 1.5.0 | Apache-2.0 |

### 5.4 Kotlin and JetBrains — 10 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `org.jetbrains` | `annotations` | 23.0.0 | Apache-2.0 |
| `org.jetbrains.kotlin` | `kotlin-stdlib` | 2.5.0 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-coroutines-android` | 1.11.0 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-coroutines-bom` | 1.11.0 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-coroutines-core` | 1.11.0 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-coroutines-core-jvm` | 1.11.0 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-coroutines-guava` | 1.11.0 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-serialization-bom` | 1.7.3 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-serialization-core` | 1.7.3 | Apache-2.0 |
| `org.jetbrains.kotlinx` | `kotlinx-serialization-core-jvm` | 1.7.3 | Apache-2.0 |

### 5.5 Square (HTTP) — 4 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `com.squareup.okhttp3` | `okhttp` | 5.5.1 | Apache-2.0 |
| `com.squareup.okhttp3` | `okhttp-android` | 5.5.1 | Apache-2.0 |
| `com.squareup.okio` | `okio` | 3.18.1 | Apache-2.0 |
| `com.squareup.okio` | `okio-jvm` | 3.18.1 | Apache-2.0 |

### 5.6 Google (Guava and annotations) — 5 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `com.google.errorprone` | `error_prone_annotations` | 2.52.0 | Apache-2.0 |
| `com.google.guava` | `failureaccess` | 1.0.3 | Apache-2.0 |
| `com.google.guava` | `guava` | 33.8.0-android | Apache-2.0 |
| `com.google.guava` | `listenablefuture` | 9999.0-empty-to-avoid-conflict-with-guava | Apache-2.0 |
| `com.google.j2objc` | `j2objc-annotations` | 3.1 | Apache-2.0 |

### 5.7 Other — 1 artifacts

| Group | Artifact | Version | Licence |
|---|---|---|---|
| `org.jspecify` | `jspecify` | 1.0.1 | Apache-2.0 |

## 6. Components the libraries add to the app manifest

Libraries can add their own components to the merged manifest. These end up in the release APK:

| Component | Added by | Exported | Protection |
|---|---|---|---|
| `androidx.media3.session.BluetoothValidationActivity` | media3-session | yes | Requires `android.permission.BLUETOOTH_PRIVILEGED`, so only the system Bluetooth stack can start it. |
| `androidx.startup.InitializationProvider` | androidx.startup | no | Runs library initializers at app start (emoji, lifecycle, profile installer). |
| `androidx.profileinstaller.ProfileInstallReceiver` | androidx.profileinstaller | yes | Requires `android.permission.DUMP` (system and adb only). Installs baseline performance profiles. |
| Permission `ACCESS_NETWORK_STATE` | Media3, and Tentacle itself since 0.6.0 | | Media3: react to connectivity changes. Tentacle: see whether a VPN is up for the optional Tailscale feature. Install-time; network state only. |
| Permission `app.tentacle.music.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | androidx.core | | Internal, signature-level. Keeps runtime-registered receivers private to the app. |

Tentacle's own components (the launcher activity, `PlaybackService`, `ArtworkProvider`) are described in
[ARCHITECTURE.md](ARCHITECTURE.md#components). Tentacle's own manifest also declares:

| Declaration | Values | Why |
|---|---|---|
| Permissions | `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `ACCESS_NETWORK_STATE` | Streaming, background playback, staying awake while streaming, VPN detection (Tailscale) |
| Package visibility (`<queries>`) | `com.google.android.projection.gearhead`, `com.google.android.googlequicksearchbox`, `com.google.android.carassistant`, `com.google.android.gms`, `com.tailscale.ipn` | Recognising Android Auto, Assistant and Google-signed callers (`ClientAccess`), and detecting the Tailscale app |

## 7. Other building blocks

- **Jellyfin server API.** Tentacle speaks the Jellyfin REST API directly (no Jellyfin SDK library). It
  was tested against Jellyfin Server 10.11.11. The endpoints used are listed in
  [ARCHITECTURE.md](ARCHITECTURE.md#jellyfin-api-endpoints).
- **Tailscale (optional, 0.6.0+).** Not a library: Tentacle sends the installed Tailscale app its public
  automation broadcasts (`com.tailscale.ipn.CONNECT_VPN` / `DISCONNECT_VPN`, to `IPNReceiver`) and
  nothing else. It was tested with Tailscale 1.102.4 for Android. See
  [ARCHITECTURE.md](ARCHITECTURE.md#tailscale-optional).
- **Icons.**
  - The Tentacle logo was created for the project owner with ChatGPT. The source files are in
    [`branding/`](../branding/).
  - The launcher icons (adaptive, round and themed), the in-app logos and the 512 px Play Store icon are
    all generated from the logo. Since 0.6.4, the launcher and Play Store icons are on black.
  - All other icons are [Material Design icons](https://fonts.google.com/icons) (Apache-2.0), stored as
    vector drawables in `app/src/main/res/drawable/`.
  - The shuffle and repeat buttons in Android Auto and the notification use Media3's built-in icons.
- **No other services.** No analytics, crash reporting, ads, Firebase or Google Play Services libraries.

## 8. CI and repository tooling

These check every change; none of it ships in the app.

| Tool | Version | Role |
|---|---|---|
| GitHub Actions runner | `ubuntu-latest` | Runs the **Android CI** workflow (`.github/workflows/android.yml`) on every push to `main` and every pull request. It has read-only permissions and no secrets. |
| `actions/checkout` | v7.0.1 (`3d3c42e5…`) | Checks out the code, with `persist-credentials: false` so the token isn't left on disk. |
| `gradle/actions/wrapper-validation` | v6.5.0 (`e8fca55a…`) | Fails if `gradle-wrapper.jar` isn't an official Gradle release. |
| `actions/setup-java` | v6.3.0 (`d1374f8a…`) | Installs Temurin JDK 21. |
| `gradle/actions/setup-gradle` | v6.5.0 (`e8fca55a…`) | Sets up Gradle and its cache. The build then runs the unit tests (debug and release), lint (debug and release) and an R8-shrunk release build. |
| `actions/upload-artifact` | v7.0.2 (`cf430e03…`) | Keeps the test and lint reports for 14 days. |
| `gradle/actions/dependency-submission` | v6.5.0 (`e8fca55a…`) | **Dependency submission** workflow (`.github/workflows/dependency-submission.yml`): on every push to `main` and weekly, sends GitHub the full resolved dependency graph, so Dependabot alerts cover transitive libraries too (Guava's advisory in 0.8.0 came in through Media3 and raised no alert before). It runs only for code on `main`, with `contents: write` for the submission. |
| GitHub CodeQL | Default setup, `default` query suite | Code scanning of the Java/Kotlin code and the workflows, on every push, pull request and weekly. |
| Dependabot | Weekly | Version-update pull requests for Gradle dependencies and GitHub Actions, plus alerts and security updates. The one ignore rule is in [section 9](#9-held-back-versions). |
| OSV | [osv.dev](https://osv.dev) batch API | Known-vulnerability check of the resolved libraries, run when this page is regenerated. |

Actions are pinned to full commit SHAs (the version is in a comment), so a moved or compromised tag
upstream can't change what runs. Only GitHub-owned and `gradle/*` actions are allowed to run.
Repository protections (secret scanning, push protection, private vulnerability reporting, the `main`
ruleset, Actions restrictions) are set by `scripts/github-hardening.ps1`; see the
[security assessment](SECURITY_ASSESSMENT.md#57-repository-and-supply-chain).

## 9. Held-back versions

As of 2026-12-19, every library, plugin, tool and CI action is on its newest stable release: Media3
1.11.1, kotlinx-coroutines 1.11.0 and JUnit 4.13.2 were already current, and everything else moved in
0.8.0.

| Setting | In use | Newest | Why |
|---|---|---|---|
| `targetSdk` | 36 | 37 | Not a library: raising it opts the app into Android 17's runtime behaviour changes, so it's a separate change with its own testing. 36 is what Google Play requires. |

**Dependabot** skips only new *major* AGP versions (a future AGP 10): a major AGP release is a migration
(DSL, defaults, Kotlin) and is done deliberately, as 0.8.0 did for AGP 9. Every other update arrives as a
weekly pull request that must pass CI.

## Licence obligations

- **Apache-2.0 (all 121 artifacts).** Redistribution is allowed, including in closed or differently-licensed
  apps. Keep the licence and any NOTICE files, and state changes if you modify the library. For an Android
  app, the usual practice is an "Open-source licences" screen or a `NOTICE`/`THIRD_PARTY_LICENSES` file in
  the repository that lists these libraries. This page can serve as the list.
- **Test-only EPL-1.0 and BSD libraries.** Not distributed with the app, so there are no obligations for
  users.
- **Tentacle's own licence.** Apache-2.0 (`LICENSE`), with attribution in `NOTICE`. Every licence above
  is compatible with it.

## Regenerating this page

```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath
./gradlew :app:dependencies --configuration releaseUnitTestRuntimeClasspath
./gradlew buildEnvironment
./gradlew --version
```

Save the output into `docs/dependency-tree/`, keeping each file's three `#` header lines, and replace the
`| Location:` line in `build-plugins.txt` with `<local JDK path>` (it shows your home folder). Licences
come from each artifact's POM
(`<licenses>`, following `<parent>` when a POM has none). Check for known vulnerabilities by sending the
resolved list to the OSV batch API (`https://api.osv.dev/v1/querybatch`, ecosystem `Maven`).

Before upgrading, check which compileSdk and AGP version a library needs:
- It's recorded in `META-INF/com/android/build/gradle/aar-metadata.properties` inside the AAR, and the
  build's `checkDebugAarMetadata` task fails if the app doesn't meet it. That's how Compose 1.13's need
  for compileSdk 37.1 showed up.
- For a new Kotlin version, check that the R8 AGP bundles can read its metadata. A release build that
  prints "An error occurred when parsing kotlin metadata" means it can't. The R8 version is in the first
  lines of `app/build/outputs/mapping/release/mapping.txt`.
