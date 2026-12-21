import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---- Versioning -------------------------------------------------------------
// The release workflow passes -PappVersionName=1.2.3 (taken from the git tag v1.2.3).
// versionCode is derived from it, so every tag must be a higher semantic version.
val appVersionName: String = (project.findProperty("appVersionName") as String?) ?: "0.1.0"
val appVersionCode: Int = appVersionName.split("-")[0].split(".").map { it.toIntOrNull() ?: 0 }
    .let { p -> (p.getOrElse(0) { 0 } * 10000) + (p.getOrElse(1) { 0 } * 100) + p.getOrElse(2) { 0 } }
    .coerceAtLeast(1)

// ---- Build-time config --------------------------------------------------------
// Read from a gradle property, then an environment variable (GitHub Actions variables / secrets),
// then local.properties.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun cfg(name: String, default: String = ""): String =
    (project.findProperty(name) as String?)
        ?: System.getenv(name)
        ?: localProps.getProperty(name)
        ?: default
fun quoted(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.pujakarya.tracker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pujakarya.tracker"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("String", "GITHUB_REPO", quoted(cfg("PUJAKARYA_GITHUB_REPO", "anggada-pujakarya/pujakarya")))
        // The Apps Script web app URL (…/exec). Not secret, but kept out of the repo so it's easy to change.
        buildConfigField("String", "DEFAULT_BACKEND_URL", quoted(cfg("PUJAKARYA_BACKEND_URL")))
        // The client portal (GitHub Pages). Set PUJAKARYA_PORTAL_URL when it moves to a custom domain.
        buildConfigField("String", "PORTAL_URL", quoted(cfg("PUJAKARYA_PORTAL_URL").ifBlank { "https://anggada-pujakarya.github.io/pujakarya/" }))
    }

    signingConfigs {
        create("release") {
            val storePath = cfg("PUJAKARYA_KEYSTORE_PATH")
            if (storePath.isNotEmpty()) {
                storeFile = file(storePath)
                storePassword = cfg("PUJAKARYA_KEYSTORE_PASSWORD")
                keyAlias = cfg("PUJAKARYA_KEY_ALIAS")
                keyPassword = cfg("PUJAKARYA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val release = signingConfigs.getByName("release")
            if (release.storeFile != null) signingConfig = release
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // On-device text reading for "Fill from screenshot" (bundled model: free, offline, no Play services needed).
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    // Android's org.json is only a stub in local unit tests; this is the real one.
    testImplementation("org.json:json:20240303")
}
