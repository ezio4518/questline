plugins {
    alias(libs.plugins.questline.kmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:words"))
            implementation(project(":core:data"))
            implementation(project(":feature:components"))
            api(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.runtime.compose)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.ktor.client.mock)
        }
    }
}
