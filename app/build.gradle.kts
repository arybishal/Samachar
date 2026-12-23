import java.util.Properties
import java.security.MessageDigest
import java.net.URL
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
        versionCode = 7
        versionName = "1.6.0"
        // v1.6.0 Nepali voice runtime ships arm64 + armeabi native libs only
        // (no x86/x86_64 emulator libs in the release APK).
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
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
    kotlinOptions { jvmTarget = "17" }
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
    // v1.6.0 local Nepali voice: sherpa-onnx 1.13.8 official AAR (Apache-2.0;
    // last 1.x line — 2.x removed the espeak-ng frontend Piper Nepali needs).
    // Downloaded by the task below with a pinned SHA-256, not committed.
    implementation(files("libs/sherpa-onnx-static-link-onnxruntime-1.13.8.aar"))
    // tar.bz2 extraction of the optional voice pack (Apache-2.0)
    implementation("org.apache.commons:commons-compress:1.27.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // real org.json for JVM unit tests (android.jar stub throws)
}
tasks.withType<JavaCompile>().configureEach { options.isFork = false }

// Downloads the official sherpa-onnx Android AAR once (hash-pinned) so the
// 37 MB binary never lives in git. Skipped when the file is already present
// with the right hash, so offline rebuilds keep working.
val sherpaAar = layout.projectDirectory.file(
    "libs/sherpa-onnx-static-link-onnxruntime-1.13.8.aar").asFile
val sherpaSha256 = "b22c3fc1b6a45666d28892bb2f7694beeb77a8362d7ebd77c1a5431ec9435471"
fun sha256Of(f: java.io.File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    f.inputStream().use { input ->
        val buf = ByteArray(64 * 1024)
        while (true) { val n = input.read(buf); if (n < 0) break; digest.update(buf, 0, n) }
    }
    return digest.digest().joinToString("") { b -> "%02x".format(b) }
}
val downloadSherpaAar by tasks.registering {
    outputs.file(sherpaAar)
    onlyIf { !sherpaAar.exists() || sha256Of(sherpaAar) != sherpaSha256 }
    doLast {
        sherpaAar.parentFile.mkdirs()
        val url = URL(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/" +
                "v1.13.8/sherpa-onnx-static-link-onnxruntime-1.13.8.aar")
        url.openStream().use { input ->
            sherpaAar.outputStream().use { input.copyTo(it) }
        }
        check(sha256Of(sherpaAar) == sherpaSha256) { "sherpa-onnx AAR hash mismatch" }
    }
}
tasks.named("preBuild") { dependsOn(downloadSherpaAar) }
