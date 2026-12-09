plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Reads app/google-services.json (Firebase project nexa-8fbb1). The file is gitignored:
    // download it from the Firebase console and place it in the app/ folder before building.
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.nexa.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "sa.edu.iau.nexa"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation("androidx.navigation:navigation-compose:2.10.2")
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Firebase (versions come from the BoM): Authentication, Cloud Firestore, Cloud Storage
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
}
