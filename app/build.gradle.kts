import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.kevshupp.kevoptimizer"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.kevshupp.kevoptimizer"
        minSdk = 33
        targetSdk = 37
        versionCode = 2
        versionName = "0.3.0"
    }

    // Release: llave privada ~/.android-keys/kevshupp-release.jks (común a los proyectos Kev) si hay contraseña en
    // local.properties o en el entorno; si no, la clave debug (solo sirve para probar en el equipo propio)
    val localProps = Properties().apply {
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun secret(name: String): String? = System.getenv(name) ?: localProps.getProperty(name)
    val releaseKeystore = file("${System.getProperty("user.home")}/.android-keys/kevshupp-release.jks")
    val releasePassword = secret("RELEASE_KEYSTORE_PASSWORD")
    val hasReleaseKey = releaseKeystore.exists() && !releasePassword.isNullOrBlank()
    if (hasReleaseKey) signingConfigs.create("release") {
        storeFile = releaseKeystore
        storePassword = releasePassword
        keyAlias = secret("RELEASE_KEY_ALIAS") ?: "kevshupp"
        keyPassword = secret("RELEASE_KEY_PASSWORD") ?: releasePassword
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (hasReleaseKey) "release" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
