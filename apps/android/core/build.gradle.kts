// Pure Kotlin: models, the classifier, the rules engine, learned spots and pin logic. No Android, so it is
// unit-tested on the JVM (PLAN §10).
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    // Camera model, feed parser/writer, merge, geometry, CameraIndex, zones, scoring (Blindspot's engine).
    api("dev.nullsect0r:blindspot-engine")
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}
