plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "org.bibliotheca.mobile"
  compileSdk { version = release(37) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "org.bibliotheca.app"
    minSdk = 26
    targetSdk = 37
    versionCode = 1
    versionName = "0.1.0"
  }

  buildFeatures { compose = true }
}

dependencies {
  implementation(project(":shared"))
  implementation(libs.androidx.activity.compose)
}
