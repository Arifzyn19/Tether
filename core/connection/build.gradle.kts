plugins {
    alias(libs.plugins.tether.android.library)
    alias(libs.plugins.tether.hilt)
}

android {
    namespace = "com.arprojects.tether.core.connection"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(projects.core.adb)
    implementation(projects.core.tunnel)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlinx.coroutines.test)
}
