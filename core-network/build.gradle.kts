plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}
android {
    namespace = "com.thinking.orderapplication.core.network"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 27 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
}
dependencies {
    api(project(":core-model")); implementation(project(":core-domain")); implementation(project(":core-auth"))
    api(libs.retrofit); implementation(libs.retrofit.converter.gson); api(libs.okhttp); implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android); ksp(libs.hilt.compiler)
    testImplementation(libs.junit); testImplementation(libs.mockwebserver); testImplementation(libs.kotlinx.coroutines.test); testImplementation(libs.mockk)
}
