plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val releaseStorePath = providers.gradleProperty("BAND_RELEASE_STORE_FILE").orNull
    ?: providers.environmentVariable("BAND_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.gradleProperty("BAND_RELEASE_STORE_PASSWORD").orNull
    ?: providers.environmentVariable("BAND_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.gradleProperty("BAND_RELEASE_KEY_ALIAS").orNull
    ?: providers.environmentVariable("BAND_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.gradleProperty("BAND_RELEASE_KEY_PASSWORD").orNull
    ?: providers.environmentVariable("BAND_RELEASE_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(releaseStorePath, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
    .all { !it.isNullOrBlank() }

android {
    namespace = "com.redmibandpro.apple"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.redmibandpro.apple"
        minSdk = 29
        targetSdk = 35
        versionCode = 64
        versionName = "0.7.12"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(requireNotNull(releaseStorePath))
                storePassword = requireNotNull(releaseStorePassword)
                keyAlias = requireNotNull(releaseKeyAlias)
                keyPassword = requireNotNull(releaseKeyPassword)
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
        debug { }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":protocol"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.datastore.preferences)
    implementation(libs.core.ktx)
    implementation(libs.bouncycastle)
    implementation(libs.lucide.icons)
    implementation(libs.health.connect)
}


