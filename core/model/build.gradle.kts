plugins {
    alias(libs.plugins.questline.kmp.library)
    alias(libs.plugins.kover)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api and not implementation: Task's own fields are LocalDate and LocalTime
            api(libs.kotlinx.datetime)
        }
    }
}
