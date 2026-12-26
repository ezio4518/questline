import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
    alias(libs.plugins.questline.android.application)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
}

// The file is not in the repository. Without it, both plugins would stop the build.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.get().pluginId)

    // Firebase needs the mapping to read a crash of the release app. Only a build for a phone
    // sends it: ./gradlew assembleRelease -PsendMapping
    android.buildTypes.named("release") {
        configure<CrashlyticsExtension> {
            mappingFileUploadEnabled = providers.gradleProperty("sendMapping").isPresent
        }
    }
}

android {
    namespace = "io.github.ezio4518.questline"

    defaultConfig {
        applicationId = "io.github.ezio4518.questline"
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }
}

androidComponents {
    finalizeDsl { android ->
        // The baseline profile needs the real names of the classes. Its plugin knows only the older
        // switch for this.
        android.buildTypes.getByName("nonMinifiedRelease").optimization.enable = false
    }
}

dependencies {
    implementation(project(":androidPanel"))
    implementation(project(":androidSystem"))
    implementation(project(":feature:components"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:prompts"))
    implementation(project(":feature:rituals"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:shell"))
    implementation(project(":feature:details"))
    implementation(project(":feature:today"))
    implementation(project(":feature:upcoming"))
    implementation(project(":feature:vault"))
    implementation(project(":core:model"))
    implementation(project(":core:rules"))
    implementation(project(":core:words"))
    implementation(project(":core:analytics"))
    implementation(project(":core:data"))
    implementation(project(":core:logging"))
    implementation(project(":core:notices"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.credentials)
    // Android 13 and older have no sign-in of their own.
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.koin.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    // Puts the baseline profile in place on phones that don't get it from Google Play.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":benchmark"))
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.accessibility)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
