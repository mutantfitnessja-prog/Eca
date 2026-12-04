plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.hecate.pet"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hecate.pet"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "0.3.0-beta03"
        val pvpBaseUrl = providers.gradleProperty("HECATE_PVP_BASE_URL").orElse("").get()
        buildConfigField("String", "HECATE_PVP_BASE_URL", "\"$pvpBaseUrl\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        // Beta aislada: permite instalarla junto a otra firma/versión de Hécate Pet
        // sin sobrescribir ni borrar los datos de la instalación existente.
        getByName("debug") {
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
        }
        getByName("release") {
            // La firma se incorpora en el entorno de publicación; nunca se guardan claves en Git.
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
