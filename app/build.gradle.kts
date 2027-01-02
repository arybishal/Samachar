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
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = appId
        minSdk = 26
        targetSdk = 35
        versionCode = 20
        versionName = "2.0.6"
        // v2.0.6: voice/native TTS removed; ABI filter kept for media3
        // (radio) native libs so the APK stays small.
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }
    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file("keystore/${keystoreProps.getProperty("storeFile")}")
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
                // v2.0.4 appfulltest fix: v2+v3 schemes, same key
                // (v3 adds key-rotation support; minSdk 26 installs fine)
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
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
        // media3 (radio) native libs stay compressed in the APK.
        jniLibs { useLegacyPackaging = true }
    }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime:2.7.0")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    // v2.0.6: Nepali voice/TTS removed (user order) — sherpa-onnx +
    // commons jars deleted, no audio-reading feature remains.
    // v2.0.1 EMERGENCY: Kyant backdrop AARs REMOVED (v2.0.0 launch crash suspect);
    // glass is tint+rim only, proven v1.9.1 stack.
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
