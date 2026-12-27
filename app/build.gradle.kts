plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    // id("com.google.gms.google-services") // off until google-services.json is ready
}

android {
    namespace = "com.waterrush.gamev1"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.waterrush.gamev1"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("boolean", "TEST_ADS", "true")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            buildConfigField("boolean", "TEST_ADS", "false")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        // Optimised like a release, signed with the debug key so it installs directly.
        create("fast") {
            initWith(getByName("release"))
            buildConfigField("boolean", "TEST_ADS", "true")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // The pages in /legal are also bundled, so they can be read offline.
    sourceSets { getByName("main") { assets.srcDir("../legal") } }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("com.startapp:inapp-sdk:5.4.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    testImplementation("junit:junit:4.13.2")
}
