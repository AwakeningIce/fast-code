pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        mavenCentral()
        gradlePluginPortal()
        google()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        mavenCentral()
        google()
    }
}

rootProject.name = "FastDE"
include(":app")
// 旧版 miuix fork 仅供存量页面编译；新增/重构组件严格使用 third_party 上游只读复合构建
include(":miuix")

// 上游组件库只读引用（零改动，见 NEXIOUI_SOFTGLASS_UI_GUIDE.md 红线 1）
includeBuild("third_party/SoftGlass-main") {
    dependencySubstitution {
        substitute(module("com.github.HaoZai000.SoftGlass:softglass")).using(project(":"))
    }
}
includeBuild("third_party/NexioUI-main") {
    dependencySubstitution {
        substitute(module("com.github.HaoZai000.NexioUI:nexioui")).using(project(":nexioui"))
    }
}
