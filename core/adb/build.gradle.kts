plugins {
    alias(libs.plugins.tether.android.library)
}

android {
    namespace = "com.arprojects.tether.core.adb"
}

dependencies {
    implementation(projects.core.model)
}
