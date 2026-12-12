plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.tecsattv.tradutor"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tecsattv.tradutor"
        minSdk = 23
        targetSdk = 34
        versionCode = 2
        versionName = "1.1.0"
    }

    signingConfigs {
        create("fixa") {
            storeFile = file("tradutor.keystore")
            storePassword = "tradutor123"
            keyAlias = "tradutor"
            keyPassword = "tradutor123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("fixa")
        }
        debug {
            signingConfig = signingConfigs.getByName("fixa")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // tradução (Google ML Kit): baixa cada idioma uma vez (~30 MB) e depois traduz no próprio celular
    implementation("com.google.mlkit:translate:17.0.3")
    // descobrir em qual idioma a frase foi dita (modo automático)
    implementation("com.google.mlkit:language-id:17.0.6")
}
