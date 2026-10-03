plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.moyun.weather.dlam"
    compileSdk = 36

    signingConfigs {
        create("release") {
            storeFile = file("../MOYUN.jks")
            storePassword = "DLAM For 2026"
            keyAlias = "moyun by dlam"  // 实际别名（keytool 验证为全小写）
            keyPassword = "DLAM For 2026"
            // 用户要求 V1 + V2 + V3 全签名方案（V4 非必需）。
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = false
        }
    }

    defaultConfig {
        applicationId = "com.moyun.weather.dlam"
        minSdk = 26
        targetSdk = 35
        versionCode = 110
        versionName = "1.9.18"
        vectorDrawables { useSupportLibrary = true }
    }

    // R8 混淆开关：-PmoyunMinify=true 启用代码混淆+裁剪；默认关闭（稳定/易调试）。
    // 用法：./gradlew assembleRelease -PmoyunMinify=true
    val moyunMinify = (project.findProperty("moyunMinify") as? String)
        ?.toBooleanStrictOrNull() ?: false

    buildTypes {
        release {
            // R8 代码混淆与裁剪；资源不收缩（应用以 assets 为主，且避免动态引用资源被误删）。
            isMinifyEnabled = moyunMinify
            isShrinkResources = false
            // AGP 产出已对齐的签名包（V2+V3）；用户要求 V1+V2+V3，故 release 包另由外部 apksigner
            // 临时：产出未签名包以便外部 apksigner 统一签名 V1+V2+V3。
            signingConfig = null
            ndk {
                // 仅保留真机架构以压低于 Gitee 100MB 附件上限（v1.9.16 起 ONNX 等 .so 约占 70MB，
                // x86/x86_64 为模拟器架构，真机无需；arm64-v8a 覆盖主流，armeabi-v7a 兼容旧 32 位机）。
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
        compose = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    packaging {
        // 【16KB 页大小支持】Android 15+ 起系统可能以 16KB 页大小运行，
        // 此时 .so 必须按 16KB 对齐，否则加载 native 库会失败（onnxruntime / mmkv 等）。
        // AGP 8.5.1+ 只有在 useLegacyPackaging = false（不压缩、不解压）时才会做 16KB 对齐；
        // 这里显式写死，避免以后有人改回 legacy 打包把 16KB 支持弄丢。
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL20.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // ---- AndroidX 基础 ----
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ---- Material Components for Android ----
    implementation("com.google.android.material:material:1.13.0")

    // ---- Jetpack Compose（androidx） ----
    val composeBom = platform("androidx.compose:compose-bom:2025.12.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ---- ACRA 崩溃报告 ----
    implementation("ch.acra:acra-core:5.13.1")

    // ---- XXPermissions 权限请求框架 ----
    implementation("com.github.getActivity:XXPermissions:28.3")

    // ---- AndroidUtilCode 工具集合 ----
    implementation("com.blankj:utilcode:1.30.7")

    // ---- LitePal 数据库 ORM ----
    implementation("org.litepal.guolindev:core:3.2.3")
    implementation("com.google.code.gson:gson:2.11.0")

    // ---- MMKV 高性能键值存储 ----
    implementation("com.tencent:mmkv:2.4.2")

    // ---- Net 协程网络框架（基于 OkHttp） ----
    implementation("com.github.liangjingkanji:Net:3.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // ---- Kyant0 Shapes 连续曲率形状 ----
    implementation("io.github.kyant0:shapes:1.2.0")

    // ---- Kyant0 AndroidLiquidGlass 液态玻璃 ----
    implementation("io.github.kyant0:backdrop:1.0.6")

    // ---- MaterialKolor 动态 Material 取色 ----
    implementation("com.materialkolor:material-kolor:4.1.1")

    // ---- ONNX Runtime：本地轻量 AI 模型推理（模型运行时从魔搭下载，不打包进APK） ----
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")

    // ---- Lottie 动画（天气动画/UI动画，从 ColorOS/vivo天气APK提取） ----
    implementation("com.airbnb.android:lottie:6.5.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.fragment:fragment-testing:1.8.6")
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    systemProperty("http.proxyHost", "127.0.0.1")
    systemProperty("http.proxyPort", "18080")
    systemProperty("https.proxyHost", "127.0.0.1")
    systemProperty("https.proxyPort", "18080")
}
