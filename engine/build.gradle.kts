import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin UCI client. Having no Android imports lets the tests drive a real
// Stockfish built for the build machine.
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
    api(project(":domain"))
    testImplementation(libs.junit)
}

tasks.test {
    // Real-engine tests need these; they are skipped when unset outside CI.
    listOf("STOCKFISH_PATH", "STOCKFISH_NET").forEach { name ->
        inputs.property(name, System.getenv(name).orEmpty())
    }
    testLogging.showStandardStreams = true
}
