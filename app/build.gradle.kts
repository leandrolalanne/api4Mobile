import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Los datos de cada ambiente se leen de archivos locales que no se suben al repo
// (ver los .example). Si faltan, el proyecto compila igual con los servicios simulados.
fun leerPropiedades(nombre: String) = Properties().apply {
    val archivo = rootProject.file(nombre)
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
val propiedadesLocales = leerPropiedades("local.properties")
val firebase = leerPropiedades("firebase.properties")
val firma = leerPropiedades("keystore.properties")

android {
    namespace = "com.example.recordatorios"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.recordatorios"
        minSdk = 26
        targetSdk = 37
        // versionCode sube con cada entrega a los testers; versionName es el que leen ellos
        versionCode = 4
        versionName = "4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Vacía: se usa el servidor simulado que responde dentro de la app
        buildConfigField("String", "API_URL", "\"${propiedadesLocales.getProperty("api.url", "")}\"")
    }

    // La keystore y sus claves no están en el repo. Sin keystore.properties el release sale sin firmar
    signingConfigs {
        create("release") {
            if (!firma.isEmpty) {
                storeFile = file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (!firma.isEmpty) signingConfig = signingConfigs.getByName("release")
            // R8 achica y ofusca el código. Por eso el release se prueba instalado:
            // que debug funcione no garantiza que el release también
            optimization {
                enable = true
            }
        }
    }
    // desarrollo: login y servidor simulados dentro de la app. pruebas: Firebase.
    // Se elige en Build Variants, sin tocar nada a mano antes de compilar
    flavorDimensions += "ambiente"
    productFlavors {
        create("desarrollo") {
            dimension = "ambiente"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("boolean", "USAR_FIREBASE", "false")
            buildConfigField("String", "FIREBASE_API_KEY", "\"\"")
            buildConfigField("String", "FIREBASE_APP_ID", "\"\"")
            buildConfigField("String", "FIREBASE_PROJECT_ID", "\"\"")
        }
        create("pruebas") {
            dimension = "ambiente"
            buildConfigField("boolean", "USAR_FIREBASE", "true")
            buildConfigField("String", "FIREBASE_API_KEY", "\"${firebase.getProperty("apiKey", "")}\"")
            buildConfigField("String", "FIREBASE_APP_ID", "\"${firebase.getProperty("applicationId", "")}\"")
            buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebase.getProperty("projectId", "")}\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Log de Android no existe en los tests locales: devuelve un valor por defecto
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp.logging.interceptor)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}