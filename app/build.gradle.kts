import java.util.Properties
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
// Dedicated release signing key, kept OUTSIDE git in <project>/keystore/
// (never in repo/zip/release assets). Same package + same key every release
// => updates install over the old app with no uninstall and no data loss.
val keystorePropsFile = rootProject.file("keystore/keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}
val hasReleaseKeystore = keystorePropsFile.exists() &&
    rootProject.file("keystore/${keystoreProps.getProperty("storeFile", "")}").exists()
val appId = "com.arybishal.samachar"
android {
    namespace = appId
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"
    defaultConfig {
        applicationId = appId
        minSdk = 26
        targetSdk = 35
        versionCode = 14
        versionName = "2.0.0"
        // v1.6.1: sherpa-onnx 1.12.23 native libs (arm64 phones + x86_64
        // emulators), same proven stack as TechKura. The 1.13.8 static-link
        // AAR used in v1.6.0 failed to start the voice on the user's phone.
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }
    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file("keystore/${keystoreProps.getProperty("storeFile")}")
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
        }
    }
    lint { checkReleaseBuilds = false; abortOnError = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // native libs are 16 KB page aligned (verified in the AAR).
        // Legacy packaging keeps them compressed in the APK (~22 MB
        // download instead of ~43 MB stored) and extracts on install.
        jniLibs { useLegacyPackaging = true }
    }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3:1.5.0-alpha26")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime:2.7.0")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    // v1.6.1 local Nepali voice: sherpa-onnx 1.12.23 classes (Apache-2.0)
    // + native libs in jniLibs (arm64-v8a + x86_64, extracted from the
    // official AAR) — identical files to TechKura's working voice.
    implementation(files("libs/sherpa-onnx-1.12.23-classes.jar"))
    // tar.bz2 extraction of the optional voice pack (Apache-2.0).
    // v1.6.2 ROOT-CAUSE FIX: commons-compress needs commons-io +
    // commons-lang3 at RUNTIME; v1.6.0/v1.6.1 dex had compress but zero
    // io/lang3 classes, so BZip2 extraction died with NoClassDefFoundError
    // and the pack never installed. Bundle TechKura's proven trio as
    // byte-identical jars (hashes in README) instead of Maven.
    implementation(files("libs/commons-compress-1.26.2.jar"))
    implementation(files("libs/commons-io-2.16.1.jar"))
    implementation(files("libs/commons-lang3-3.14.0.jar"))
    // Kyant0 AndroidLiquidGlass Backdrop 2.0.2 (Apache-2.0), vendored AARs
    // byte-identical to TechKura's proven-on-device stack (v2.2.x launches
    // on the user's phone): io.github.kyant0:backdrop-android:2.0.2 +
    // shapes-android:1.2.1 from Maven Central.
    implementation(files("libs/backdrop-android-2.0.2.aar"))
    implementation(files("libs/shapes-android-1.2.1.aar"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // real org.json for JVM unit tests (android.jar stub throws)
}
tasks.withType<JavaCompile>().configureEach { options.isFork = false }

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Mirror lacks lifecycle 2.9.4 service artifact (work-runtime chain);
// pin lifecycle to 2.8.7 which the mirror + previous releases prove.
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "androidx.lifecycle") useVersion("2.8.7")
    }
}
