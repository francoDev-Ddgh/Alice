// AGP 9 compila Kotlin por sí mismo (built-in Kotlin): no se aplica el plugin
// org.jetbrains.kotlin.android. Solo hace falta el plugin del compilador de Compose.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.alice.api"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.alice.api"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            // R8 al máximo: ofuscación + optimizaciones + recorte de recursos.
            // Sin signingConfig el resultado es app-release-unsigned.apk.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Con Kotlin integrado, jvmTarget toma por defecto el valor de compileOptions;
// se fija de forma explícita para que quede claro.
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Cliente ADB con emparejamiento inalámbrico (SPAKE2 + TLS).
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    // Generación del certificado X.509 para el TLS del emparejamiento (licencia MIT).
    implementation("org.bouncycastle:bcpkix-jdk18on:1.78.1")
    // Proveedor TLS 1.3 que usa libadb.
    implementation("org.conscrypt:conscrypt-android:2.5.3")

    debugImplementation(libs.androidx.compose.ui.tooling)
}
