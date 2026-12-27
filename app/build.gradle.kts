plugins {
    alias(libs.plugins.tether.android.application)
    alias(libs.plugins.tether.android.compose)
    alias(libs.plugins.tether.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.arprojects.tether"

    defaultConfig {
        applicationId = "com.arprojects.tether"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.feature.home)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)
}
