plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.adritaenterprise.ledger"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.adritaenterprise.ledger"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "FIREBASE_API_KEY", "${'$'}{project.findProperty("firebaseApiKey")?.toString()?.let { "\"$it\"" } ?: "\"\"\"" }")
        buildConfigField("String", "FIREBASE_APP_ID", "${'$'}{project.findProperty("firebaseAppId")?.toString()?.let { "\"$it\"" } ?: "\"\"\"" }")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "${'$'}{project.findProperty("firebaseProjectId")?.toString()?.let { "\"$it\"" } ?: "\"\"\"" }")
    }

    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
