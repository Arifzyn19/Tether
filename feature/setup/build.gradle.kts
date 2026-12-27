plugins {
    alias(libs.plugins.tether.android.feature)
}

android {
    namespace = "com.arprojects.tether.feature.setup"
}

dependencies {
    implementation(projects.core.adb)
    implementation(projects.core.connection)
    implementation(projects.core.data)
    implementation(projects.core.tunnel)
    implementation(libs.androidx.activity.compose)
}
