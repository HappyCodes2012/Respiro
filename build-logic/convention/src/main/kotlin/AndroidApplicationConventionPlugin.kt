import com.android.build.api.dsl.ApplicationExtension
import com.happy.codes.respiro.buildlogic.RespiroSdk
import com.happy.codes.respiro.buildlogic.configureAndroidCommon
import com.happy.codes.respiro.buildlogic.libs
import com.happy.codes.respiro.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-application"))
        pluginManager.apply("respiro.detekt")
        pluginManager.apply(libs.pluginId("kotlin-compose"))
        extensions.configure<ApplicationExtension> {
            configureAndroidCommon()
            defaultConfig.targetSdk = RespiroSdk.TARGET
            buildFeatures.compose = true
            // The app's lint run also checks every module it depends on (merged translations included).
            lint.checkDependencies = true
        }
    }
}
