import java.util.Properties
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Settings you edit live in remnantbox.properties at the project root (not in this file),
// so update packages can replace this file without erasing them.
val remnantSettings = Properties().apply {
    val file = rootProject.file("remnantbox.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun setting(name: String): String = remnantSettings.getProperty(name, "").trim()

/** Turns a setting into a safe Java string literal for BuildConfig. */
fun quoted(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
val releaseStoreFile = System.getenv("REMNANTBOX_STORE_FILE")
val releaseStorePassword = System.getenv("REMNANTBOX_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("REMNANTBOX_KEY_ALIAS")
val releaseKeyPassword = System.getenv("REMNANTBOX_KEY_PASSWORD")
android {
    namespace = "com.remnantbox.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.remnantbox.app"
        minSdk = 24
        targetSdk = 35
        // Every update you ship must have a HIGHER versionCode than the one before it.
        versionCode = 3
        versionName = "0.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GITHUB_REPO", quoted(setting("githubRepo")))
    }
    signingConfigs {
        create("release") {
            if (!releaseStoreFile.isNullOrBlank()) {
                storeFile = file(releaseStoreFile)
            }
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", quoted(setting("apiBaseUrlDebug")))
        }
        release {
            signingConfig = signingConfigs.getByName("release")
                buildConfigField("String", "API_BASE_URL", quoted(setting("apiBaseUrlRelease")))
                isMinifyEnabled = false
                proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
             "proguard-rules.pro"
            )
        }
        create("staging") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "API_BASE_URL", quoted(setting("apiBaseUrlStaging")))
            matchingFallbacks += listOf("release")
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

// Room writes a JSON description of every database version here. Commit these files:
// they are what lets you write and test migrations when the schema changes.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.security.crypto)

    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.androidx.glance.appwidget)
}
