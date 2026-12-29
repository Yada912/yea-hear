plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.yada912.yeahear"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.yada912.yeahear"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.5"
    }

    signingConfigs {
        // Public test key so GitHub preview APKs can update each other in place.
        // Do NOT use this key for store/private releases (same pattern as de-cam D21).
        create("preview") {
            storeFile = file("preview.keystore")
            storePassword = "yeahear-preview"
            keyAlias = "preview"
            keyPassword = "yeahear-preview"
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        create("preview") {
            initWith(getByName("release"))
            applicationIdSuffix = ".preview"
            signingConfig = signingConfigs.getByName("preview")
            matchingFallbacks += "release"
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":engine"))
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.coroutines.android)
    implementation(libs.media3.session)
    implementation(libs.media3.common)
}
