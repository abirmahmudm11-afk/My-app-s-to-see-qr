# Scan2Money (Android)

Scan2Money is a Kotlin + Jetpack Compose Material 3 Android app combining live **CameraX + ML Kit Barcode & QR Scanning**, real-time **Open Food Facts & Open Prices** product lookup, **Google AdMob Rewarded Ads** (crediting 10% of impression value to the user's USD balance), **Firebase Auth & Cloud Firestore** wallet sync, and **Binance USDT (BEP-20)** withdrawal requests (`$1.00` USD minimum).

## Core Features

- **CameraX + ML Kit Scanner (13 Symbologies + Bottom Sheet Results)**: Live camera preview with tap-to-focus, flashlight toggle, zero-permission Android Photo Picker (`PickVisualMedia`), GS1 Modulo-10 manual GTIN entry, and a Material 3 Bottom Sheet displaying matched products, QR product links, promo codes, and copyable values.
- **Live Product & Price Catalog**: Real-time Open Food Facts v2 API + Open Prices lookup backed by Firestore and offline Room caching.
- **Rewarded Ads & Earnings Ledger**: Google Mobile Ads SDK banner and rewarded video integrations with `OnPaidEventListener` impression accounting (`10%` share) and Binance USDT BEP-20 payout requests (`>= $1.00 USD`).
- **Google Play Compliant**: Least-privilege permissions (`INTERNET`, `CAMERA` with `required="false"`), adaptive PNG/XML launcher icons, no broad storage permissions, and built-in Data Safety & account deletion controls.

## Release Builds (Google Play Store & itch.io)

Configure your upload keystore via environment variables:

```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
```

- **Google Play Store (`.aab`)**:
  ```bash
  gradle :app:bundleRelease
  ```
- **itch.io / Direct Android Distribution (`.apk`)**:
  ```bash
  gradle :app:assembleRelease
  ```
- **Unit & Robolectric UI Tests**:
  ```bash
  gradle :app:testDebugUnitTest
  ```
