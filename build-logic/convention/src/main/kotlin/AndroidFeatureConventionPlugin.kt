import com.happy.codes.respiro.buildlogic.lib
import com.happy.codes.respiro.buildlogic.libs
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature sees the domain and shared UI only: never storage, billing, ads, the timer service
 * or another feature. The build fails at configuration time if a feature declares one of those.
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
        afterEvaluate { checkDependencyRule() }
    }

    private fun Project.checkDependencyRule() {
        val forbidden = configurations.flatMap { config ->
            config.dependencies.withType(ProjectDependency::class.java).map { it.path }
        }.filter { dep -> dep != path && (dep.startsWith(":feature:") || dep in IMPLEMENTATION_MODULES) }.distinct()
        if (forbidden.isNotEmpty()) {
            throw GradleException(
                "$path may only depend on :core:domain, :core:ui, :core:designsystem and :core:common " +
                    "(plus :core:testing for tests), but declares ${forbidden.joinToString()}. " +
                    "Put the contract in :core:domain (or :core:common for Android-bound ones) and bind it in the core module. See ARCHITECTURE.md.",
            )
        }
    }

    private companion object {
        val IMPLEMENTATION_MODULES = setOf(":core:datastore", ":core:database", ":core:billing", ":core:ads", ":core:timer")
    }
}
