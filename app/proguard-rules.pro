# 墨云天气 R8/ProGuard 规则

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,Deprecated

# ===== 应用自身代码 =====
# 本工程大量使用反射（LitePal 反射建表、@Composable 互操作、系统隐藏 API 反射、
# 自定义 View 的 XML 反射构造），因此保留应用包下全部成员的签名与名称，
# 确保反射路径在任何情况下都能解析成功。
# 体积主要由第三方库贡献（见下方各库规则），此处不因保留应用代码而显著增大体积。
-keep class com.moyun.weather.dlam.** {
    *;
}

# ===== Android 四大组件 =====
-keep class * extends android.app.Application
-keep class * extends android.app.Activity
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.content.ContentProvider
-keep class * extends androidx.fragment.app.Fragment
-keep class * extends androidx.fragment.app.DialogFragment

# ===== Parcelable / Serializable / 枚举 =====
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
}

# ===== JNI / native =====
-keepclasseswithmembernames class * { native <methods>; }

# ===== Compose =====
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ===== Google MLKit / Play Services =====
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.mlkit.**

# ===== BouncyCastle / Conscrypt =====
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
-keep class org.conscrypt.** { *; }
-dontwarn org.conscrypt.**

# ===== OkHttp / OkIO / Retrofit / Kotlinx =====
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn kotlinx.coroutines.**
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# ===== 文档/日志库可选桌面依赖兜底 =====
-dontwarn java.awt.**
-dontwarn javax.**
-dontwarn org.apache.**
-dontwarn org.w3c.dom.**
-dontwarn org.xml.sax.**
-dontwarn org.slf4j.**
-dontwarn org.json.**

# ===== 第三方库 R8 保留（启用 R8 后防止反射型库运行时崩溃）=====
# ACRA 崩溃报告（反射构造 ReportSender / 配置）
-keep class ch.acra.** { *; }
-dontwarn ch.acra.**
# LitePal ORM（反射模型类与字段）
-keep class org.litepal.** { *; }
-dontwarn org.litepal.**
# Gson（序列化）
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
# MMKV
-keep class com.tencent.mmkv.** { *; }
-dontwarn com.tencent.mmkv.**
# ONNX Runtime（native 包装类）
-keep class com.microsoft.onnxruntime.** { *; }
-dontwarn com.microsoft.onnxruntime.**
# AndroidUtilCode（反射）
-keep class com.blankj.utilcode.** { *; }
-dontwarn com.blankj.utilcode.**
# Net 网络框架（包名 com.drake.net）
-keep class com.drake.net.** { *; }
-keep class com.github.liangjingkanji.** { *; }
-dontwarn com.drake.net.**
-dontwarn com.github.liangjingkanji.**
# XXPermissions
-keep class com.hjq.permission.** { *; }
-dontwarn com.hjq.permission.**
# kyant0 shapes / backdrop（液态玻璃）
-keep class io.github.kyant0.** { *; }
-dontwarn io.github.kyant0.**
# MaterialKolor
-keep class com.materialkolor.** { *; }
-dontwarn com.materialkolor.**
# Lottie 动画
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**
# kotlinx 序列化（R8 可能误删序列化器）
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**

# ===== 实况通知外部调用 SDK（R8 保留）=====
# 外部应用通过 Intent action / ContentProvider.call 反射式调用 SDK 组件，
# 组件类名与公开常量是不可变 ABI，必须原样保留，否则 R8 重命名后第三方调用失效。
-keep class com.moyun.weather.dlam.sdk.** { *; }
-keepnames class com.moyun.weather.dlam.sdk.** { *; }
# 保留 SDK 广播 Receiver / Provider 的类名（Manifest 引用，R8 已自动保留，这里双保险）
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
# Android 16 ProgressStyle 反射注入所需
-keepclassmembers class android.app.Notification$ProgressStyle { *; }
-keep class android.app.Notification$ProgressStyle { *; }

# ===== 体积优化补充规则（R8 开启时生效）=====

# LitePal 通过反射读取 @Entity 注解并动态生成建表 SQL，是 R8 裁剪下最易崩溃的点。
# 必须保留实体类名与字段名，否则 R8 重命名后反射找不到字段导致 SQLite 建表失败。
-keep class org.litepal.** { *; }
-keep class com.moyun.weather.dlam.data.db.** { *; }
-keep @interface org.litepal.cascade.** { *; }
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# GSON 序列化按字段名反射，保留字段名避免 JSON 解析失败
-keepclassmembers class com.moyun.weather.dlam.data.model.** {
    <fields>;
    <init>();
}
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# MMKV native 绑定类由 JNI 按类名查找，需保留
-keep class com.tencent.mmkv.** { *; }
-dontwarn com.tencent.mmkv.**

# org.json / android.util.JsonReader 等使用反射的平台类
-dontwarn org.json.**
-dontwarn android.util.JsonReader

# ONNX Runtime / MNN 的 JNI 回调类
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**
-keep class com.taobao.mnn.** { *; }
-dontwarn com.taobao.mnn.**

# 天气/小组件通过反射读取 res 资源名，保留行号便于崩溃定位
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 移除构建期无用的诊断日志（在 release 中去掉 verbose 打印，减小体积）
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
}

# 厂商 COE 引擎（JNI 回调按方法名查找，不能被裁剪）
-keep interface com.oplus.vfxsdk.naive.coe.engine.NativeCallback { *; }
-keep class com.oplus.vfxsdk.** { *; }
-keep interface com.oplus.vfxsdk.** { *; }
-dontwarn com.oplus.vfxsdk.**
