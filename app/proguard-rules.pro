# GlassVault R8 / ProGuard optimization rules

# Strip verbose/debug/info logs from release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Keep Room database generated implementation and entities intact
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }

# Keep Jetpack DataStore Preferences classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep Android Autofill Service & Android 14+ Credential Provider entry points
-keep class com.example.autofill.GlassVaultAutofillService { *; }
-keep class com.example.credential.GlassVaultCredentialProviderService { *; }
-keep class androidx.credentials.provider.** { *; }

# Hide original source file names while keeping minimal line info
-renamesourcefileattribute SourceFile
