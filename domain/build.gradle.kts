import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin module: no Android imports are possible here, which keeps the
// chess rules and the contracts for engine, history and overlay platform-free.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(libs.coroutines.core)
    testImplementation(libs.junit)
}
