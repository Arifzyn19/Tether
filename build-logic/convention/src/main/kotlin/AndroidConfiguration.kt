import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal const val TARGET_SDK = 37
private const val COMPILE_SDK_MINOR = 2
private const val MIN_SDK = 30

internal val JAVA_VERSION = JavaVersion.VERSION_17

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun CommonExtension.configureAndroid() {
    compileSdk {
        version = release(TARGET_SDK) {
            minorApiLevel = COMPILE_SDK_MINOR
        }
    }
    defaultConfig.minSdk = MIN_SDK
    compileOptions.sourceCompatibility = JAVA_VERSION
    compileOptions.targetCompatibility = JAVA_VERSION
}
