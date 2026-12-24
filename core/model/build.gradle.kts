plugins {
    alias(libs.plugins.questline.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // api and not implementation: Task's own fields are LocalDate and LocalTime
            api(libs.kotlinx.datetime)
        }
    }
}
