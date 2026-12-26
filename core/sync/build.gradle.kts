plugins {
    alias(libs.plugins.questline.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:logging"))
            api(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
