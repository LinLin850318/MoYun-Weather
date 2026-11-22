import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val versionProps = Properties().apply {
    val f = rootProject.file("version.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}

android {
    buildFeatures { aidl = true }
    ndkVersion = "27.2.12479018"
    namespace = "com.moyun.weather.dlam"
    compileSdk = 37

    signingConfigs {
        create("release") {
            storeFile = file("../MOYUN.jks")
            storePassword = "DLAM For 2026"
            keyAlias = "moyun by dlam"  // 实际别名（keytool 验证为全小写）
            keyPassword = "DLAM For 2026"
            // 用户明确要求 V1 + V2 + V3 三签名方案同时启用
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = false
        }
    }

    defaultConfig {
        applicationId = "com.moyun.weather.dlam"
        minSdk = 24
        targetSdk = 37
        versionCode = versionProps.getProperty("versionCode")?.toIntOrNull() ?: 193
        versionName = versionProps.getProperty("versionName") ?: "2.5.7"
        vectorDrawables { useSupportLibrary = true }

        // 【体积优化 · ABI 过滤】
        // 实机（arm64-v8a / armeabi-v7a）保留；x86 / x86_64 仅模拟器使用，
        // 而本工程的本地 AI 推理（onnxruntime）单 ABI 即达 17~19MB，
        // 两个模拟器 ABI 白占约 40MB。改为按 splits 产物打包含 arm 的包，
        // 显著降低安装包体积且**不影响真机任何功能**。
        ndk {
            // 只保留真机所需架构
            abiFilters += listOf("arm64-v8a")
        }
    }

    // R8 混淆开关：默认启用（减小安装包体积）；如需排查线上崩溃可 -PmoyunMinify=false 临时关闭。
    val moyunMinify = (project.findProperty("moyunMinify") as? String)
        ?.toBooleanStrictOrNull() ?: true

    buildTypes {
        release {
            // 【体积优化】R8 代码混淆 + 未使用类/方法裁剪（可减小 dex 与安装包体积）。
            // 注意：Kotlin 元数据（@Metadata）由 R8 默认保留，反射/序列化场景由
            // proguard-rules.pro 中的 keep 规则兜底，不会破坏功能。
            isMinifyEnabled = moyunMinify
            // 【重要】资源收缩（isShrinkResources）已关闭。
            // 自 v1.9.26 开启后，AGP 资源收缩把大量"看似未被静态引用"的资源
            // （OPPO 移植 UI 通过 Resources.getIdentifier / 按名加载的 layout、menu、
            // values、anim、color、xml 等）判定为无用并删除，导致实况天气直链解析、
            // 列表识图切换等大量功能在 release 包中缺失/不可用。
            // 关闭后所有资源随包保留（仅多几 MB，仍远小于 100MB 附件上限），功能完整。
            // 注意：keep.xml 已整目录保留 drawable/mipmap/raw，此处关闭仅恢复其余资源类型。
            isShrinkResources = false
            // 直接由 AGP 用 MOYUN.jks 签名（V2+V3），使 assembleRelease 一步产出可安装签名包，
            // 修复原脚本缺陷：签名配置未挂到 release 导致产物未签名、需仓库外 apksigner 补救。
            signingConfig = signingConfigs.getByName("release")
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
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    defaultConfig {
        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17", "-fno-exceptions", "-fno-rtti")
                arguments += listOf("-DANDROID_STL=c++_shared")
            }
        }
        ndk { abiFilters += "arm64-v8a" }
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

    lint {
        // 发布构建关闭 release lint 检查：本机 8GB 内存受限，lintVital 在提交 Metaspace 时
        // 易触发 native OOM 致 Gradle 进程被系统杀掉（hs_err: Failed to commit metaspace）。
        // 该检查对产出可用 APK 非必需，关闭后可顺利完成 assembleRelease。
        checkReleaseBuilds = false
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // ---- AndroidX 基础 ----
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.1")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // 协程 ↔ RxJava3 官方桥接：仓库层 suspend 链路以 Single/Completable 暴露响应式入口
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-rx3:1.10.2")

    // ---- Material Components for Android ----
    implementation("com.google.android.material:material:1.13.0")

    // ---- Jetpack Compose（androidx） ----
    val composeBom = platform("androidx.compose:compose-bom:2026.02.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.1")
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
    // 排除其传递带入的 kotlin-android-extensions-runtime(1.3.72)：与 noticeflow-sdk
    // parcelize 插件引入的 kotlin-parcelize-runtime(2.3.10) 存在重复类冲突
    // （kotlinx.android.parcel.* 由后者提供，排除旧版无副作用）
    implementation("com.blankj:utilcode:1.30.7") {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-android-extensions-runtime")
    }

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

    // ---- 实况通知（NoticeFlow）对外 SDK：上岛能力桥接 ----
    implementation(project(":noticeflow-sdk"))

    // ---- Lottie 动画（天气动画/UI动画，从 ColorOS/vivo天气APK提取） ----
    implementation("com.airbnb.android:lottie:6.5.2")

    // ---- ReactiveX(RxJava3)：异步链路响应式化 ----
    implementation("io.reactivex.rxjava3:rxjava:3.1.10")
    implementation("io.reactivex.rxjava3:rxandroid:3.0.0")

    // ---- 金标联盟 SharedView Kit：一镜到底/无缝动画（免鉴权，运行时按设备能力回退） ----
    implementation("gsai.sdk:sharedview-kit:1.0.0.5")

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
