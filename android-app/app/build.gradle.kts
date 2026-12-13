plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "studio.ai.wrestling_new"
    compileSdk = 35

    defaultConfig {
        applicationId = "studio.ai.wrestling_new"
        minSdk = 26
        targetSdk = 35
        versionCode = 17
        versionName = "1.7.0"

        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"quick-plating-46t0w\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"AIzaSyA3mef9rhbHVgCLkrO1__CF5OM3WNbaPM8\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"1:263511277567:android:c4e15cf868ae888eabb1ca\"")
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", "\"quick-plating-46t0w.firebasestorage.app\"")
        buildConfigField("String", "FIRESTORE_DB_ID", "\"ai-studio-8e02726f-8bcd-44e1-9ab1-3cb39308fe73\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"263511277567-ahi1mb30glrjn2r08h0ktqk5c3vec56e.apps.googleusercontent.com\"")
        buildConfigField("String", "MEDIA_BASE_URL", "\"https://ais-pre-4zhpmoemvoo3pjw5z6ukq4-672458806024.europe-west2.run.app\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")

    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
