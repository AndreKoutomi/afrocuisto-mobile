import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val cmsEnvProps = Properties().apply {
    val envFile = rootProject.file("../afrocuisto-admin-cms-main/.env")
    if (envFile.exists()) {
        envFile.inputStream().use { load(it) }
    }
}
val supabaseUrl: String = localProps.getProperty("SUPABASE_URL", "").trim()
    .ifEmpty { System.getenv("SUPABASE_URL")?.trim().orEmpty() }
    .ifEmpty { "https://ewoiqbhqtcdatpzhdaef.supabase.co" }
val supabaseAnonKey: String = localProps.getProperty("SUPABASE_ANON_KEY", "").trim()
    .ifEmpty { System.getenv("SUPABASE_ANON_KEY")?.trim().orEmpty() }
    .ifEmpty { "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImV3b2lxYmhxdGNkYXRwemhkYWVmIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzIyMTc5OTEsImV4cCI6MjA4Nzc5Mzk5MX0.VN3pnUz2pO5nQ4DUZ8_Ml1OAwg_jIUh3mwn-pvrtyh8" }
val googleWebClientId: String = localProps.getProperty("GOOGLE_WEB_CLIENT_ID", "").trim()
    .ifEmpty { cmsEnvProps.getProperty("VITE_GOOGLE_WEB_CLIENT_ID", "").trim() }
    .ifEmpty { System.getenv("GOOGLE_WEB_CLIENT_ID")?.trim().orEmpty() }
    .ifEmpty { "865089881683-20hpl5d7deegd6lq9mfg3issr2a757om.apps.googleusercontent.com" }

val ciVersionCode: Int = project.findProperty("AFROCUISTO_VERSION_CODE")
    ?.toString()?.toIntOrNull() ?: 2
val ciVersionName: String = project.findProperty("AFROCUISTO_VERSION_NAME")
    ?.toString()?.takeIf { it.isNotBlank() } ?: "1.1.0"
val appEnv: String = project.findProperty("AFROCUISTO_APP_ENV")
    ?.toString()?.trim()?.lowercase().orEmpty()
val defaultAppLabel: String = if (appEnv == "beta") "Kokot Beta" else "Kokot"
val defaultOtaChannel: String = if (appEnv == "beta") "beta" else "production"

val firebaseOtaUrl: String = localProps.getProperty("FIREBASE_OTA_URL", "").trim()
    .ifEmpty { cmsEnvProps.getProperty("VITE_FIREBASE_OTA_URL", "").trim() }
    .ifEmpty { System.getenv("FIREBASE_OTA_URL")?.trim().orEmpty() }
    .ifEmpty { "https://afrocuisto-b023d.web.app/ota/$defaultOtaChannel/version.json" }

android {
    namespace = "com.afrocuisto.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.afrocuisto.app"
        if (appEnv == "beta") {
            applicationIdSuffix = ".beta"
        }
        minSdk = 26
        targetSdk = 36
        versionCode = ciVersionCode
        versionName = ciVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["appLabel"] = defaultAppLabel
        buildConfigField("String", "APP_CHANNEL", "\"$defaultOtaChannel\"")
        buildConfigField("String", "FIREBASE_OTA_URL", "\"${firebaseOtaUrl.replace("\"", "\\\"")}\"")
        buildConfigField("String", "SUPABASE_URL", "\"${supabaseUrl.replace("\"", "\\\"")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${supabaseAnonKey.replace("\"", "\\\"")}\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${googleWebClientId.replace("\"", "\\\"")}\"")
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = project.findProperty("AFROCUISTO_RELEASE_STORE_FILE")?.toString()
            if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = project.findProperty("AFROCUISTO_RELEASE_STORE_PASSWORD")?.toString()
                keyAlias = project.findProperty("AFROCUISTO_RELEASE_KEY_ALIAS")?.toString()
                keyPassword = project.findProperty("AFROCUISTO_RELEASE_KEY_PASSWORD")?.toString()
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        debug {
            if (appEnv != "beta") {
                applicationIdSuffix = ".beta"
            }
            manifestPlaceholders["appLabel"] = "Kokot Beta"
            buildConfigField("String", "APP_CHANNEL", "\"beta\"")
            buildConfigField(
                "String",
                "FIREBASE_OTA_URL",
                "\"https://afrocuisto-b023d.web.app/ota/beta/version.json\""
            )
        }
        release {
            val hasReleaseKeystore = !project.findProperty("AFROCUISTO_RELEASE_STORE_FILE")
                ?.toString().isNullOrBlank() &&
                file(project.findProperty("AFROCUISTO_RELEASE_STORE_FILE").toString()).exists()
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        // Phones are all ARM: the emulator does without voice commands and the app stays lighter
        jniLibs {
            // Compressed in the APK, which is downloaded on mobile data
            useLegacyPackaging = true
            excludes += listOf("lib/x86/libvosk.so", "lib/x86_64/libvosk.so", "lib/x86/libjnidispatch.so", "lib/x86_64/libjnidispatch.so")
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Voice commands of the recipe guide, recognised on the phone
    implementation("com.alphacephei:vosk-android:0.3.75")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.okhttp)
    implementation(libs.lottie.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.androidx.browser)
    implementation(libs.android.youtube.player)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
