import java.net.URI
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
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
val marketBasketEnabled = providers.environmentVariable("ORDER_MARKET_BASKET_ENABLED")
    .orElse(providers.gradleProperty("ORDER_MARKET_BASKET_ENABLED"))
    .map(String::toBooleanStrict).orElse(false).get()
if (marketBasketEnabled) {
    val isolatedOrigin = URI(debugApiBaseUrl)
    require(isolatedOrigin.host in setOf("127.0.0.1", "localhost", "10.0.2.2") &&
        isolatedOrigin.port in 1024..65535 && isolatedOrigin.port != 8080) {
        "MARKET basket Debug requires an explicit isolated desktop loopback origin and port"
    }
}
val sellerOnboardingUrl = providers.environmentVariable("SELLER_ONBOARDING_URL")
    .orElse(providers.gradleProperty("SELLER_ONBOARDING_URL"))
    .orElse("")
    .get()
require(debugApiBaseUrl.endsWith('/')) { "ORDER_DEBUG_API_BASE_URL must end with '/'" }
require(releaseApiBaseUrl.startsWith("https://") && releaseApiBaseUrl.endsWith('/')) {
    "ORDER_API_BASE_URL must be an HTTPS URL ending with '/'"
}
require(sellerOnboardingUrl.isBlank() || sellerOnboardingUrl.startsWith("https://")) {
    "SELLER_ONBOARDING_URL must be blank or an HTTPS URL"
}

val supplyTaxQa = providers.environmentVariable("ORDER_SUPPLY_TAX_QA")
    .orElse(providers.gradleProperty("ORDER_SUPPLY_TAX_QA")).map(String::toBooleanStrict).orElse(false).get()
val billingQa = providers.environmentVariable("ORDER_BILLING_QA")
    .orElse(providers.gradleProperty("ORDER_BILLING_QA")).map(String::toBooleanStrict).orElse(false).get()
require(!billingQa || supplyTaxQa) { "Billing QA requires the isolated supply-tax QA settings" }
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
    namespace = "com.thinking.customerorder.dev"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.creativemind.woodenapple"
        minSdk = 27
        targetSdk = 36
        versionCode = 1
        versionName = "0.1-dev"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "APPLICATION_NAME", "\"FoodNest\"")
    }
    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", buildConfigString(debugApiBaseUrl))
            buildConfigField("boolean", "SANDBOX_PAYMENT_ALLOWED", sandboxPaymentAllowed.toString())
            buildConfigField("boolean", "MARKET_BASKET_ENABLED", marketBasketEnabled.toString())
            buildConfigField("boolean", "MARKET_BASKET_SANDBOX", (marketBasketEnabled && sandboxPaymentAllowed).toString())
            buildConfigField("boolean", "SUPPLY_TAX_QA", supplyTaxQa.toString())
            if (supplyTaxQa) applicationIdSuffix = if (billingQa) ".billingqa" else ".supplytaxqa"
            buildConfigField("String", "SELLER_ONBOARDING_URL", buildConfigString(sellerOnboardingUrl))
            manifestPlaceholders["usesCleartextTraffic"] = true
            manifestPlaceholders["crashlyticsCollectionEnabled"] = false
            configure<CrashlyticsExtension> { mappingFileUploadEnabled = false }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), rootProject.file("proguard-rules.pro"))
            buildConfigField("String", "API_BASE_URL", buildConfigString(releaseApiBaseUrl))
            buildConfigField("boolean", "SANDBOX_PAYMENT_ALLOWED", "false")
            buildConfigField("boolean", "MARKET_BASKET_ENABLED", "false")
            buildConfigField("boolean", "MARKET_BASKET_SANDBOX", "false")
            buildConfigField("boolean", "SUPPLY_TAX_QA", "false")
            buildConfigField("String", "SELLER_ONBOARDING_URL", buildConfigString(sellerOnboardingUrl))
            manifestPlaceholders["usesCleartextTraffic"] = false
            manifestPlaceholders["crashlyticsCollectionEnabled"] = true
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = crashlyticsMappingUploadEnabled
            }
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
    buildFeatures { compose = true; buildConfig = true }
    lint { checkTestSources = false }
}

dependencies {
    implementation("com.razorpay:checkout:1.6.41")
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation("com.google.firebase:firebase-messaging")
    implementation(project(":core-model")); implementation(project(":core-domain")); implementation(project(":core-auth"))
    implementation(project(":core-network")); implementation(project(":core-ui")); implementation(project(":app-navigation"))
    implementation(project(":feature-home")); implementation(project(":feature-auth")); implementation(project(":feature-catalog"))
    implementation(project(":feature-product")); implementation(project(":feature-cart")); implementation(project(":feature-checkout"))
    implementation(project(":feature-address")); implementation(project(":feature-profile")); implementation(project(":feature-orders"))
    implementation(project(":feature-wishlist")); implementation(project(":feature-review")); implementation(project(":feature-payment"))
    implementation(project(":feature-notifications"))
    implementation(platform(libs.androidx.compose.bom)); implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3); implementation(libs.androidx.compose.ui); implementation(libs.androidx.core.ktx)
    implementation(libs.hilt.android); ksp(libs.hilt.compiler)
    testImplementation(libs.junit); testImplementation(libs.kotlinx.coroutines.test); testImplementation(libs.mockk)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
