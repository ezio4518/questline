plugins {
    alias(libs.plugins.questline.android.library)
}

android {
    namespace = "io.github.ezio4518.questline.system"
}

dependencies {
    implementation(project(":core:analytics"))
    implementation(project(":core:model"))
    implementation(project(":core:words"))
    implementation(project(":core:data"))
    implementation(project(":core:rules"))
    implementation(project(":core:notices"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
