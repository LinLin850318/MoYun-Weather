pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
        maven("https://maven.aliyun.com/repository/jcenter")
        google()
        mavenCentral()
        maven("https://jitpack.io")
        // 金标联盟 SharedView Kit（一镜到底/无缝动画）公开 Nexus，免鉴权；仅收纳 gsai.sdk 组
        maven {
            url = uri("http://nexus.itgsa.com:5566/repository/sharedViewKit/")
            setAllowInsecureProtocol(true)
            content { includeGroup("gsai.sdk") }
        }
    }
}

rootProject.name = "MoYun Weather"
include(":app")
include(":noticeflow-sdk")
