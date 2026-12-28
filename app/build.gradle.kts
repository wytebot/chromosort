plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

// google-services.json lives in the project root. The Google Services plugin only
// looks inside app/, so it is copied there on every Gradle run.
val rootGoogleServices = rootProject.file("google-services.json")
if (!rootGoogleServices.isFile) {
    throw GradleException("Missing google-services.json: put it in the project root (${rootProject.projectDir}).")
}
rootGoogleServices.copyTo(file("google-services.json"), overwrite = true)

android {
    namespace = "app.waterrush.gamev1"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.waterrush.gamev1"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("boolean", "TEST_ADS", "true")
    }
    // Release signing comes from the environment, so no key or password is in the repo.
    val keystore = System.getenv("KEYSTORE_FILE")
    if (keystore != null) signingConfigs.create("release") {
        storeFile = file(keystore)
        storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS")
        keyPassword = System.getenv("KEY_PASSWORD")
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            buildConfigField("boolean", "TEST_ADS", "false")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Optimised like a release, signed with the debug key so it installs directly.
        create("fast") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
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
