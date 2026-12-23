import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class CodeQualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jlleitschuh.gradle.ktlint")
        pluginManager.apply("dev.detekt")

        extensions.configure<DetektExtension> {
            // The default reads only src/main and src/test, which would skip commonMain.
            source.setFrom("src")
            buildUponDefaultConfig.set(true)
        }

        dependencies {
            "detektPlugins"(libs.findLibrary("compose-rules-detekt").get())
        }
    }
}
