import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.plugin)
    alias(libs.plugins.legacy.kapt)
}

android {
    namespace = "com.jayanth.jmoney.wear"
    compileSdk = 37

    // Load development credentials from local.properties
    val localProperties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        FileInputStream(localPropertiesFile).use { localProperties.load(it) }
    }

    signingConfigs {
        create("release") {
            val keystorePath = localProperties.getProperty("keystore.path") ?: ""
            val keystorePassword = localProperties.getProperty("keystore.password") ?: ""
            val keyAliasStr = localProperties.getProperty("key.alias") ?: ""
            val keyPasswordStr = localProperties.getProperty("key.password") ?: ""

            if (keystorePath.isNotEmpty()) {
                storeFile = rootProject.file(keystorePath)
                storePassword = keystorePassword
                keyAlias = keyAliasStr
                keyPassword = keyPasswordStr
            }
        }
    }

    defaultConfig {
        applicationId = "com.jayanth.jmoney.wear"
        minSdk = 30
        targetSdk = 37
        versionCode = (project.findProperty("app.versionCode") as? String)?.toInt() ?: 7
        versionName = (project.findProperty("app.versionName") as? String) ?: "2.1.0"

        val devEmail = localProperties.getProperty("dev.email") ?: ""
        val devPassword = localProperties.getProperty("dev.password") ?: ""

        buildConfigField("String", "DEV_EMAIL", "\"$devEmail\"")
        buildConfigField("String", "DEV_PASSWORD", "\"$devPassword\"")

        val supabaseUrl = localProperties.getProperty("supabase.url") ?: ""
        val supabaseAnonKey = localProperties.getProperty("supabase.anonKey") ?: ""

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")

        ndk {
            abiFilters += "armeabi-v7a"
        }
    }

    androidResources {
        localeFilters += "en"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            val keystorePath = localProperties.getProperty("keystore.path") ?: ""
            if (keystorePath.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                signingConfig = signingConfigs.getByName("debug")
            }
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
    useLibrary("wear-sdk")
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kapt {
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.core.splashscreen)
    implementation(libs.play.services.wearable)
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.wear.tooling.preview)

    // Wear Tiles
    implementation(libs.wear.tiles)
    debugImplementation(libs.wear.tiles.tooling)
    implementation(libs.wear.protolayout)
    implementation(libs.wear.protolayout.expression)
    implementation(libs.wear.protolayout.material)
    implementation(libs.concurrent.futures)

    // Lifecycle ViewModel
    implementation(libs.lifecycle.viewmodel.compose)

    // Hilt
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Secure Storage
    implementation(libs.security.crypto)

    // Wear Input
    implementation(libs.wear.input)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    kapt(libs.room.compiler)

    // WorkManager
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    kapt(libs.hilt.work.compiler)

    // Supabase
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)

    // Ktor Client
    implementation(libs.ktor.client.okhttp)

    // Kotlinx Serialization
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.ui.test.junit4)
    debugImplementation(libs.ui.test.manifest)
    debugImplementation(libs.ui.tooling)
}

configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlinx" && requested.name == "kotlinx-metadata-jvm") {
            useVersion("2.1.0")
        }
    }
}