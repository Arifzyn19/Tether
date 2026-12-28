plugins {
    alias(libs.plugins.tether.android.library)
    alias(libs.plugins.tether.hilt)
}

android {
    namespace = "com.arprojects.tether.core.data"
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.bouncycastle.provider)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlinx.coroutines.test)
}
