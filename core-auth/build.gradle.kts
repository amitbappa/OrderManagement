plugins { alias(libs.plugins.android.library); alias(libs.plugins.hilt); alias(libs.plugins.ksp) }
android {
    namespace = "com.thinking.orderapplication.core.auth"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 27 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
}
dependencies {
    implementation(project(":core-model"))
    implementation(project(":core-domain"))
    implementation(libs.androidx.datastore.preferences); implementation(libs.hilt.android); ksp(libs.hilt.compiler)
    implementation(libs.okhttp); implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit); testImplementation(libs.kotlinx.coroutines.test); testImplementation(libs.mockwebserver); testImplementation(libs.mockk)
}
