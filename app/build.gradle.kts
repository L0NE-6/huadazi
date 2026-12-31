plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "dev.echoreply.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.echoreply.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "1.6.0"
        // UI 变体：clean = 简洁版（v4，白卡 + 毛玻璃导航）；ds = 设计系统版（v5）
        val uiVariant = (project.findProperty("uiVariant") as String?) ?: "clean"
        buildConfigField("String", "UI_VARIANT", "\"$uiVariant\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}


dependencies {
    implementation(project(":core:config"))
    implementation(project(":core:prompt"))
    implementation(project(":core:llm"))
    implementation(project(":core:engine"))
    implementation(project(":core:data"))
    implementation(project(":hook:api"))
    implementation(project(":hook:common"))
    implementation(project(":hook:wechat"))
    implementation(project(":hook:hosts"))
    implementation(project(":hook:extras"))
    compileOnly(project(":stubs:xposed"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.compose.ui.tooling)
}
