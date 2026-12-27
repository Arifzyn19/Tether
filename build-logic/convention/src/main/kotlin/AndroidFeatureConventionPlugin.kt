import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("tether.android.library")
        pluginManager.apply("tether.android.compose")
        dependencies {
            "implementation"(project(":core:model"))
            "implementation"(project(":core:designsystem"))
        }
    }
}
