import com.happy.codes.respiro.buildlogic.lib
import com.happy.codes.respiro.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature sees the domain and shared UI only: never storage, billing, ads or another feature.
 * The dependency rule is enforced by the `checkModuleGraph` task in the root build.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("respiro.android.library.compose")
        pluginManager.apply("respiro.hilt")
        dependencies {
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:ui"))
            // Qualifiers and Activity-bound contracts (purchase, ad consent); no data implementations.
            add("implementation", project(":core:common"))
            add("implementation", libs.lib("androidx-activity-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-hilt-lifecycle-viewmodel-compose"))
            add("testImplementation", project(":core:testing"))
        }
    }
}
