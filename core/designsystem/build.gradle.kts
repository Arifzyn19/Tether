plugins {
    alias(libs.plugins.tether.android.library)
    alias(libs.plugins.tether.android.compose)
}

android {
    namespace = "com.arprojects.tether.core.designsystem"
}

dependencies {
    api(libs.compose.foundation)
    api(libs.compose.material3)
    api(libs.compose.ui)
}
