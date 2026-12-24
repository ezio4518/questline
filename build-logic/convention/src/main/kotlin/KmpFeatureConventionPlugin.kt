import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** A shared module with Compose screens, and screenshot tests for them. */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("questline.kmp.library")
        // The org.jetbrains.compose plugin isn't needed for Compose code. It copies its own kind of
        // resources, which this app doesn't use and Paparazzi can't handle.
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        pluginManager.apply("app.cash.paparazzi")

        extensions.configure<KotlinMultiplatformExtension> {
            targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
                // Off by default in shared modules. The font needs it.
                androidResources.enable = true
            }
            sourceSets.commonMain.dependencies {
                implementation(libs.findLibrary("compose-runtime").get())
                implementation(libs.findLibrary("compose-foundation").get())
                implementation(libs.findLibrary("compose-ui").get())
                implementation(libs.findLibrary("compose-ui-tooling-preview").get())
                implementation(libs.findLibrary("compose-material3").get())
            }
        }
        dependencies {
            // Draws the previews in Android Studio. Nothing in the code can use it.
            "androidRuntimeClasspath"(libs.findLibrary("compose-ui-tooling").get())
        }
        tasks.withType<Test>().configureEach {
            // Drawing whole screens needs more than Gradle's default of 512 MB.
            maxHeapSize = "2g"
            // The build log is the only place where a failure on GitHub can be read.
            testLogging.exceptionFormat = TestExceptionFormat.FULL
        }
    }
}
