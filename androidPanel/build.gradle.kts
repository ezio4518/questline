plugins {
    alias(libs.plugins.questline.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.ezio4518.questline.panel"

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:words"))
    implementation(project(":core:data"))
    implementation(project(":core:rules"))
    implementation(project(":core:analytics"))
    implementation(project(":core:notices"))
    implementation(project(":feature:components"))
    implementation(project(":feature:panel"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.work.runtime)
    implementation(libs.koin.android)
    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
