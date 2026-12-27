plugins {
    alias(libs.plugins.tether.android.library)
}

android {
    namespace = "com.arprojects.tether.core.connection"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(projects.core.adb)
    implementation(projects.core.tunnel)
}
