plugins {
    alias(libs.plugins.questline.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:data"))
            api(libs.kotlinx.coroutines.test)
        }
    }
}
