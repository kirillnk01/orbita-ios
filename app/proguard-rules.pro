# Kotlinx serialization
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ru.csho.diary.**$$serializer { *; }
-keepclassmembers class ru.csho.diary.** {
    *** Companion;
}
-keepclasseswithmembers class ru.csho.diary.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn kotlinx.serialization.**

# Retrofit / OkHttp
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-keep class androidx.room.RoomDatabaseConstructor
-dontwarn androidx.room.paging.**
-dontwarn androidx.sqlite.**

# WorkManager
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-dontwarn androidx.work.**

# Glance widgets
-keep class androidx.glance.** { *; }
-keep class ru.csho.diary.widget.** { *; }

# Kotlin coroutines / Compose
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# В release не тащим отладочные логи в APK.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
