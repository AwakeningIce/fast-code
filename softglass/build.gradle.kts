// 柔光玻璃渲染引擎 —— 源码照搬自 HaoZai000/softglass（Apache 2.0）。
// 仅 Android target（fastcode 只发安卓）；skikoMain（JVM/iOS）不参与编译。
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "com.haooz.softglass"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.foundation)
            implementation(compose.ui)
        }
    }
}
