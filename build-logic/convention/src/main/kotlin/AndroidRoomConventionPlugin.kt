import androidx.room.gradle.RoomExtension
import com.happy.codes.respiro.buildlogic.lib
import com.happy.codes.respiro.buildlogic.libs
import com.happy.codes.respiro.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))
        pluginManager.apply(libs.pluginId("androidx-room"))
        extensions.configure<RoomExtension> {
            // Exported schemas are checked in so every future change gets a migration test.
            schemaDirectory("$projectDir/schemas")
        }
        dependencies {
            add("implementation", libs.lib("androidx-room-runtime"))
            add("implementation", libs.lib("androidx-room-ktx"))
            add("ksp", libs.lib("androidx-room-compiler"))
            add("androidTestImplementation", libs.lib("androidx-room-testing"))
            // Room's MigrationTestHelper needs serialization 1.8+, and test classpaths follow the module's.
            add("implementation", libs.lib("kotlinx-serialization-core"))
        }
    }
}
