import com.happy.codes.respiro.buildlogic.lib
import com.happy.codes.respiro.buildlogic.libs
import com.happy.codes.respiro.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Hilt for Android modules; plain JVM modules get only the Dagger/Hilt annotations. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))
        dependencies { add("ksp", libs.lib("hilt-compiler")) }
        pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
            dependencies { add("implementation", libs.lib("hilt-core")) }
        }
        pluginManager.withPlugin("com.android.base") {
            pluginManager.apply(libs.pluginId("hilt"))
            dependencies { add("implementation", libs.lib("hilt-android")) }
        }
    }
}
