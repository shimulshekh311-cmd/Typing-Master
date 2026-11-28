# R8 / ProGuard Hardening & Obfuscation Rules

# Aggressive obfuscation & optimization for release APK
-repackageclasses 'o'
-allowaccessmodification
-renamesourcefileattribute SourceFile

# Strip verbose debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Keep Android entry points
-keep public class com.example.MainActivity { *; }

# Keep @Keep & @IgnoreExtraProperties Firestore / serialization models
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
    @com.google.firebase.firestore.PropertyName <fields>;
}

# Keep Room entities & generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep Google Play Services Ads & Credential Manager
-keep class com.google.android.gms.ads.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Kotlin Coroutines & Serialization metadata needed at runtime
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn java.lang.invoke.StringConcatFactory
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
