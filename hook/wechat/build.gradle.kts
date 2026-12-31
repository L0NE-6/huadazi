plugins {
    id("com.android.library")
}

android {
    namespace = "dev.echoreply.hook.wechat"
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
    implementation(project(":hook:common"))
    implementation(project(":core:config"))
    implementation(project(":core:prompt"))
    implementation(project(":core:llm"))
    implementation(project(":core:engine"))
    implementation(project(":core:data"))
    implementation(libs.kotlinx.coroutines.core)
    compileOnly(project(":stubs:xposed"))
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:2.3.21")
    testImplementation("junit:junit:4.13.2")
}
