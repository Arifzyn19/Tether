plugins {
    alias(libs.plugins.tether.android.library)
}

android {
    namespace = "com.arprojects.tether.core.tunnel"
}

dependencies {
    implementation(projects.core.model)
}
