plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

// Hard-code the major/minor version; CI fills the patch from the workflow run number.
val appMajor = 1
val appMinor = 0
val appPatch = (System.getenv("GITHUB_RUN_NUMBER")
    ?: project.findProperty("buildNumber")?.toString()
    ?: "0").toIntOrNull() ?: 0

val signingKeyFile = System.getenv("SIGNING_KEY_FILE")
val signingStorePassword = System.getenv("SIGNING_STORE_PASSWORD")
val signingKeyAlias = System.getenv("SIGNING_KEY_ALIAS")
val signingKeyPassword = System.getenv("SIGNING_KEY_PASSWORD")
val signingValues = listOf(signingKeyFile, signingStorePassword, signingKeyAlias, signingKeyPassword)
val hasSigning = signingValues.all { !it.isNullOrBlank() }
require(signingValues.none { !it.isNullOrBlank() } || hasSigning) {
    "Set all signing variables (SIGNING_KEY_FILE, SIGNING_STORE_PASSWORD, SIGNING_KEY_ALIAS, " +
        "SIGNING_KEY_PASSWORD) or none of them."
}

android {
    namespace = "com.example.locationwidget"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.locationwidget"
        minSdk = 26; targetSdk = 34
        versionCode = appMajor * 10_000_000 + appMinor * 100_000 + appPatch
        versionName = "$appMajor.$appMinor.$appPatch"
    }
    signingConfigs {
        if (hasSigning) {
            create("release") {
                storeFile = file(signingKeyFile!!)
                storePassword = signingStorePassword
                this.keyAlias = signingKeyAlias
                this.keyPassword = signingKeyPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.google.android.material:material:1.12.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
}
