plugins {
    alias(libs.plugins.tether.android.library)
    alias(libs.plugins.tether.hilt)
}

android {
    namespace = "com.arprojects.tether.core.tunnel"
    defaultConfig.consumerProguardFiles("consumer-rules.pro")
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.bouncycastle.provider)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.sshj)

    testImplementation(libs.mina.sshd.core)
}
