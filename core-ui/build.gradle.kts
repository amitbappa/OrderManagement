plugins { alias(libs.plugins.android.library); alias(libs.plugins.kotlin.compose) }
android {
    namespace = "com.thinking.orderapplication.core.ui"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 27 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
    buildFeatures { compose = true }
}
dependencies {
    api(project(":core-model")); implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3); implementation("androidx.compose.material:material-icons-core"); implementation(libs.androidx.compose.ui); implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.coil.compose); testImplementation(libs.junit)
}
