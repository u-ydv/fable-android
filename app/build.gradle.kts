plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val tdlibApiId = providers.gradleProperty("tdlibApiId").orElse("0").get()
val tdlibApiHash = providers.gradleProperty("tdlibApiHash").orElse("").get()

android {
    namespace = "com.fable.messenger"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fable.messenger"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("int", "TDLIB_API_ID", tdlibApiId)
        buildConfigField("String", "TDLIB_API_HASH", "\"$tdlibApiHash\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose:compose-bom:2024.12.01")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("net.java.dev.jna:jna:5.17.0@aar")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
