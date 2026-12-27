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

    packaging.resources.excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"

    testOptions.unitTests.isIncludeAndroidResources = true

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.connection)
    implementation(projects.feature.setup)
    implementation(projects.feature.home)
    implementation(projects.feature.settings)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
