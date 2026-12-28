plugins {
    alias(libs.plugins.tether.android.feature)
}

android {
    namespace = "com.arprojects.tether.feature.settings"
}

dependencies {
    implementation(projects.core.adb)
    implementation(projects.core.connection)
    implementation(projects.core.data)
    implementation(projects.core.tunnel)
}
