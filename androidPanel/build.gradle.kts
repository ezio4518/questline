plugins {
    alias(libs.plugins.questline.android.library)
}

android {
    namespace = "io.github.ezio4518.questline.panel"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:words"))
    implementation(project(":core:data"))
    implementation(project(":feature:components"))
    implementation(project(":feature:panel"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.koin.android)
    testImplementation(libs.junit)
}
