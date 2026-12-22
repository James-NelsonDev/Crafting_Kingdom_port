plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.instinct.craftingkingdom"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.instinct.craftingkingdom"
        minSdk = 26
        targetSdk = 34
        versionCode = 12
        versionName = "0.9.22"
    }

    signingConfigs {
        create("personal") {
            val store = rootProject.file("keys/craftingkingdom.keystore")
            if (!store.exists()) {
                throw GradleException(
                    "Signing keystore missing at ${store.path}. Crafting Kingdom Access must be signed with the committed key in keys/craftingkingdom.keystore; it will not fall back to a machine debug key."
                )
            }
            storeFile = store
            storePassword = "Bejn8LD0DiD95MzKoaKspE99"
            keyAlias = "craftingkingdom"
            keyPassword = "Bejn8LD0DiD95MzKoaKspE99"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("personal")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("personal")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
