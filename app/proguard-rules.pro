# Reglas de ProGuard/R8 específicas del proyecto.
# La configuración que se aplica se controla con proguardFiles en build.gradle.kts.

# Descomenta para conservar números de línea en los stack traces:
#-keepattributes SourceFile,LineNumberTable

# Si usas una biblioteca que se rompe al ofuscar, añade aquí sus reglas -keep.

# libadb-android, conscrypt y sun-security-android: referencias a APIs internas de Android
-dontwarn android.sun.security.**
-dontwarn sun.security.**
-dontwarn org.conscrypt.**
-dontwarn io.github.muntashirakon.**
-dontwarn javax.annotation.**
-keep class io.github.muntashirakon.adb.** { *; }
-keep class org.conscrypt.** { *; }

# BouncyCastle (MIT): referencia clases de JDK que no existen en Android
-dontwarn org.bouncycastle.**
-keep class org.bouncycastle.** { *; }
