# Development guide

Building, testing, debugging and releasing Tentacle. For how the code fits together, see
[ARCHITECTURE.md](ARCHITECTURE.md). For exact tool and library versions, see [DEPENDENCIES.md](DEPENDENCIES.md).

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Android Studio | Any recent version | Bundles the SDK manager. Its own JDK may be too new (see next row). |
| JDK | **17 or newer** (21 recommended) | Set **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**. AGP 9.5 needs at least 17. |
| Android SDK | Platform 37.2, Build-Tools 36.0.0 | Installed automatically on first build if missing (the licences must be accepted once, for example through Android Studio's SDK Manager). |
| Gradle | 9.9.4 (via the wrapper) | Don't install Gradle separately. The wrapper downloads and verifies it. |

## Building

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # unsigned, R8-shrunk: app/build/outputs/apk/release/
./gradlew bundleRelease        # App Bundle for Google Play: app/build/outputs/bundle/release/
```

On Windows use `gradlew.bat`. From Android Studio: **File → Open** the project folder, let it sync, then
**Run**.

**Release builds:**
- R8 code shrinking and obfuscation plus resource shrinking (`isMinifyEnabled`, `isShrinkResources`),
- `isDebuggable = false`,
- `proguard-rules.pro` strips `Log.d`/`Log.v` and forces `Log.isLoggable` to false as a second safeguard,
- diagnostic logging is also gated on `BuildConfig.DEBUG`.

## Checks

Run all of these before every change is merged:

```bash
./gradlew testDebugUnitTest testReleaseUnitTest   # unit tests (debug and release variants)
                                                  # (AGP 9 makes only debug ones by default; gradle.properties
                                                  #  sets android.onlyEnableUnitTestForTheTestedBuildType=false)
./gradlew lintDebug lintRelease                   # Android lint; any error fails the build
```

- **Unit tests** live in `app/src/test`. They're plain JVM tests (no device needed) and cover:
  - `SecurityChecksTest`: ID validation (traversal), LAN detection, the default scheme, stream URLs never
    carrying credentials, and the token only going to the signed-in server,
  - `PagingTest`: page size limits and overflow,
  - `ui/UiLogicTest`: artwork decode bounds, sign-in preflight and the HTTP warning, time formatting.
- **Lint** is configured with `abortOnError = true` and `checkReleaseBuilds = true`. A few rules are
  suppressed where the finding is intended, each with an explanation next to it:
  - `ExportedService` and `ExportedContentProvider`: Android Auto requires these components, and both
    check callers in code,
  - `MissingIntentFilterForMediaSearch`: see [ARCHITECTURE.md → Known limits](ARCHITECTURE.md#known-limits),
  - `InsecureBaseConfiguration`: cleartext is allowed for LAN servers, with a warning in the UI.

### Continuous integration (GitHub Actions)

`.github/workflows/android.yml` runs on every push to `main` and every pull request:
- **Checks:** Gradle wrapper validation, the unit tests (debug and release), lint (debug and release) and
  a release build.
- **Reports:** saved as an artifact of the run.
- **Permissions:** read-only (`contents: read`), and no secrets.

**Dependency submission** (`.github/workflows/dependency-submission.yml`) sends GitHub the full resolved
dependency graph on every push to `main` and weekly, so Dependabot alerts also cover indirect libraries
(such as Guava, which comes in through Media3).

Dependabot (`.github/dependabot.yml`) opens weekly update pull requests for Gradle and GitHub Actions
dependencies. It skips only new major AGP versions, which are done deliberately as migrations. The workflow's actions are pinned to commit SHAs, with a version comment Dependabot updates.

**Repository security settings** are applied by `scripts/github-hardening.ps1`:
- Dependabot alerts and security updates,
- private vulnerability reporting,
- secret scanning and push protection,
- code scanning (CodeQL default setup),
- GitHub Actions limited to GitHub-owned and `gradle/*` actions, with approval required for every outside
  contributor's workflow run,
- a ruleset protecting `main`.

The script is safe to run again at any time, and reports anything GitHub refuses.

**`main` is protected.** Every change goes through a pull request and must pass the Android CI `build`
check before merging. Force-pushes and deleting `main` are blocked.

## Running on a phone

1. Enable **Developer options** (tap **Build number** 7 times in About phone) and **USB debugging**.
2. Plug in the phone, accept the prompt, then:

```bash
./gradlew installDebug
```

The debug build shows "· debug" next to the version in Settings.

## Testing Android Auto

**Real car:**
1. Install the app.
2. In Android Auto settings, tap **Version** about 10 times, then turn on ⋮ → **Developer settings** →
   **Unknown sources**.
3. Connect to the car.

**Desktop Head Unit (DHU),** which shows the car screen in a window on your computer:
1. Install **Android Auto Desktop Head Unit Emulator** from Android Studio's SDK Manager (SDK Tools tab).
2. On the phone: Android Auto → ⋮ → **Start head unit server**.
3. On the computer:

```bash
adb forward tcp:5277 tcp:5277
```

4. Run `desktop-head-unit` from `<sdk>/extras/google/auto/`.

The Android Auto quality checklist that Play review applies is at
<https://developer.android.com/docs/quality-guidelines/car-app-quality>. Media apps are held to these rules:
- **MC-1:** artwork for every item,
- **MA-1:** no autoplay,
- **DR-3:** content loads within 10 s,
- **VC-1:** voice commands work.

## Debugging

- **Crashes:**

```bash
adb logcat -b crash
```

- **App log:** the tag is `Tentacle`. Release builds log only error types; debug builds include details.
  To follow it:

```bash
adb logcat -s Tentacle
```

- **Diagnostic logging** (debug builds only) is off by default. To enable it:

```bash
adb shell setprop log.tag.Tentacle DEBUG
```

- **Which apps connected to the player,** and whether they were refused: on the phone, open
  **Settings → Android Auto connections**. Nothing else is needed.
- **Media session state:**

```bash
adb shell dumpsys media_session
```

## Project conventions

- **Licence headers.** Every source file starts with:

```kotlin
// Copyright 2026 Mark Joseph
// SPDX-License-Identifier: Apache-2.0
```

  New files need the same header. Apache-2.0 requires forks to keep these notices and the `NOTICE` file.

- **Security rules have tests.** Anything that validates IDs, builds URLs or decides where the token goes
  needs a unit test in `SecurityChecksTest`.
- **IDs:** every ID that goes into a URL path goes through `requireSafeId`.
- **Stream URLs:** no credentials in URLs. Auth goes in headers, added by `JellyfinApi.AuthInterceptor`
  only for the signed-in server.
- **Media3 paging:** never return more items than the requested `pageSize` from a library callback. Media3
  treats it as fatal. Use `pageOf`/`pageStart` from `Paging.kt`.
- **Logging:** no personal data in logs. Use `JellyfinApi.warn` for errors (type only in release) and
  `JellyfinApi.debugLogging()` to gate diagnostics.
- **Test data:** no real server addresses, usernames, device names or IDs in tests, docs or comments.
- **Upgrading libraries:**
  - **Requirements:** check the library's `aar-metadata.properties` for `minCompileSdk` and
    `minAndroidGradlePluginVersion` first (the build's `checkDebugAarMetadata` task also enforces them).
  - **New Kotlin version:** check that the release build doesn't print "An error occurred when parsing
    kotlin metadata" (R8 too old for it).
  - **Kotlin version:** with AGP 9's built-in Kotlin, the Kotlin version is the Compose compiler plugin's
    version in `build.gradle.kts`.
  - **Afterwards:** update [DEPENDENCIES.md](DEPENDENCIES.md) and re-run the vulnerability check.

## Releasing

Everything still outstanding before a public release is tracked in
[§8.3 of the security assessment](SECURITY_ASSESSMENT.md#83-before-a-public-or-store-release).

### 1. Security checks

1. Run the full checks above (tests and lint, both variants).
2. Check dependencies against [OSV](https://osv.dev) (see [DEPENDENCIES.md](DEPENDENCIES.md#regenerating-this-page)).
3. Inspect the release APK's merged manifest, and confirm it's not debuggable and only the expected
   components are exported:

```bash
aapt2 dump xmltree --file AndroidManifest.xml app-release.apk
```

4. Scan the repository for secrets and personal data.
5. Update the [security assessment](SECURITY_ASSESSMENT.md).

### 2. Google Play

1. **Bump the version:** `versionCode` (must increase) and `versionName` in `app/build.gradle.kts`, and
   add an entry to [CHANGELOG.md](../CHANGELOG.md).
2. **Signing:**
   - Create an upload key once, and keep it (and its passwords) outside the repository. `.gitignore`
     already excludes `*.jks`, `*.keystore` and `keystore.properties`.
   - Enrol in Play App Signing.
3. **Build:** `./gradlew bundleRelease`, then sign the bundle with the upload key.
4. **Play Console:**
   - Host [PRIVACY.md](../PRIVACY.md) at a public URL.
   - Complete the Data safety form: data goes only to the user's own server, with no collection by the
     developer.
   - Opt in to Android Auto if you want it listed there. That adds the car-app-quality review.
5. **Listing:** state that Tentacle is unofficial and not affiliated with the Jellyfin project, and don't
   use Jellyfin's logo (Jellyfin's [branding guidelines](https://jellyfin.org/docs/general/contributing/branding/)).
6. **Target API:** Play requires `targetSdk` 36 for new apps and updates. Check each year's new deadline.

### 3. Still open before the first public release

- **Licence notices:** add an in-app "Open-source licences" screen or a `THIRD_PARTY_LICENSES` file.
  [DEPENDENCIES.md](DEPENDENCIES.md) lists every library and licence.
- **Translations:** move UI strings into `strings.xml` so the app can be translated (lint's `SetTextI18n`
  notes).
- **On-device checks:** Android Auto in a car, Bluetooth and the lock screen. See
  [§8.1 of the security assessment](SECURITY_ASSESSMENT.md#81-not-yet-verified-on-a-device).