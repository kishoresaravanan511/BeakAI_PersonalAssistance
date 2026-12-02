-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keepattributes EnclosingMethod

-keep class com.example.taskschedulerapp.** { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class com.google.ai.client.generativeai.** { *; }

-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.ai.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.slf4j.**
