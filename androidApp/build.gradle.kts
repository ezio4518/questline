plugins {
    alias(libs.plugins.questline.android.application)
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

dependencies {
    implementation(project(":androidPanel"))
    implementation(project(":feature:components"))
    implementation(project(":feature:prompts"))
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

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.koin.android)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
