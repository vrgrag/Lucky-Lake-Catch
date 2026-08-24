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

# Manifest / FCM / white entry only. Do NOT keep the whole oxbow tree —
# R8 must mangle mix, vault, post and shell internals.
-keep class com.luckylakecatch.lakecatchgame.oxbow.OxbowApp
-keep class com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowDropService
-keep class com.luckylakecatch.lakecatchgame.oxbow.OxbowBootActivity
-keep class com.luckylakecatch.lakecatchgame.oxbow.OxbowGlassActivity
-keep class com.luckylakecatch.lakecatchgame.oxbow.OxbowRippleActivity
-keep class com.luckylakecatch.lakecatchgame.oxbow.OxbowShoreActivity
-keep class com.luckylakecatch.lakecatchgame.MainActivity

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
