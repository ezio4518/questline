plugins {
    alias(libs.plugins.questline.kmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:rules"))
            implementation(project(":core:words"))
            implementation(project(":core:data"))
            implementation(project(":feature:components"))
            implementation(project(":feature:details"))
            implementation(project(":feature:today"))
            implementation(project(":feature:upcoming"))
            implementation(project(":feature:vault"))
            implementation(project(":feature:onboarding"))
            implementation(project(":feature:prompts"))
            implementation(project(":feature:rituals"))
            implementation(project(":feature:settings"))
            api(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.viewmodel.savedstate)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.navigation3.ui)
            implementation(libs.lifecycle.viewmodel.navigation3)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
