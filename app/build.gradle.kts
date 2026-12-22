import groovy.json.JsonSlurper

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

val appPackageName = "com.bgaudio.recorder"
val googleServicesFile = file("google-services.json")
val firebaseClient = if (googleServicesFile.isFile) {
    val config = JsonSlurper().parse(googleServicesFile) as? Map<*, *>
    val clients = config?.get("client") as? List<*>
    clients
        ?.mapNotNull { it as? Map<*, *> }
        ?.firstOrNull { client ->
            val clientInfo = client["client_info"] as? Map<*, *>
            val androidInfo = clientInfo?.get("android_client_info") as? Map<*, *>
            androidInfo?.get("package_name") == appPackageName
        }
} else {
    null
}
val googleWebClientId = (firebaseClient?.get("oauth_client") as? List<*>)
    ?.mapNotNull { it as? Map<*, *> }
    ?.firstOrNull { it["client_type"].toString() == "3" }
    ?.get("client_id") as? String
    ?: ""

android {
    namespace = "com.bgaudio.recorder"
    compileSdk = 35

    defaultConfig {
        applicationId = appPackageName
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        buildConfigField(
            "boolean",
            "FIREBASE_CONFIGURED",
            googleWebClientId.isNotBlank().toString()
        )
    }

    buildTypes {
        release {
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
        viewBinding = true
        buildConfig = true
    }

    androidResources {
        noCompress += listOf("gz", "db")
    }
}

tasks.configureEach {
    if (name.endsWith("GoogleServices")) {
        onlyIf { googleServicesFile.isFile }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-ui:1.8.0")
    implementation("androidx.media3:media3-session:1.8.0")
    implementation("androidx.browser:browser:1.8.0")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
}
