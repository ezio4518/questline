plugins {
    alias(libs.plugins.questline.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:rules"))
        }
    }
}
