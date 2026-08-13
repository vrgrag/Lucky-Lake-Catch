-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-dontwarn org.jetbrains.annotations.**

-keep class com.appsflyer.** { *; }
-keep class com.android.installreferrer.** { *; }

-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**

-keep class com.luckylakecatch.lakecatchgame.inlet.pipe.InletPushService { *; }
-keep class com.luckylakecatch.lakecatchgame.inlet.** { *; }
