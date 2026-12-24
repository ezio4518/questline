import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

private const val BASE_NAMESPACE = "io.github.ezio4518.questline"

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")
        // Without it, `lint` checks only the tests of a shared module and skips androidMain. It never
        // reads commonMain, where the iOS targets below already keep Android and Java APIs out.
        pluginManager.apply("com.android.lint")
        pluginManager.apply("questline.code.quality")

        // This can only be set where withHostTest is called, so not in KmpFeatureConventionPlugin.
        val hasScreens = path.startsWith(":feature:")

        extensions.configure<KotlinMultiplatformExtension> {
            iosArm64()
            iosSimulatorArm64()

            targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
                // ":core:model" becomes "io.github.ezio4518.questline.core.model"
                namespace = BASE_NAMESPACE + path.replace(':', '.')
                compileSdk = libs.intVersion("compileSdk")
                minSdk = libs.intVersion("minSdk")
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_11)
                }
                withHostTest {
                    // Paparazzi looks up the font and the other resources through the R classes.
                    isIncludeAndroidResources = hasScreens
                }
            }

            sourceSets.commonTest.dependencies {
                implementation(kotlin("test"))
            }
            sourceSets.matching { it.name == "androidHostTest" }.configureEach {
                dependencies {
                    implementation(kotlin("test-junit"))
                }
            }
        }
    }
}
