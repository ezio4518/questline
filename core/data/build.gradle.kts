plugins {
    alias(libs.plugins.questline.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    compilerOptions {
        // Room needs an expect object, and Kotlin still warns about those.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    sourceSets {
        commonMain.dependencies {
            // api and not implementation: the repository speaks in State, Command and Effect
            api(project(":core:model"))
            api(project(":core:rules"))
            api(project(":core:logging"))
            api(project(":core:sync"))
            api(libs.kotlinx.coroutines.core)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.androidx.datastore.preferences.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(project(":core:testing"))
        }
    }
}

dependencies {
    // Room writes the code behind the DAOs once for each target.
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach {
        add(it, libs.androidx.room.compiler)
    }
}

// Android's copy of SQLite runs only on Android. The tests on a computer need the one for computers.
configurations.matching { it.name == "androidHostTestRuntimeClasspath" }.configureEach {
    val forAndroid = libs.androidx.sqlite.bundled.get().module
    val forComputers = libs.androidx.sqlite.jvm.get()
    resolutionStrategy.eachDependency {
        if (requested.module == forAndroid) useTarget(forComputers)
    }
}

ktlint {
    filter {
        // The code that Room writes has its own style.
        exclude { "/build/generated/" in it.file.invariantSeparatorsPath }
    }
}

room3 {
    // Each version of the tables is saved here, so that a migration can be tested against it.
    schemaDirectory("$projectDir/schemas")
}
