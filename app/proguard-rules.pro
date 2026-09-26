# 墨云天气 R8/ProGuard 规则

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,Deprecated

# ===== 应用自身代码（含反射/实体/JNI回调/Compose互操作），全部保留 =====
-keep class com.moyun.weather.dlam.** { *; }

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
