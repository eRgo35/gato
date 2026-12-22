plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.c2yz.gato"
    // Compose 1.13 needs the 37.1 or later API surface; the target SDK stays 36.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.c2yz.gato"
        minSdk = 26
        targetSdk = 36
        versionName = "1.3.1"
        versionCode = 6
    }

    // Release signing comes only from these variables (see PLAY.md); without all four the release build is unsigned.
    val keystore = System.getenv("GATO_KEYSTORE")
    val keystorePassword = System.getenv("GATO_KEYSTORE_PASSWORD")
    val keyAlias = System.getenv("GATO_KEY_ALIAS")
    val keyPassword = System.getenv("GATO_KEY_PASSWORD")
    val upload = if (listOf(keystore, keystorePassword, keyAlias, keyPassword).all { !it.isNullOrEmpty() }) {
        signingConfigs.create("upload") {
            storeFile = file(keystore!!)
            storePassword = keystorePassword
            this.keyAlias = keyAlias
            this.keyPassword = keyPassword
        }
    } else null

    buildTypes {
        release {
            signingConfig = upload
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    buildFeatures {
        compose = true
    }

    // Robolectric needs the merged resources for the Compose screenshot tests.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    debugImplementation(libs.compose.ui.test.manifest)
}
