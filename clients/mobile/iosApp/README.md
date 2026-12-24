# iosApp

The iOS app: a thin SwiftUI host for the shared Compose UI (`../shared`). iOS 16+.

Not created yet, because the Xcode project has to be made on a Mac:

1. In Xcode, create an iOS App named `iosApp` in this folder (bundle ID `org.bibliotheca.app`).
2. Add a build phase that runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` from `clients/mobile`.
3. Show `MainViewControllerKt.MainViewController()` (add it to `shared/src/iosMain`) through a `UIViewControllerRepresentable`.

The Kotlin Multiplatform wizard at kmp.jetbrains.com produces the same layout and is the quickest start.
