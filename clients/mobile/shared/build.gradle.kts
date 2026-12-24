// Screens, view models and logic shared by Android and iOS (ADR 0014).
plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kmp.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
}

kotlin {
  android {
    namespace = "org.bibliotheca.mobile.shared"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    minSdk = 26 // Android 8.0, the floor in docs/CLIENTS.md
    withHostTest {} // runs commonTest on the JVM
  }

  // iOS 16+. These compile only on macOS; elsewhere Gradle skips them.
  listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
    target.binaries.framework {
      baseName = "Shared"
      isStatic = true
    }
  }

  sourceSets {
    commonMain.dependencies {
      implementation(libs.compose.runtime)
      implementation(libs.compose.foundation)
      implementation(libs.compose.material3)
      implementation(libs.compose.ui)
    }
    commonTest.dependencies { implementation(libs.kotlin.test) }
  }
}
