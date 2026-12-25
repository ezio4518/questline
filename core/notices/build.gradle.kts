plugins {
    alias(libs.plugins.questline.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:data"))
            implementation(project(":core:analytics"))
            implementation(project(":core:logging"))
            implementation(project(":core:words"))
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
