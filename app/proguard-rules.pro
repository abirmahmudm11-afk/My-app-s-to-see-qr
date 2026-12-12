-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations

# App data models, Room DB, & API DTOs (Moshi / Kotlin Serialization / Room)
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keepclassmembers class com.example.data.local.** { *; }

# Moshi reflection (KotlinJsonAdapterFactory) & codegen
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Retrofit & OkHttp
-keepattributes Exceptions
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# ML Kit, AdMob, Credentials, Recaptcha, ZXing (consumer rules bundled in AARs)
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.android.recaptcha.**
-dontwarn com.google.zxing.**

# Credential Manager Play Services implementation loaded via reflection
-keepnames class androidx.credentials.playservices.CredentialProviderPlayServicesImpl
-keepclassmembers class androidx.credentials.playservices.CredentialProviderPlayServicesImpl {
    public <init>(...);
}
-keep class * implements androidx.credentials.CredentialProvider {
    public <init>(...);
}

# WorkManager Workers
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

