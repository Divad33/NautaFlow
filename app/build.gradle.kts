plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseSigningRequested = gradle.startParameter.taskNames.any {
    it.contains("release", ignoreCase = true)
}
val signingStorePath = providers.environmentVariable("NAUTAFLOW_KEYSTORE_PATH").orNull
val signingStorePassword = providers.environmentVariable("NAUTAFLOW_KEYSTORE_PASSWORD").orNull
val signingKeyAlias = providers.environmentVariable("NAUTAFLOW_KEY_ALIAS").orNull
val signingKeyPassword = providers.environmentVariable("NAUTAFLOW_KEY_PASSWORD").orNull

if (releaseSigningRequested) {
    val missing = buildList {
        if (signingStorePath.isNullOrBlank()) add("NAUTAFLOW_KEYSTORE_PATH")
        if (signingStorePassword.isNullOrBlank()) add("NAUTAFLOW_KEYSTORE_PASSWORD")
        if (signingKeyAlias.isNullOrBlank()) add("NAUTAFLOW_KEY_ALIAS")
        if (signingKeyPassword.isNullOrBlank()) add("NAUTAFLOW_KEY_PASSWORD")
    }
    if (missing.isNotEmpty()) {
        throw GradleException("Release signing configuration is incomplete. Required environment variables are missing: ${missing.joinToString()}.")
    }
    if (!java.io.File(signingStorePath!!).isFile) {
        throw GradleException("Release signing keystore file is missing or unavailable.")
    }
}

android {
    namespace = "com.nautaflow.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nautaflow.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    signingConfigs {
        if (releaseSigningRequested) {
            create("permanentRelease") {
                storeFile = java.io.File(signingStorePath!!)
                storePassword = signingStorePassword!!
                keyAlias = signingKeyAlias!!
                keyPassword = signingKeyPassword!!
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (releaseSigningRequested) {
                signingConfig = signingConfigs.getByName("permanentRelease")
            }
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.03.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.9")
    implementation("androidx.datastore:datastore-preferences:1.1.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
