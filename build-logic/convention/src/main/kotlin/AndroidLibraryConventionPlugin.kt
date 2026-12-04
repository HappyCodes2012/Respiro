import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.DeviceTestBuilder
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.happy.codes.respiro.buildlogic.configureAndroidCommon
import com.happy.codes.respiro.buildlogic.lib
import com.happy.codes.respiro.buildlogic.libs
import com.happy.codes.respiro.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))
        pluginManager.apply("respiro.detekt")
        extensions.configure<LibraryExtension> {
            configureAndroidCommon()
            defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        // No device tests, no test APK: a bare test app can't host the module's manifest
        // entries (Hilt receivers, the AdMob init provider) and would only crash.
        if (!file("src/androidTest").exists()) {
            extensions.configure<LibraryAndroidComponentsExtension> {
                beforeVariants { variant ->
                    variant.deviceTests[DeviceTestBuilder.ANDROID_TEST_TYPE]?.enable = false
                }
            }
        }
        dependencies {
            add("testImplementation", libs.lib("junit"))
            add("testImplementation", libs.lib("kotlinx-coroutines-test"))
            add("testImplementation", libs.lib("turbine"))
        }
        if (file("src/androidTest").exists()) {
            dependencies {
                add("androidTestImplementation", libs.lib("androidx-test-runner"))
                add("androidTestImplementation", libs.lib("androidx-junit"))
            }
        }
    }
}
