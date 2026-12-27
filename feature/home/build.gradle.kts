plugins {
    alias(libs.plugins.tether.android.feature)
}

android {
    namespace = "com.arprojects.tether.feature.home"
}

dependencies {
    implementation(projects.core.adb)
    implementation(projects.core.connection)
    implementation(projects.core.data)
    implementation(libs.androidx.activity.compose)
}
