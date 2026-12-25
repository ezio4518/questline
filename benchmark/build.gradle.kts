plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.questline.code.quality)
}

android {
    namespace = "io.github.ezio4518.questline.benchmark"
    compileSdk = libs.versions.compileSdk.get().toInt()
    targetProjectPath = ":androidApp"

    defaultConfig {
        // The oldest Android on which a profile can be written without root.
        minSdk = 33
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // An emulator is no phone, so its numbers only show whether a change made things worse.
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }
}

baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.benchmark.macro)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
}
