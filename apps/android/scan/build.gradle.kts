plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

// The radios (PLAN §5.1): BLE, Wi-Fi, Wi-Fi Aware (NaN Remote ID), Bluetooth Classic. Each source turns what Android reports into core Adverts;
// the classifying, alerting and scheduling logic lives in core.
android {
    namespace = "dev.nullsect0r.ghostkit.scan"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    api(project(":core"))
    implementation("androidx.core:core-ktx:1.17.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
