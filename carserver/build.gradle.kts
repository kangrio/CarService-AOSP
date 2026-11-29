import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localProperties = rootProject.extra["LOCAL_PROPERTIES"] as Properties

android {
    namespace = "com.kangrio.carserver"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
//        applicationId = "com.android.car"
        applicationId = "com.kangrio.carserver"
        minSdk = 24
        targetSdk = 36
        versionCode = 8
        versionName = "1.0.8"
    }

    flavorDimensions += "targetSdk"

    productFlavors {
        create("sdk29") {
            isDefault = true
            dimension = "targetSdk"
            minSdk = 29
            versionNameSuffix = "-sdk29"
        }

        create("sdk32") {
            dimension = "targetSdk"
            minSdk = 32
            versionNameSuffix = "-sdk32"
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = localProperties.getProperty("KEYSTORE_PATH") ?: ""
            storeFile = file(keystorePath)
            storePassword = localProperties.getProperty("KEYSTORE_PASSWORD") ?: ""
            keyAlias = localProperties.getProperty("KEY_ALIAS") ?: ""
            keyPassword = localProperties.getProperty("KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("profile") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        aidl = true
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    add("sdk29Implementation", files("libs/android.car.sdk.29.jar"))
    add("sdk32Implementation", files("libs/android.car.sdk.32.jar"))
    compileOnly(files("libs/bydsdk.jar"))
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.1")

    implementation("com.google.protobuf:protobuf-java-util:4.35.0")

    implementation("androidx.work:work-runtime:2.11.2")
    implementation("androidx.datastore:datastore-preferences:1.2.1")

    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    implementation(libs.nanohttpd)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.material)

    implementation(libs.dadb)
}
