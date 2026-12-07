import java.net.URI
import java.util.Properties
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val devSigningPropertiesFile = rootProject.file("dev-signing.properties")
val devSigningProperties = Properties().apply {
    if (devSigningPropertiesFile.isFile) {
        devSigningPropertiesFile.inputStream().use(::load)
    }
}
val devSigningKeys = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
if (devSigningPropertiesFile.isFile) {
    val missingKeys = devSigningKeys.filter { devSigningProperties.getProperty(it).isNullOrBlank() }
    require(missingKeys.isEmpty()) {
        "dev-signing.properties is missing required properties: ${missingKeys.joinToString()}"
    }
}

fun buildConfigString(value: String): String = "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val debugApiBaseUrl = providers.environmentVariable("ORDER_DEBUG_API_BASE_URL")
    .orElse(providers.gradleProperty("ORDER_DEBUG_API_BASE_URL"))
    .orElse("http://192.168.1.186:8080/")
    .get()
val releaseApiBaseUrl = providers.environmentVariable("ORDER_API_BASE_URL")
    .orElse(providers.gradleProperty("ORDER_API_BASE_URL"))
    .orElse("https://release-api-not-configured.invalid/")
    .get()
val crashlyticsMappingUploadEnabled = providers
    .environmentVariable("CRASHLYTICS_MAPPING_UPLOAD_ENABLED")
    .orElse(providers.gradleProperty("CRASHLYTICS_MAPPING_UPLOAD_ENABLED"))
    .map(String::toBooleanStrict)
    .orElse(false)
    .get()
val sandboxPaymentAllowed = providers.environmentVariable("ORDER_SANDBOX_PAYMENT_ALLOWED")
    .orElse(providers.gradleProperty("ORDER_SANDBOX_PAYMENT_ALLOWED"))
    .map(String::toBooleanStrict)
    .orElse(false)
    .get()
require(debugApiBaseUrl.endsWith('/')) { "ORDER_DEBUG_API_BASE_URL must end with '/'" }
require(releaseApiBaseUrl.startsWith("https://") && releaseApiBaseUrl.endsWith('/')) {
    "ORDER_API_BASE_URL must be an HTTPS URL ending with '/'"
}

val supplyTaxQa = providers.environmentVariable("ORDER_SUPPLY_TAX_QA")
    .orElse(providers.gradleProperty("ORDER_SUPPLY_TAX_QA")).map(String::toBooleanStrict).orElse(false).get()
require(!supplyTaxQa || sandboxPaymentAllowed) { "Supply tax QA requires sandbox payment permission" }
if (supplyTaxQa) {
    val qaUri = URI(debugApiBaseUrl)
    require(qaUri.host in setOf("127.0.0.1", "localhost", "10.0.2.2") && qaUri.port in 1024..65535 && qaUri.port != 8080) {
        "Supply tax QA requires a local isolated Backend port, separate from canonical 8080"
    }
    // The isolated package is not registered with the ordinary app's Firebase project.
    tasks.matching { it.name == "processDebugGoogleServices" }.configureEach { enabled = false }
}

android {
    namespace = "com.thinking.orderapplication"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.thinking.marketorder"
        minSdk = 27
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "ORDER_CHANNEL", "\"MARKET\"")
        buildConfigField("String", "APPLICATION_NAME", "\"Market Order\"")
    }

    val devReleaseSigning = if (devSigningPropertiesFile.isFile) {
        signingConfigs.create("devRelease") {
            storeFile = file(devSigningProperties.getProperty("storeFile"))
            storePassword = devSigningProperties.getProperty("storePassword")
            keyAlias = devSigningProperties.getProperty("keyAlias")
            keyPassword = devSigningProperties.getProperty("keyPassword")
        }
    } else {
        null
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", buildConfigString(debugApiBaseUrl))
            buildConfigField("boolean", "SANDBOX_PAYMENT_ALLOWED", sandboxPaymentAllowed.toString())
            buildConfigField("boolean", "SUPPLY_TAX_QA", supplyTaxQa.toString())
            if (supplyTaxQa) applicationIdSuffix = ".supplytaxqa"
            manifestPlaceholders["usesCleartextTraffic"] = true
            manifestPlaceholders["crashlyticsCollectionEnabled"] = false
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                rootProject.file("proguard-rules.pro"),
            )
            buildConfigField("String", "API_BASE_URL", buildConfigString(releaseApiBaseUrl))
            buildConfigField("boolean", "SANDBOX_PAYMENT_ALLOWED", "false")
            buildConfigField("boolean", "SUPPLY_TAX_QA", "false")
            manifestPlaceholders["usesCleartextTraffic"] = false
            manifestPlaceholders["crashlyticsCollectionEnabled"] = true
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = crashlyticsMappingUploadEnabled
            }
            devReleaseSigning?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { compose = true; buildConfig = true }
    lint { checkTestSources = false }
}

dependencies {
    implementation("com.razorpay:checkout:1.6.41")
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(project(":core-model"))
    implementation(project(":core-domain"))
    implementation(project(":core-auth"))
    implementation(project(":core-network"))
    implementation(project(":core-ui"))
    implementation(project(":feature-cart"))
    implementation(project(":feature-address"))
    implementation(project(":feature-orders"))
    implementation(project(":feature-profile"))
    implementation(project(":feature-auth"))
    implementation(project(":feature-catalog"))
    implementation(project(":feature-product"))
    implementation(project(":feature-wishlist"))
    implementation(project(":feature-review"))
    implementation(project(":feature-checkout"))
    implementation(project(":feature-payment"))
    implementation(project(":app-navigation"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.mockk)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
