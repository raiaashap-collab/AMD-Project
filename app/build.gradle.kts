import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.devtools.ksp") version "2.0.21-1.0.28"
    id("com.google.gms.google-services")
}

// Load local.properties for API keys
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { localProperties.load(it) }
}

// Load optional secrets.properties (NOT committed) for local development.
val secretsProperties = Properties()
val secretsPropertiesFile = rootProject.file("secrets.properties")
if (secretsPropertiesFile.exists()) {
    secretsPropertiesFile.inputStream().use { secretsProperties.load(it) }
}

/**
 * Reads api-key.txt in one of two formats:
 *  1) KEY=VALUE per line (supports MAPS_API_KEY / FREEIMAGE_API_KEY)
 *  2) a single raw key string (heuristic: Google keys often start with "AIza")
 *
 * This file must be gitignored.
 */
fun readApiKeyFile(file: File): Map<String, String> {
    if (!file.exists()) return emptyMap()

    val nonEmpty = file.readLines()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .filterNot { it.startsWith("#") || it.startsWith("//") }

    if (nonEmpty.isEmpty()) return emptyMap()

    // Key=Value format
    if (nonEmpty.any { it.contains('=') }) {
        return nonEmpty
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (k.isBlank() || v.isBlank()) null else k to v
            }
            .toMap()
    }

    // Single raw value format
    val raw = nonEmpty.first()
    return if (raw.startsWith("AIza")) {
        mapOf("MAPS_API_KEY" to raw)
    } else {
        mapOf("FREEIMAGE_API_KEY" to raw)
    }
}

val apiKeyTxt = readApiKeyFile(rootProject.file("api-key.txt"))

/** Resolve secrets with secure precedence: env > secrets.properties > api-key.txt > local.properties */
fun getSecret(name: String): String {
    val fromEnv = System.getenv(name)
    if (!fromEnv.isNullOrBlank()) return fromEnv

    val fromSecrets = secretsProperties.getProperty(name)
    if (!fromSecrets.isNullOrBlank()) return fromSecrets

    val fromApiKeyTxt = apiKeyTxt[name]
    if (!fromApiKeyTxt.isNullOrBlank()) return fromApiKeyTxt

    val fromLocalProps = localProperties.getProperty(name)
    if (!fromLocalProps.isNullOrBlank()) return fromLocalProps

    return ""
}

fun quoteForBuildConfig(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.example.fitlife"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.fitlife"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Add Google Maps API key (env/secret manager preferred; local fallback supported)
        manifestPlaceholders["MAPS_API_KEY"] = getSecret("MAPS_API_KEY")
        
        // FreeImage API key for image uploads
        // SECURITY NOTE: This key is embedded in the APK and can be extracted.
        // The default key is FreeImage.host's PUBLIC demo key
        // with rate limits and intended for development/testing only.
        // For production use:
        // 1. Register your own key at https://freeimage.host/
        // 2. Consider fetching keys from a secure backend or Firebase Remote Config
        // 3. Implement rate limiting and abuse detection on your backend
        // 4. The public demo key has usage limits - not suitable for production
        buildConfigField("String", "FREEIMAGE_API_KEY", quoteForBuildConfig(getSecret("FREEIMAGE_API_KEY")))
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Lifecycle components
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // Google Maps
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)

    // Glide for image loading
    implementation(libs.glide)

    // JSON (used by workout recommendation export)
    implementation(libs.gson)

    // RecyclerView
    implementation(libs.androidx.recyclerview)

    // CardView
    implementation(libs.androidx.cardview)

    // Fragment KTX
    implementation(libs.androidx.fragment.ktx)

    // Security for encrypted shared preferences
    implementation(libs.androidx.security.crypto)

    // Splash Screen API
    implementation(libs.androidx.core.splashscreen)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
