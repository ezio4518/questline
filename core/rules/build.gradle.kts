plugins {
    alias(libs.plugins.questline.kmp.library)
    alias(libs.plugins.kover)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:model"))
        }
    }
}

dependencies {
    // One coverage report for the product logic: this module and the model.
    kover(project(":core:model"))
}
