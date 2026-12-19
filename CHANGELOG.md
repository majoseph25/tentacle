# Changelog

All notable changes to Tentacle. Versions follow `versionName` / `versionCode` in `app/build.gradle.kts`.

## 0.8.0 (build 15) — 2026-12-19

### Security
- **Guava advisory fixed.** Guava (inside the app via Media3) had a new high-severity advisory,
  GHSA-xxph-c9ww-hj94 / CVE-2026-102554: deserializing crafted data could exhaust memory. Tentacle never
  deserializes Java objects, so the practical risk was low. Guava is now required at 33.8.0-android
  (fixed in 33.7.2). No library in the app has a known vulnerability (OSV, 2026-12-19). Details are in the
  [security assessment](docs/SECURITY_ASSESSMENT.md#60-dependency-update-080).
- **Secure password field.** Sign-in uses Material 3's secure text field: the password can't be copied
  out of it, and each character shows only briefly.

### Dependencies
Everything is on its newest stable release.
- **Toolchain:** Android Gradle Plugin 8.13.2 → **9.5.3**, Gradle 8.14.5 → **9.9.4**, Kotlin 2.3.21 →
  **2.5.0**.
  - AGP 9 compiles Kotlin itself, so the separate Kotlin Android plugin is gone.
  - compileSdk is now **37.2** (needed by the new AndroidX libraries).
  - targetSdk stays at 36, as Google Play requires.
- **Libraries:**
  - Compose BOM 2026.06.01 → **2026.12.00** (Compose 1.13, Material 3 1.5),
  - androidx.core 1.17.0 → **1.20.0**,
  - Lifecycle 2.10.0 → **2.11.1**,
  - Activity 1.12.4 → **1.13.1**,
  - OkHttp 4.12.0 → **5.5.1**.

  The app now ships 121 libraries instead of 130, all Apache-2.0.
- **CI:** actions/setup-java 6.3.0, actions/upload-artifact 7.0.2 and gradle/actions 6.5.0, all pinned
  by commit SHA.
- **Dependabot** now skips only new major AGP versions; the earlier holds are gone.
- **Dependency submission:** a new workflow sends GitHub the full resolved dependency graph on every push
  to `main` and weekly, so Dependabot alerts also cover indirect libraries. Guava's advisory raised no
  alert before, because Guava comes in through Media3.

### Changed
- **Now playing seek bar** uses Compose's current slider API (no visible change).

## 0.7.2 (build 14) — 2026-10-02

### Added
- **Connection status in Settings → Account.** It always shows whether the connection to your server is
  encrypted: https://, encrypted by Tailscale, not encrypted on your home network, or not encrypted to a
  public address (a warning). The sign-in warning only ever appeared for http:// to a *public* address,
  so with a home server it never showed. Now an unencrypted home connection is visible too.

## 0.7.1 (build 13) — 2026-10-02

### Security (sixth review)
Full audit of the app, the release APK, the git history and the GitHub settings: no high- or
medium-severity issues. Details are in the
[security assessment](docs/SECURITY_ASSESSMENT.md#60a-review-6-071-full-audit).
- **Deeply nested server replies are refused.** A reply nested thousands of levels deep (from a hostile
  server, or tampered plain-HTTP traffic) could overflow the JSON parser and crash the app during sign-in.
  Replies nested more than 64 levels are now rejected before parsing.
- **GitHub Actions restrictions** were added to `scripts/github-hardening.ps1`: only GitHub's own actions
  and Gradle's may run, and workflows from outside contributors always need approval. Applied to the
  repository on 2026-10-02, after the merge; CI passes under them.

## 0.7.0 (build 12) — 2026-10-02

### Changed
- **Android Auto lists every artist and album by name.** Artists and Albums → A–Z showed a letter picker
  for libraries of more than 200. They now show every name alphabetically, with letter headings.
  - **Long lists** come 200 at a time (Android Auto can't load longer lists piece by piece), with a
    **More artists** / **More albums** row that continues the list.
  - **Switching views:** **Jump to a letter** at the top switches to the A–Z index, and **All … A–Z**
    switches back.
  - **New setting:** **Settings → Android Auto** chooses which view the car shows first (Full list by
    default).

### Documentation
- **`docs/DEPENDENCIES.md` re-verified against the build** (all 130 libraries, versions and licences, and
  the release APK's manifest). It now also covers CI and code scanning, Tentacle's own permissions and
  package visibility, the Tailscale integration, and a table of held-back versions with the reason for
  each.

## 0.6.4 (build 11) — 2026-10-01

### Changed
- **The app icon has a black background everywhere.** It was white in the launcher and Android Auto,
  but the logo appears on black inside the app. The Google Play icon (`branding/play-store-icon-512.png`)
  is regenerated on black to match.

## 0.6.3 (build 10) — 2026-10-01

### Security (fifth review)
Full audit of the app, build and CI: no high-severity issues. Details are in the
[security assessment](docs/SECURITY_ASSESSMENT.md#60b-review-5-063-full-audit).
- **"Add to queue" capped** (medium). A single request could expand into tens of thousands of songs and
  hundreds of server requests. The total added is now capped at 500 songs.
- **Voice queries capped** at 100 characters, like the search bar.
- **Artwork cache capped by size** (64 MB) as well as by number of files.
- **CI no longer keeps its GitHub token on disk** during the build (`persist-credentials: false`).
- **The access check only trusts system-verified app IDs.** An unused option that would have trusted an
  app-supplied package name is removed.
- **Server redirect messages shortened and cleaned** before they're shown.

### Fixed
- **Recovery no longer starts playback by itself.** Recovering from a network error or an unsupported
  file format could start a paused player. It now keeps the play/pause state.
- **Tailscale "Connect now" isn't ignored.** Tapping it while an automatic check was running now makes a
  real connect attempt.

## 0.6.2 (build 9) — 2026-09-30

### Dependencies
- **Kotlin 2.3.21 and kotlinx-coroutines 1.11.0.**
  - **Why not Kotlin 2.4.20:** Dependabot proposed Kotlin 2.4.20 with the coroutines update. The build
    passed, but R8 (the release build's shrinker, bundled with AGP 8.13) can't read Kotlin 2.4's
    metadata; Kotlin 2.4 needs R8 9.1.29, which only comes with AGP 9. Kotlin 2.3.21 is the newest
    release that supports AGP 8.13, and the release build is clean with it.
  - **Dependabot** now skips Kotlin 2.4 until the move to AGP 9.
  - **No known vulnerabilities:** all 130 shipped libraries were re-checked against OSV.

### Security
- **Code scanning alerts #1–#5, second attempt.** 0.6.1's fix was right, but CodeQL couldn't see it:
  the ID check was called through Kotlin's `let`, which CodeQL treats as passing the original text
  straight through. The check is now called directly.

## 0.6.1 (build 8) — 2026-09-29

### Changed
- **Tailscale connects only when it's needed, and turns off again.** In 0.6.0, **Always** connected
  Tailscale every time the app opened, even at home, and nothing turned it off.
  - **The setting** is now a single switch: **Connect when your server can't be reached**. A saved
    "Always" becomes this.
  - **Turning it off:** Tentacle turns Tailscale off when you're done (you close Tentacle, or the music
    stops and the car disconnects), and when you switch the setting off, but only if Tentacle turned it
    on. A Tailscale connection you started yourself is left alone.
  - **Disconnect button:** Settings shows **Disconnect** while a VPN is on.
- **Albums and Artists list every album and artist A–Z** on the phone, loading more as you scroll,
  instead of an A–Z letter picker. The Albums tab opens straight onto the album grid, with **A–Z**,
  **By artist**, **Newest releases** and **Recently added** as buttons along the top. The car keeps the
  letter picker for large libraries, since Android Auto can't load long lists a page at a time.

### Security
- **GitHub code scanning.** CodeQL reported 5 alerts (1 server-side request forgery, 4 path injection),
  all from one input: the item ID in an artwork request from another app. None was exploitable, because
  the ID was already restricted to letters, digits and dashes and only trusted apps can make the request.
  The ID is now accepted only as a Jellyfin GUID and rebuilt from its numeric value, so none of the
  requesting app's text reaches the cache file name or the server URL.

### Fixed
- **Stopping Tailscale mid-attempt.** Stopping a Tailscale attempt while one was under way (for example
  switching the setting off) could have failed a library request that was waiting for it.

## 0.6.0 (build 7) — 2026-09-29

### Added
- **Tailscale support (optional).** For servers you reach through Tailscale away from home.
  - **Settings → Remote access with Tailscale:** choose **Off** (the default), **When the server can't be
    reached** (recommended) or **Always**.
  - **When it connects:** Tentacle asks the Tailscale app to connect when you open Tentacle, when your car
    connects, or when a list or song can't load. Once Tailscale is up, lists reload and the song
    resumes.
  - **Buttons:** **Connect now** and **Open Tailscale**, plus a VPN status line.
  - **Sign-in:** offers **Connect Tailscale and try again** when the server can't be reached.
  - **Scope:** Tentacle only asks Tailscale to connect. It never reads your Tailscale account or traffic,
    and never turns Tailscale off. New permission: `ACCESS_NETWORK_STATE`, to see whether a VPN is up.
  - **Tested** on a Pixel 8a with Android 17 and Tailscale 1.102.4. Tentacle turned Tailscale on, and
    the library loaded through it.

### Fixed
- **Garbled characters in two docs.** The architecture doc's diagrams and a line in `SECURITY.md` had
  garbled characters from a documentation edit. Both are repaired.

## 0.5.1 (build 6) — 2026-09-29

### Fixed
- **"All songs" in Android Auto.** On the car's Home screen, **All songs** was drawn as a large tile with
  its title hidden below the fold. It's now a normal list row.

### Tested
- **Android Auto,** on the Desktop Head Unit:
  - Tentacle is listed, with its icon, and opens without autoplaying.
  - Browsing, album artwork and playback work, and shuffle and repeat toggle.
  - Android Auto passes the access check.
- **In a car:** playback and steering-wheel controls work. Tentacle was missing from the car's app list
  because Android Auto hides apps not installed from Google Play until **Unknown sources** is turned on.
  The user guide's troubleshooting table now explains this.

## Repository (2026-09-29)

- **Published on GitHub,** public since 2026-09-29 and tagged `v0.5.0`. Includes Android CI, Dependabot,
  issue and pull-request templates and a contributing guide.
- **Repository hardening,** applied by `scripts/github-hardening.ps1`:
  - CI actions pinned to commit SHAs,
  - Dependabot alerts and security updates,
  - private vulnerability reporting,
  - secret scanning and push protection,
  - CodeQL code scanning,
  - a ruleset protecting `main` (pull requests plus passing CI).
- **History checked before going public:** the full git history was scanned for secrets and personal
  data before the repository went public.
- **Documentation reorganized.**
  - The security assessment moved to `docs/` and is now organized by topic: threat model, controls,
    findings and open items.
  - The README is a project front page, with a map of all the documents.
  - `docs/README.md` points each kind of reader to the right guide.
  - The credits note that Tentacle was built with Claude Code.

## 0.5.0 (build 5) — 2026-09-28

### Changed
- **New logo.** Tentacle has its own logo. The emblem is the launcher icon (adaptive, round, and themed
  on Android 13+), and the full logo is on the sign-in screen.
- **Green interface.** A green light and dark theme taken from the logo replaces the wallpaper-based
  colours. The system status and navigation bars are now transparent, so the green runs behind them.

### Added
- **Licence.** Apache License 2.0 (`LICENSE`), plus a `NOTICE` file crediting Mark Joseph as the
  original author. Every source file carries a copyright/SPDX header. The Tentacle name and logo are
  reserved (not licensed). The credit also appears in Settings.

### Fixed
- **Crash when leaving the app.** The app crashed every time you left it. The reconnect logic added in
  0.4.0 released the player connection a second time, after Media3 had already released it. Found on
  the phone. Checked by leaving and returning several times without a crash.

## 0.4.0 (build 4) — 2026-09-28

### Added
- **Search** at the top of the Library: songs, artists and albums as you type. A song plays with the rest
  of its album. Android Auto's search uses the same code.

### Security (fourth review)
- **Untrusted apps are refused.** Apps that aren't trusted can no longer connect to the player. Before
  this, any installed app could read the current song and queue and control playback.
- **HTTP(S) only.** The player can only open HTTP(S) streams, not local files or content URIs.
- **Queue requests capped** at 500 items.
- **No failing reports after sign-out.** Playback reports are no longer sent once you've signed out.

### Fixed
- **Songs tab crash.** Opening the Songs tab crashed the app, because a page returned more items than
  requested.
- **Page overflow.** A huge page number could overflow into a negative server index.
- **Reconnecting.** The phone app now reconnects if the system stops the playback service.

## 0.3.0 (build 3) — 2026-09-28

### Changed
- **Renamed to Tentacle.** The app ID is now `app.tentacle.music`, and the app has a new icon.
- **Standalone player.** Tentacle now streams and plays music itself (Media3/ExoPlayer) instead of
  remote-controlling the official Jellyfin app. It works on the phone and natively in Android Auto, with
  lock-screen, notification, Bluetooth and steering-wheel controls.

### Added
- **Songs tab:** every song A–Z, loaded as you scroll. In the car, it's under Home → All songs with an
  A–Z picker.
- **Streaming quality setting:** Original, 320, 192 or 128 kbps.
- **Automatic MP3 fallback** for files the phone can't decode.
- **Playback reporting** to Jellyfin: Recently played, play counts, the dashboard.
- **Resume where you left off** after a restart.
- **Mini player** while browsing.

### Removed
- Remote control of the official Jellyfin app. The last version with it (0.2.0) is backed up locally in
  `backups/`.

## 0.2.0 (build 2) — 2026-09-28

### Added
- **Full phone app** (Jetpack Compose): Now playing, Library and Settings, mirroring the car.
- **Shuffle and repeat, Up next,** and four library tabs with sorting, grids and section headers.
- **Android Auto connection log** in Settings.
- **Version number** in the app.

### Security (second and third reviews)
- **Play and Android Auto requirements:** targets Android 16 (API 36), with edge-to-edge insets and
  icons for every item.
- **Stricter caller checks** (UAMP rules), plus decompression-bomb protection for artwork.
- **Hardened release build:** R8, not debuggable, no diagnostic logging, and a Gradle wrapper pinned by
  checksum.

## 0.1.0 (build 1) — 2026-09-27

- **First version, "Jellyfin Auto Companion":** an Android Auto companion that mirrored and controlled
  the Jellyfin app's playback through the Jellyfin Sessions API.
- **First security review:** 11 security findings and 2 bugs fixed.
