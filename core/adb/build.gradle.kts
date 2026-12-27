plugins {
    alias(libs.plugins.tether.android.library)
    alias(libs.plugins.tether.hilt)
}

android {
    namespace = "com.arprojects.tether.core.adb"
    // libadb-android menulis ke android.util.Log.
    testOptions.unitTests.isReturnDefaultValues = true
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.data)
    implementation(libs.bouncycastle.provider)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.libadb.android) {
        // Kelasnya sama persis dengan bcprov-jdk18on yang dipakai sshj.
        exclude(group = "org.bouncycastle")
    }
    // Pairing butuh exportKeyingMaterial, yang di Conscrypt bawaan Android termasuk hidden API.
    implementation(libs.conscrypt.android)
}
