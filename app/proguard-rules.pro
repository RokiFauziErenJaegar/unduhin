# ---- Unduhin ProGuard / R8 rules ----

# youtubedl-android relies on reflection + bundled python; keep it intact.
-keep class com.yausername.** { *; }
-keep class id.langganin.unduhin.domain.model.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# WorkManager (Hilt worker factory)
-keep class * extends androidx.work.ListenableWorker { *; }

# Keep enum names used for platform detection / persistence.
-keepclassmembers enum * { *; }
