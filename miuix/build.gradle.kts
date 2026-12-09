// 小米风格 UI 组件库 —— 源码照搬自 Nexio 课程表内置的 miuix fork
// （fork 自 miuix-ui 0.9.3，含 CollapsibleTopAppBar / softglass 连续圆角 / 渐进模糊顶栏）。
// 仅 Android target；skikoMain（JVM/iOS）不参与编译。
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "com.haooz.chedule.miuix"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.material3)
            // 连续圆角形状（Nexio 把圆角统一到 softglass，不用 miuix-squircle）
            api(project(":softglass"))
            // Monet 取色
            api("com.materialkolor:material-color-utilities:4.1.1")
            // AGSL/SkSL 运行时的编译期注解
            api("org.jetbrains:annotations:26.1.0")
            // 图标子库用官方 artifact（fork 源码不包含图标定义）
            implementation("top.yukonga.miuix.kmp:miuix-icons:0.9.4") {
                exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui")
            }
        }
        androidMain.dependencies {
            // SearchBar / BottomSheet 的返回键处理
            implementation("androidx.navigationevent:navigationevent-compose:1.1.2")
        }
    }
}
