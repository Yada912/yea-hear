plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.yada912.yeahear.engine"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core"))
    implementation(libs.coroutines.android)
    api(libs.media3.exoplayer)
    api(libs.media3.session)
    api(libs.media3.common)
}
