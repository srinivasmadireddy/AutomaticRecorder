plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.autorecorder.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.autorecorder.app"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    flavorDimensions += "product"
    productFlavors {
        create("screen") {
            dimension = "product"
            buildConfigField("boolean", "VOIP_AUDIO_ONLY", "false")
            buildConfigField("boolean", "IS_HELPER_APP", "false")
            buildConfigField("String", "MAIN_APP_PACKAGE", "\"com.autorecorder.app\"")
            buildConfigField("String", "HELPER_APP_PACKAGE", "\"com.autorecorder.app.audioacr\"")
            buildConfigField("int", "HELPER_MIN_VERSION_CODE", "1")
            resValue("string", "app_name", "Auto Recorder")
        }
        create("audioAcr") {
            dimension = "product"
            applicationIdSuffix = ".audioacr"
            versionNameSuffix = "-audio"
            buildConfigField("boolean", "VOIP_AUDIO_ONLY", "true")
            buildConfigField("boolean", "IS_HELPER_APP", "true")
            buildConfigField("String", "MAIN_APP_PACKAGE", "\"com.autorecorder.app\"")
            buildConfigField("String", "HELPER_APP_PACKAGE", "\"com.autorecorder.app.audioacr\"")
            buildConfigField("int", "HELPER_MIN_VERSION_CODE", "1")
            resValue("string", "app_name", "Auto Recorder · Audio Helper")
        }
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
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.common)

    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.coil.compose)
    implementation(libs.coil.video)
}
