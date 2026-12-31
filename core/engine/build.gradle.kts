plugins {
    id("java-library")
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    api(project(":core:config"))
    api(project(":core:prompt"))
    api(project(":core:llm"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test"))
}
