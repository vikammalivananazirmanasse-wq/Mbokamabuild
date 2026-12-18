# ==============================================================================
# RÈGLES PROGUARD / R8 POUR MBOKAMAX ALPHA (PLAY STORE RELEASE)
# ==============================================================================

# 1. Protection obligatoire des méthodes natives C++ (JNI / llama.cpp)
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.mbokamax.alpha.core.LocalGGUFEngine { *; }

# 2. Protection des composants déclarés dans AndroidManifest.xml
-keep class com.mbokamax.alpha.MainActivity { *; }
-keep class com.mbokamax.alpha.services.** { *; }
-keep class com.mbokamax.alpha.security.BootReceiver { *; }

# 3. Protection des modèles et objets JSON / OkHttp
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# 4. Protection de Google ML Kit (OCR hors-ligne)
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# 5. Suppression des logs de débogage en version finale pour alléger l'application
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
