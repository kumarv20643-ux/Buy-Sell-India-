# BUY SELL INDIA - ProGuard / R8 Keep Rules for Release APK & Play Store AAB

# Preserve line numbers for Play Console crash symbolication
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Coil
-dontwarn coil.**

# Coroutines
-dontwarn kotlinx.coroutines.**

# Google Play Services Location & AdMob
-keep class com.google.android.gms.location.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.**

# App domain models
-keep class com.example.model.** { *; }
