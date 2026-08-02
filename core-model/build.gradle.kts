plugins { alias(libs.plugins.android.library) }
android {
    namespace = "com.thinking.orderapplication.core.model"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 27 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
}
dependencies { testImplementation(libs.junit) }
