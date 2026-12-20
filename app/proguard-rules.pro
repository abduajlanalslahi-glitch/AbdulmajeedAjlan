# Abu Dargham Smart Store - ProGuard / R8 Rules
# الحفاظ على نماذج Firestore وكلاسات البيانات من الحذف أثناء التصغير والتشويش

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore data models
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** {
    public <init>(...);
    public <fields>;
    public <methods>;
}

# Firebase / Play Services
-dontwarn com.google.firebase.**
-keepattributes Exceptions

# Remove verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
