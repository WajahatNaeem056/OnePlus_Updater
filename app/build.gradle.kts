plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.protobuf")
    id("com.chaquo.python")
}

android {
    namespace = "com.wajahatnaeem.oneplusupdater"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.wajahatnaeem.oneplusupdater"
        minSdk = 33
        targetSdk = 37
        versionCode = 6
        versionName = "1.9.0"
        ndk { abiFilters += "arm64-v8a" }   // Flasher Builder's native tools are arm64 only
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true       // Flasher Builder runs otaripper / lpmake from nativeLibraryDir, so lib*.so must be extracted
            keepDebugSymbols += "**/*.so"   // prebuilt, already stripped binaries
        }
    }

    // Release signing comes from the environment (CI secrets). Without it the release build stays unsigned.
    val keystorePath: String? = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Screens are translated step by step; untranslated text falls back to English.
    lint { disable += "MissingTranslation" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Flasher Builder's Python backend runs inside the app. buildPython must be 3.12 (same as the bundled version).
chaquopy {
    defaultConfig {
        version = "3.12"
    }
}

protobuf {
    protoc { artifact = "com.google.protobuf:protoc:4.36.2" }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                register("java") { option("lite") }
            }
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")

    // GLASMIO liquid glass bar (Miuix blur/glass, same version as the KernelSU manager)
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-glass-android:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol-android:0.9.5-rc06")   // Home / Settings icons, same as KernelSU

    implementation("androidx.graphics:graphics-shapes:1.1.0")   // continuous card corners (Glass)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Partition extraction: background job, payload parsing and decompression
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.google.protobuf:protobuf-javalite:4.36.2")
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.brotli:dec:0.1.2")
    implementation("org.tukaani:xz:1.12")

    testImplementation("junit:junit:4.13.2")
}
