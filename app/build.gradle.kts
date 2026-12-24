plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val personalPayBackendUrl = providers.gradleProperty("PERSONALPAY_BACKEND_URL").orElse("").get()
val releaseStoreFile = providers.environmentVariable("PERSONALPAY_UPLOAD_STORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("PERSONALPAY_UPLOAD_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("PERSONALPAY_UPLOAD_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("PERSONALPAY_UPLOAD_KEY_PASSWORD").orNull
val releaseSigningReady = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { !it.isNullOrBlank() }

android {
    namespace = "com.personalpay"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.personalpay"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "1.0.3"
        buildConfigField("String", "PERSONALPAY_BACKEND_URL", "\"${personalPayBackendUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    signingConfigs {
        create("release") {
            if (releaseSigningReady) {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            if (releaseSigningReady) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("com.google.zxing:core:3.5.3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
