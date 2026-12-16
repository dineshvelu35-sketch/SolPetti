# SolPetti ProGuard / R8 rules.
# Most AndroidX libraries (Room, DataStore, WorkManager, Compose) ship their own
# consumer-rules.pro which R8 merges automatically, so this file stays small.

# Keep Room entity/DAO classes and their generated implementations fully intact.
-keep class com.solpetti.app.data.local.db.** { *; }
-keep class com.solpetti.app.data.local.dictionary.** { *; }

# Kotlin serialization (used for backup/export JSON).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclasseswithmembers class **$$serializer {
    *** serializer(...);
}
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class com.solpetti.app.data.backup.** { *; }

# Keep the WorkManager worker classes reachable via reflection.
-keep class com.solpetti.app.notification.** { *; }

# Keep Parcelable / Serializable no-arg constructors used for navigation args.
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
}
