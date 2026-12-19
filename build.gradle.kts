plugins {
    id("com.android.application") version "9.5.3" apply false
    // AGP 9 compiles Kotlin itself (built-in Kotlin), so there is no org.jetbrains.kotlin.android plugin.
    // The Compose compiler plugin's version also sets the Kotlin version: Gradle aligns the Kotlin Gradle
    // plugin to it (AGP 9.5 alone would default to Kotlin 2.2.10).
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
