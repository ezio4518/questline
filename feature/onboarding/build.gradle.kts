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
            api(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.viewmodel.savedstate)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.navigationevent.compose)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
