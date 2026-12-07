plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// The app talks only to our proxy; the CoinGecko key never ships in the APK.
// Pass the deployed proxy with -PproxyUrl=https://... ; the default is the emulator's view of a proxy on the host.
val proxyUrl: String = (project.findProperty("proxyUrl") as String?) ?: "http://10.0.2.2:8787"
// -PappVersion=1.2.3 from the release workflow; versionCode follows it (1.2.3 -> 10203)
val appVersion: String = (project.findProperty("appVersion") as String?) ?: "0.2.6"
val appVersionCode: Int = appVersion.split(".").map { it.toIntOrNull() ?: 0 }.let { p -> p.getOrElse(0) { 0 } * 10000 + p.getOrElse(1) { 0 } * 100 + p.getOrElse(2) { 0 } }
// dApp Store builds need a dedicated release key (debug-signed APKs are rejected there).
// The release workflow sets these from repository secrets when they exist; otherwise the APK is debug-signed so anyone can install it.
val releaseKeystore: String? = System.getenv("RUGBELL_KEYSTORE")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.rugbell"
    compileSdk = 37

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("RUGBELL_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RUGBELL_KEY_ALIAS")
                keyPassword = System.getenv("RUGBELL_KEY_PASSWORD")
            }
        }
    }

    defaultConfig {
        applicationId = "com.rugbell"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
        buildConfigField("String", "PROXY_URL", "\"$proxyUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // a dedicated release key when the workflow provides one, else the debug key so judges can install the APK
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.multimult)
    implementation(libs.seeker.connect)
    implementation(libs.seeker.connect.compose)
    testImplementation(libs.junit)
    // real org.json for local unit tests (the Android stub only throws there)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
