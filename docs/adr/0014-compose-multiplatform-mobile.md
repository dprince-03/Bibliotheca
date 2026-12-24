# 0014. Compose Multiplatform for Android and iOS

- Status: Proposed (Kotlin decided 2026-12-10)
- Date: 2026-12-14

## Context

The mobile app must be written in Kotlin for Android and iOS. Writing a separate Swift UI would double the work.

## Decision

Use Compose Multiplatform for a shared UI on Android and iOS, with platform code only where needed (the Readium reader, LCP, camera scanning, push).

## Consequences

- Compose Multiplatform for iOS has been stable since version 1.8.0 (May 2025).
- The e-book reader uses the Readium Kotlin toolkit on Android and the Swift toolkit on iOS, behind one shared interface.
- Some iOS-native polish needs platform code.

## Alternatives considered

- Kotlin Multiplatform for logic only, with SwiftUI screens: more native, about twice the UI work.
