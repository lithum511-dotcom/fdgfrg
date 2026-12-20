# BLUE PAY

**ONE MEMBERSHIP. 30 DAYS. UNLIMITED SPORTS.**

Native Android sports streaming and membership app built with **Kotlin**, **Jetpack Compose (Material 3)**, **Android Media3 ExoPlayer (HLS/DASH)**, **Firebase Authentication (Google Sign-In)**, **Cloud Firestore**, and **Firebase AI Logic (`BLUE PAY AI` in Sinhala & English)**.

## Core Architecture
- **UI & Design**: Midnight Navy (`#050B18`), Deep Navy (`#08152B`), Electric Blue (`#1677FF`), Neon Blue (`#00A8FF`) dark luxury sports design with locally bundled Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `Noto Sans Sinhala`, `JetBrains Mono`).
- **VIP Business Model**: `LKR 50.00 = 30 DAYS BLUE PAY VIP`. Early renewals extend from existing expiration date.
- **Payment Center**:
  1. **Card Payment** (hosted gateway reference tracking — never collects raw card numbers or CVV).
  2. **eZ Cash** (merchant instructions + transaction reference tracking).
  3. **Receipt Upload** (zero-permission Android Photo Picker for JPG/PNG & document picker for PDF). All submissions start as `PENDING` and activate 30-day VIP **only after admin approval**.
- **Security**: Hardened zero-trust `firestore.rules` (see `/firestore.rules` and `/firebase-blueprint.json`), immutable `/adminAuditLogs`, server timestamps, and Firebase App Check.
- **BLUE PAY AI**: Real Gemini-powered bilingual (Sinhala & English) customer support assistant via Firebase AI Logic with automatic failover (`gemini-4-hydrogen` -> `gemini-3.5-flash-lite`). No API key required in the APK.
- **Admin Control Center**: Live KPIs, receipt review/approval (+30d VIP atomic batch), match CRUD, user suspend/restore, support tickets, and audit trail (restricted to verified admin accounts).

## Required External Credentials for Full Commercial Rollout
- **Payment Gateways**: Live automatic Visa/Mastercard & eZ Cash callbacks require merchant accounts (e.g., PayHere, WEBXPAY, Dialog eZ Cash) hosted on your secure backend server.
- **Push Notifications**: Remote FCM push delivery can be connected via the Firebase Console.
- **Email/Password Auth**: This environment provisions Google Sign-In via Jetpack Credential Manager; additional providers can be enabled in the Firebase Console if needed.

## Building a Signed Release APK
1. Open the project in Android Studio.
2. Add your release `recaptcha_site_key` (already generated in `firebase_applet_config.xml`).
3. Choose **Build > Generate Signed Bundle / APK > APK**.
4. Configure your upload keystore and sign the release build.
