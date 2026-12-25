plugins {
    alias(libs.plugins.questline.android.application)
    alias(libs.plugins.baselineprofile)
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
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.koin.android)
    // Puts the baseline profile in place on phones that don't get it from Google Play.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":benchmark"))
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
