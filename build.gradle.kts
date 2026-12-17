// Configuración de nivel superior: aquí solo se declaran los plugins
// comunes a todos los módulos; cada módulo los aplica en su build.gradle.kts.
// AGP 9 incluye el soporte de Kotlin (built-in Kotlin): no hace falta kotlin-android.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
