pluginManagement {
    repositories {
        maven { url = uri("https://mirrors.tencent.com/nexus/repository/maven-public/") }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("https://mirrors.tencent.com/nexus/repository/maven-public/") }
        google()
        mavenCentral()
    }
}

rootProject.name = "echoreply"

include(":app")
include(":core:config")
include(":core:prompt")
include(":core:llm")
include(":core:engine")
include(":core:data")
include(":hook:api")
include(":hook:common")
include(":hook:wechat")
include(":hook:hosts")
include(":hook:extras")
include(":stubs:xposed")
