# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# 保留行号信息，便于调试
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ========== Kotlin ==========
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

# ========== Moshi ==========
# Keep Moshi generated adapters
-keep class **JsonAdapter { *; }
-keep class **JsonAdapter$* { *; }
-keepclassmembers class ** {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.Json <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**

# ========== Retrofit ==========
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# ========== OkHttp ==========
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# ========== Room ==========
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# ========== Hilt ==========
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# ========== SQLCipher ==========
-keep class net.sqlcipher.** { *; }
-keep class net.sqlcipher.database.* { *; }

# ========== DataStore ==========
-keep class androidx.datastore.** { *; }

# ========== Navigation ==========
-keepnames class androidx.navigation.fragment.NavHostFragment

# ========== 保留应用数据模型 ==========
-keep class com.morningzeng.ktools.model.** { *; }
-keep class com.morningzeng.ktools.enums.** { *; }

# ========== 保留 Parcelable ==========
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# ========== 保留 Compose ==========
-dontwarn androidx.compose.**

# ========== Google Tink / Crypto ==========
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.api.client.**
-dontwarn org.joda.time.**
-keep class com.google.crypto.tink.** { *; }

# ========== 其他 ==========
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn sun.misc.Unsafe
