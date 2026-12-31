plugins {
    id("com.android.library")
}

android {
    namespace = "dev.echoreply.hook.extras"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":hook:api"))
    implementation(project(":core:engine"))
    compileOnly(project(":stubs:xposed"))
}
