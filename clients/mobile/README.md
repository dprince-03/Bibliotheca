# mobile

The Bibliotheca mobile app for Android 8.0+ and iOS 16+: Kotlin with Compose Multiplatform (ADR 0014). One app for every account type.

A runnable shell: the Android app opens a placeholder screen, and `shared/` has one passing test.

| Folder | Holds |
| --- | --- |
| `shared/` | Screens, view models and logic for both platforms (`commonMain`), plus `androidMain` and `iosMain` |
| `androidApp/` | The Android entry point |
| `iosApp/` | The iOS entry point; see its README |

## Run it

Needs JDK 21+ and the Android SDK (`ANDROID_HOME`). iOS needs a Mac with Xcode.

- `make test`: shared tests
- `make build`: debug APK; `make dev` installs it on an emulator
- `make lint`: Android lint

## Still to do

Ktor for the API (proposed), on-device storage for offline reading, the Readium LCP mobile toolkit, push notifications, and design tokens in Kotlin from the Style Dictionary build.
