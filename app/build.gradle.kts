import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    kotlin("android")
}

val ksPropsFile = listOf(
    rootProject.file("keystore.properties"),
    file("/data/home/.secrets/guotelly/keystore.properties")
).firstOrNull { it.exists() }

val ksProps = Properties().apply {
    if (ksPropsFile != null) {
        ksPropsFile.inputStream().use { load(it) }
    }
}

fun signingVal(env: String, key: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: ksProps.getProperty(key)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.guotelly.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.guotelly.tv"
        minSdk = 24
        targetSdk = 34
        val name = System.getenv("GUOTELLY_VERSION_NAME") ?: "1.2.0"
        fun leadingInt(part: String?) = part?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
        val parts = name.split(".")
        versionCode = leadingInt(parts.getOrNull(0)) * 10000 + leadingInt(parts.getOrNull(1)) * 100 + leadingInt(parts.getOrNull(2))
        versionName = name
        buildConfigField("String", "AUTHOR", "\"qaqmin\"")
        buildConfigField("String", "REPO_URL", "\"https://github.com/qaqmin/guotelly\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            val ksPath = signingVal("GUOTELLY_KEYSTORE", "keystore.file")
            if (ksPath != null && file(ksPath).exists()) {
                storeFile = file(ksPath)
                storePassword = signingVal("GUOTELLY_STORE_PASSWORD", "keystore.password")
                keyAlias = signingVal("GUOTELLY_KEY_ALIAS", "keystore.key.alias")
                keyPassword = signingVal("GUOTELLY_KEY_PASSWORD", "keystore.key.password")
            }
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        getByName("debug") {
            if (signingConfigs.getByName("release").storeFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        getByName("release") {
            if (signingConfigs.getByName("release").storeFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources.excludes += setOf("META-INF/versions/**", "META-INF/*.kotlin_module")
    }
}

dependencies {
    implementation("androidx.core:core:1.8.0")
    implementation("com.google.zxing:core:3.5.3")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(project(":core")) { exclude(group = "org.json") }
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-ui:1.8.0")
    testImplementation("junit:junit:4.13.2")
}
