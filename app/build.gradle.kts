import java.util.Properties

plugins {
    id("com.android.application")
    // Kotlin comes built into AGP 9; only the Compose compiler plugin is needed.
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signing material is never committed. Provide it through keystore.properties
// (git-ignored) or environment variables. Without it, release builds fall back
// to the debug keystore so anyone can build and install the app.
val keystoreProperties = Properties().apply {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.exists()) propertiesFile.inputStream().use { load(it) }
}

fun signingProperty(key: String, environment: String): String? =
    keystoreProperties.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: System.getenv(environment)?.takeIf { it.isNotBlank() }

// Version is injected by the Release branch workflow:
//   -PkasielVersionName=1.0.<run> -PkasielVersionCode=<run>
// Local builds keep a stable 1.0.0 / code 1.
val appVersionName = providers.gradleProperty("kasielVersionName").orNull ?: "1.0.0"
val appVersionCode = providers.gradleProperty("kasielVersionCode").orNull?.toIntOrNull() ?: 1

android {
    namespace = "com.kasiel.player"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.kasiel.player"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        buildConfigField("String", "GITHUB_REPO", "\"andiimdevlp/Kasiel-Player\"")
        buildConfigField(
            "String",
            "GITHUB_RELEASES_API",
            "\"https://api.github.com/repos/andiimdevlp/Kasiel-Player/releases\"",
        )
    }

    signingConfigs {
        create("release") {
            val storePath = signingProperty("storeFile", "KASIEL_STORE_FILE")
            if (storePath != null) {
                val store = rootProject.file(storePath)
                if (store.exists()) {
                    storeFile = store
                    storePassword = signingProperty("storePassword", "KASIEL_STORE_PASSWORD")
                    keyAlias = signingProperty("keyAlias", "KASIEL_KEY_ALIAS")
                    keyPassword = signingProperty("keyPassword", "KASIEL_KEY_PASSWORD")
                }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Use the release keystore when configured, otherwise debug signing.
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
                ?: signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
            )
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

// Com Kotlin embutido no AGP o jvmTarget já segue compileOptions.targetCompatibility (17).

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")

    // Reprodução em segundo plano, notificação e controles de mídia (Bluetooth, lockscreen).
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
