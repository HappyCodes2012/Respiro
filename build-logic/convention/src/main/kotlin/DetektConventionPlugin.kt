import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

/**
 * Static analysis for every module: one shared config (config/detekt/detekt.yml) on top of
 * detekt's defaults, and a per-module baseline so only new findings fail the build.
 */
class DetektConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("dev.detekt")
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            baseline.set(file("detekt-baseline.xml"))
            parallel.set(true)
            source.setFrom("src/main/kotlin", "src/main/java", "src/test/kotlin", "src/test/java", "src/androidTest/kotlin", "src/testFixtures/kotlin")
        }
        tasks.withType<Detekt>().configureEach {
            jvmTarget.set("11")
            reports {
                html.required.set(true)
                checkstyle.required.set(false)
                sarif.required.set(false)
                markdown.required.set(false)
            }
        }
    }
}
