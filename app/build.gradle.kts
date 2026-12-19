import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // Kotlin is compiled by AGP itself (built-in Kotlin, AGP 9+); only the Compose compiler is a separate plugin.
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.tentacle.music"
    // Current AndroidX releases need compileSdk 37 (core 1.20, lifecycle 2.11), and Compose 1.13
    // (BOM 2026.12) needs the 37.1+ minor SDK. Compiling against it doesn't change runtime behaviour;
    // targetSdk does. Google Play requires new apps and updates to target API 36 (Android 16) from 2026-08-31.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        // Permanent once published on Google Play.
        applicationId = "app.tentacle.music"
        minSdk = 26
        targetSdk = 36
        versionCode = 15
        versionName = "0.8.0"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    buildTypes {
        release {
            // Shrinks and obfuscates code, and strips unused resources. Release builds are never debuggable.
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        // Fail the build on any lint error, including security checks.
        abortOnError = true
        checkReleaseBuilds = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.11.0")

    // Playback: ExoPlayer streaming through our OkHttp client, and a MediaLibraryService for
    // Android Auto, Bluetooth, the lock screen and the notification.
    val media3 = "1.11.1"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-datasource-okhttp:$media3")
    implementation("androidx.media3:media3-session:$media3")

    // Phone UI
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    constraints {
        // Guava comes in through Media3 and kotlinx-coroutines-guava (Media3 1.11.1 still asks for 33.3.1).
        implementation("com.google.guava:guava:33.8.0-android") {
            because("GHSA-xxph-c9ww-hj94 / CVE-2026-102554: deserialization DoS, fixed in 33.7.2-android")
        }
    }

    testImplementation("junit:junit:4.13.2")
}
