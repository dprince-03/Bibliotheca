---
name: mobile-development
description: Build and maintain the Bibliotheca mobile app in Kotlin with Compose Multiplatform for Android and iOS — structure, account-type feature modules, navigation, view models and Flow, the Readium reader and LCP copy protection, offline downloads and sync, secure storage, camera barcode scanning, FCM and APNs push, deep links, low-data mode, accessibility, builds, signing and store releases. Use this skill whenever the user works on a mobile feature, screen, build, release or mobile-specific bug, or asks how to structure or ship the mobile app.
---

# Mobile development

**Authority:** `docs/CLIENTS.md` (mobile), `docs/CODING_STANDARDS.md` (Kotlin), `docs/SECURITY_AND_PRIVACY.md` and `docs/DESIGN_SYSTEM.md` win over this skill. Code conventions: `coding-conventions` → `references/kotlin-compose.md`. Tests: `testing-standards` → `references/kotlin.md`.

## The stack (Kotlin decided; Compose Multiplatform proposed)

| Concern | Approach |
| --- | --- |
| UI | Compose Multiplatform, shared by Android and iOS (stable for iOS since 1.8.0); platform look where it matters: back gestures, share sheets, pickers |
| Architecture | UI → view model → use case → repository; state as `StateFlow` |
| Networking | Ktor client generated from `contracts/openapi/` |
| Local database | SQLDelight or Room multiplatform (not decided): downloads, notes, progress, notification inbox |
| Reader | Readium Kotlin toolkit (Android) and Readium Swift toolkit (iOS) behind one shared interface |
| Copy protection | Readium LCP production module, after EDRLab certification; up to 5 devices per reader |
| Scanning | Platform barcode scanners behind one interface (desk and membership cards) |
| Push | FCM (Android), APNs (iOS) |
| Purchases | Hand off to the website until in-app purchase is decided (open question 6) |

No React Native, Flutter or Expo.

## One app, four account types

- After sign-in the person lands in their last-used account type; the account switcher lists every role they hold.
- Each account type (`reader`, `author`, `library`, `school`) is a feature module with its own navigation graph, loaded lazily so readers don't carry the library desk.
- Switching account type gets a new access token from `auth` scoped to that tenant.

## Rules

- **Tokens:** the access token (10 minutes) lives in memory; the refresh token in the Android Keystore or iOS Keychain, never in plain preferences. On 401: refresh once, retry once, then sign out. Refresh tokens rotate on every use.
- **Pupils:** primary pupils sign in with a school code and a QR card or picture password; the session is bound to the device and revocable by the school.
- **Offline:** downloaded books and notes work offline for 30 days, then the licence is checked. Progress is queued and synced; when devices disagree the reader is asked "Continue from page 112?". The desk does not lend offline: it shows a paused state.
- **Low-data mode:** covers off, text only, downloads on Wi-Fi only.
- **Protected content:** Android sets the secure window flag on protected screens; iOS can't fully block screenshots, so protected school material carries a light name watermark (proposed). No printing.
- **Push:** register the device after sign-in and remove it on sign-out. Payloads carry IDs only, never titles or names; every notification opens the screen where the person can act.
- **Deep links:** App Links and Universal Links; validate every parameter.
- **Children:** age-appropriate books only; no marketing; no messaging adults outside the family (B2).
- **Privacy:** no personal data in logs, analytics or crash reports (Sentry tags carry the trace ID only).
- **Accessibility:** WCAG 2.2 AA; content descriptions on every control; touch targets at least 44 dp; respects system font scale up to 200%; reduce motion and reduce transparency honoured.
- **Text:** from resources; layouts allow 40% longer text; right-to-left ready.
- **Performance:** cold start under 3 seconds on a mid-range Android phone; lazy lists; covers loaded small first.

## Releases

- Semantic versions tagged `mobile-v1.4.0`. Store releases every two weeks with a staged rollout (10%, 50%, 100%) and a remote kill switch for risky features.
- Supported: Android 8.0 and later (tested on 2 GB RAM devices); the last two major iOS versions.

## Store release checklist

- [ ] Version and build number bumped
- [ ] Release build tested on real devices, including a low-memory Android phone
- [ ] Privacy policy URL, Apple privacy labels and privacy manifest, Google Play Data safety form accurate (children's data included)
- [ ] In-app account deletion available (30-day wait, as in `docs/REQUIREMENTS_FUNCTIONAL.md` ACC-07)
- [ ] Permissions justified (camera for scanning, notifications)
- [ ] Crash reporting with symbol upload; no personal data
- [ ] Screenshots, description and release notes updated
- [ ] Staged rollout configured
- [ ] Signing keys backed up and access-controlled, never in Git
