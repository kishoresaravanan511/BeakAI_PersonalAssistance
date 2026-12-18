# ════════════════════════════════════════════════════════════════════════════
#  BeakAI — ProGuard / R8 keep rules
# ════════════════════════════════════════════════════════════════════════════

# ── Kotlin metadata ──────────────────────────────────────────────────────────
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations

# All app classes (safe catch-all; keep everything in our package)
-keep class com.beakai.app.** { *; }

# ============================================================================
#  Firebase
# ============================================================================
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Firebase RTDB deserialises via reflection into these data classes.
# Without this, R8 renames/removes fields and all data loads return nulls.
-keepclassmembers class com.beakai.app.data.Task       { *; }
-keepclassmembers class com.beakai.app.data.Question   { *; }

# Keep Firebase @PropertyName / @IgnoreExtraProperties at runtime
-keepclassmembers class * {
    @com.google.firebase.database.PropertyName <fields>;
    @com.google.firebase.database.PropertyName <methods>;
}
-keep @com.google.firebase.database.IgnoreExtraProperties class * { *; }

# ════════════════════════════════════════════════════════════════════════════
#  Biometric / Fingerprint
#  R8 can strip the internal executor and callback classes if they are only
#  referenced via the BiometricPrompt API surface.
# ════════════════════════════════════════════════════════════════════════════
-keep class androidx.biometric.** { *; }
-keep class androidx.biometric.BiometricPrompt { *; }
-keep class androidx.biometric.BiometricPrompt$* { *; }
-keep class androidx.biometric.BiometricManager { *; }
-keep class androidx.biometric.BiometricManager$* { *; }
-keepclassmembers class * extends androidx.biometric.BiometricPrompt$AuthenticationCallback { *; }

# ════════════════════════════════════════════════════════════════════════════
#  Notifications / Foreground service
# ════════════════════════════════════════════════════════════════════════════
-keep class androidx.core.app.NotificationCompat { *; }
-keep class androidx.core.app.NotificationCompat$* { *; }
-keep class androidx.core.app.NotificationManagerCompat { *; }

# Keep BroadcastReceiver and Service subclasses (AlarmReceiver, BootReceiver …)
-keep public class * extends android.content.BroadcastReceiver { *; }
-keep public class * extends android.app.Service { *; }

# ════════════════════════════════════════════════════════════════════════════
#  Room
# ════════════════════════════════════════════════════════════════════════════
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    abstract ** taskDao();
}

# ════════════════════════════════════════════════════════════════════════════
#  OkHttp / Okio (used by Firebase)
# ════════════════════════════════════════════════════════════════════════════
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# ════════════════════════════════════════════════════════════════════════════
#  Kotlin coroutines
# ════════════════════════════════════════════════════════════════════════════
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# ════════════════════════════════════════════════════════════════════════════
#  Suppress benign warnings
# ════════════════════════════════════════════════════════════════════════════
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.serialization.**
-dontnote kotlinx.serialization.**
