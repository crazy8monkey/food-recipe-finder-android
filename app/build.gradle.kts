import com.android.build.api.variant.BuildConfigField
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlinx.serialization)
}

/**
 * Secrets exposed to the app as BuildConfig fields. Each is resolved in this order:
 *  1. Environment variable          -> CI (e.g. GitHub Actions secrets)
 *  2. secrets.properties            -> local development, git-ignored
 *  3. local.defaults.properties     -> committed blank placeholders, so a fresh clone builds
 */
val secretKeys = listOf("APP_ID", "APP_KEY")

fun loadProperties(fileName: String): Properties = Properties().apply {
    val file = rootProject.file(fileName)
    if (file.isFile) file.inputStream().use(::load)
}

val secretProperties = loadProperties("secrets.properties")
val defaultSecretProperties = loadProperties("local.defaults.properties")

fun resolveSecret(key: String): Provider<String> =
    providers.environmentVariable(key)
        .orElse(providers.provider { secretProperties.getProperty(key) })
        .orElse(providers.provider { defaultSecretProperties.getProperty(key) })
        .orElse("")
        .map { it.trim().removeSurrounding("\"") }

androidComponents {
    onVariants { variant ->
        secretKeys.forEach { key ->
            variant.buildConfigFields?.put(
                key,
                resolveSecret(key).map { value ->
                    val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
                    BuildConfigField("String", "\"$escaped\"", null)
                }
            )
        }
    }
}

android {
    namespace = "com.schmidt.foodrecipefinder"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.schmidt.foodrecipefinder"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.ui)
    implementation(libs.algolia.search.client)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.ktor.client.mock)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.androidx.espresso.core)
    testImplementation(libs.robolectric)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}