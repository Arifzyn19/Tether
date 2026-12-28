import java.util.Properties

plugins {
    alias(libs.plugins.tether.android.application)
    alias(libs.plugins.tether.android.compose)
    alias(libs.plugins.tether.hilt)
    alias(libs.plugins.kotlin.serialization)
}

val keystoreProperties = providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties"))
    .asText.orNull
    ?.let { text -> Properties().apply { load(text.reader()) } }

android {
    namespace = "com.arprojects.tether"

    defaultConfig {
        applicationId = "com.arprojects.tether"
        versionCode = 2
        versionName = "1.0.0"
    }

    packaging.resources.excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"

    testOptions.unitTests.isIncludeAndroidResources = true

    // Keystore tidak ikut repo. Tanpa keystore.properties, APK release tidak ditandatangani.
    if (keystoreProperties != null) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.connection)
    implementation(projects.feature.setup)
    implementation(projects.feature.home)
    implementation(projects.feature.settings)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
