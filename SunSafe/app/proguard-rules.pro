# SunSafe ProGuard Rules
# Applied only to release builds (isMinifyEnabled = true)

# ---- Keep Hilt generated components ----
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }

# ---- Keep Room entities and DAOs ----
-keep class com.sunsafe.app.data.local.entities.** { *; }
-keep class com.sunsafe.app.data.local.dao.** { *; }

# ---- Keep Retrofit API models (GSON needs field names) ----
-keep class com.sunsafe.app.data.remote.models.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# ---- Gson deserialization ----
-keep class com.google.gson.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ---- Retrofit ----
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Exceptions

# ---- OkHttp ----
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# ---- iText PDF ----
-keep class com.itextpdf.** { *; }
-dontwarn com.itextpdf.**

# ---- MPAndroidChart ----
-keep class com.github.mikephil.charting.** { *; }

# ---- Coroutines ----
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# ---- WorkManager ----
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker
-keepclassmembers class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ---- DataStore ----
-keep class androidx.datastore.** { *; }

# ---- Keep domain models (used in serialization) ----
-keep class com.sunsafe.app.domain.model.** { *; }

# ---- Suppress warnings for known safe issues ----
-dontwarn javax.annotation.**
-dontwarn sun.misc.Unsafe
