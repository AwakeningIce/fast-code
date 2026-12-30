import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

// ── 正式签名 ────────────────────────────────────────────────────────────
// keystore 与密码文件都在 signing/ 下，已被 .gitignore 排除，不会进仓库。
// 换机器构建时，把 signing/fastcode-release.jks 与 signing/signing.properties
// 拷到同样位置即可（密码见 D:/fcwork/fastcode-signing-credentials.txt）。
val signingProperties = Properties()
rootProject.file("signing/signing.properties").inputStream().use { stream -> signingProperties.load(stream) }

// ── 版本号规则（单一来源）────────────────────────────────────────────────
// versionName = "release-<major>.<minor>"，minor 两位起步：release-1.09 / 1.10 / 1.11 …
// versionCode 由 versionName 自动推导，保证单调递增：
//     major * 10000 + minor * 100      → 1.09 = 10900，1.10 = 11000，2.00 = 20000
// 发版只改下面这一行，versionCode 不用再手改（避免两个数字对不上）。
val appVersionName = "release-1.23"
val appVersionCode = appVersionName
    .substringAfter("release-")
    .split(".")
    .let { (it[0].toInt() * 10_000) + (it[1].toInt() * 100) }

android {
    namespace = "com.sunff.fastcode"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("signing/fastcode-release.jks")
            storePassword = signingProperties.getProperty("storePassword")
            keyAlias = signingProperties.getProperty("keyAlias")
            keyPassword = signingProperties.getProperty("keyPassword")
        }
    }

    defaultConfig {
        applicationId = "com.sunff.fastcode"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        resourceConfigurations += listOf("zh", "en")
        // x86_64：模拟器原生执行（否则整包走 ARM 翻译 → 首帧卡顿假 ANR）；真机自动匹配各自 ABI
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/*.version",
                "META-INF/*.kotlin_module",
                "META-INF/**/LICENSE",
                "META-INF/**/LICENSE.txt",
                "META-INF/**/LICENSE.md",
                "META-INF/**/NOTICE",
                "META-INF/**/NOTICE.txt",
                "META-INF/**/DEPENDENCIES",
                "META-INF/**/AL2.0",
                "META-INF/**/LGPL2.1",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation(compose.ui)
    implementation("androidx.activity:activity-compose:1.13.0")
    // 上游组件库（复合构建只读引用）：设置页与全部新组件严格按 NexioUI + SoftGlass 构建
    implementation("com.github.HaoZai000.NexioUI:nexioui")
    implementation("com.github.HaoZai000.SoftGlass:softglass")
    // 存量页面兼容层：miuix fork 源码
    implementation(project(":miuix"))
    // 图标子库用官方 artifact（fork 源码不含图标定义；排除同包的 miuix-ui）
    implementation("top.yukonga.miuix.kmp:miuix-icons:0.9.4") {
        exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui")
    }
}
