-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

-dontwarn org.jetbrains.annotations.**

-keep class com.appsflyer.** { *; }
-keep class com.android.installreferrer.** { *; }
-dontwarn com.appsflyer.**

-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

-keep class androidx.security.crypto.** { *; }

# Manifest / FCM / white entry only. Do NOT keep the whole inlet tree —
# R8 must mangle crypt, vault, ask, shell internals.
-keep class com.luckylakecatch.lakecatchgame.inlet.JettyApp
-keep class com.luckylakecatch.lakecatchgame.inlet.pipe.JettyCloudService
-keep class com.luckylakecatch.lakecatchgame.inlet.JettyLaunchActivity
-keep class com.luckylakecatch.lakecatchgame.inlet.JettyBrowseActivity
-keep class com.luckylakecatch.lakecatchgame.inlet.JettyOptInActivity
-keep class com.luckylakecatch.lakecatchgame.inlet.JettyLostActivity
-keep class com.luckylakecatch.lakecatchgame.MainActivity

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
