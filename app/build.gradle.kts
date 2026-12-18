import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.ksp)
    alias(libs.plugins.google.services)
}

// Load signing credentials from keystore.properties (never commit that file)
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties()
if (keystorePropsFile.exists()) {
    FileInputStream(keystorePropsFile).use { keystoreProps.load(it) }
}

android {
    namespace = "com.beakai.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.beakai.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "1.4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // All four standard ABIs in one universal APK
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
    }

    signingConfigs {
        create("release") {
            storeFile     = file("${rootProject.projectDir}/${keystoreProps["storeFile"]}")
            storePassword = keystoreProps["storePassword"] as String
            keyAlias      = keystoreProps["keyAlias"] as String
            keyPassword   = keystoreProps["keyPassword"] as String
            // V1 = JAR signing (required by some OEM installers & Android <= 6)
            // V2 = APK Signature Scheme v2 (Android 7+, faster verification)
            // V3 = Rotation-capable scheme (Android 9+)
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled   = false
            isShrinkResources = false
            isDebuggable      = true
        }
        release {
            // R8 minification and resource shrinking are intentionally OFF.
            // Firebase and biometric libraries rely on reflection; R8 strips
            // required classes producing a broken APK. Keep rules in
            // proguard-rules.pro are retained for when minification is re-enabled.
            isMinifyEnabled   = false
            isShrinkResources = false
            isDebuggable      = false
            signingConfig     = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    lint {
        // Disable the lintVital check that runs during release builds.
        // It locks JAR files in the lint-cache while Android Studio is open,
        // causing FileSystemException failures on Windows.
        checkReleaseBuilds = false
        abortOnError = false
    }

    // No ABI splits -- everything in one universal APK
    packaging {
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/INDEX.LIST"
            )
        }
        // Store .so files uncompressed (page-aligned) in the APK so Android
        // can mmap them directly without extracting (required for OEM compatibility).
        jniLibs {
            useLegacyPackaging = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        }
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.database)
    implementation(libs.firebase.auth)

    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.androidx.biometric)
    implementation(libs.androidx.appcompat)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    androidTestImplementation(libs.androidx.compose.ui.test.manifest)
}

android.applicationVariants.configureEach {
    outputs.configureEach {
        val output = this
        if (output is com.android.build.gradle.internal.api.BaseVariantOutputImpl) {
            output.outputFileName = "BeakAI-${name}.apk"
        }
    }
}

// ---------------------------------------------------------------------------
//  Post-build task: copy the signed release APK to the project root as BeakAI.apk
//  Run:  ./gradlew assembleRelease copyReleaseApk
// ---------------------------------------------------------------------------
tasks.register("copyReleaseApk") {
    dependsOn("assembleRelease")
    doNotTrackState("Copies APK to project root; destination contains Gradle internals")
    doLast {
        val src = layout.buildDirectory.dir("outputs/apk/release").get().asFile
            .listFiles()?.firstOrNull { it.name.endsWith(".apk") }
        if (src != null) {
            val dst = File(rootProject.projectDir, "BeakAI.apk")
            src.copyTo(dst, overwrite = true)
            println("BeakAI.apk -> ${dst.absolutePath}  (${dst.length() / 1024} KB)")
        } else {
            throw GradleException("Release APK not found in build/outputs/apk/release/")
        }
    }
}
