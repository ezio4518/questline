plugins {
    alias(libs.plugins.questline.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:data"))
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
