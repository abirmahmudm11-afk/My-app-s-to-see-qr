# Privacy Policy — Scan2Money (`com.scanqrj`)

**Effective Date:** December 10, 2026

Scan2Money ("we", "our", or the "App") respects your privacy and keeps data collection limited to what is strictly necessary to power barcode scanning, price comparisons, cloud rewards, and referral tracking.

## 1. Information We Collect
- **Google Account Profile (via Google Sign-In & Firebase Authentication):** Your Google user ID (`uid`), display name, and email address are used solely to authenticate your account, sync your wallet and scan history across devices, and manage payouts or referrals.
- **Scans & Product Lookups:** Scanned barcode strings and matched product metadata are stored in your local Room database and synced to your private user record in Cloud Firestore (`users/{uid}/scans`).
- **Referrals & Reward Ledgers:** Your deterministic referral code (`S2M-...`), referral invite claims, reward point transactions, and receipt submission metadata (using SHA-256 receipt reference hashes) are stored in Cloud Firestore.
- **Payout & Withdrawal Requests:** If you request a point redemption or a BEP-20 USDT withdrawal, your chosen destination handle or BEP-20 wallet address and request status are stored securely in Cloud Firestore for fulfillment and audit logging.
- **Preferences:** Theme, reduced motion, language, and country/currency settings are saved in local DataStore preferences and synced to your user profile.

## 2. Permissions Used
- **Camera (`CAMERA`):** Requested at runtime only when using the live barcode/QR scanner. No camera images or video are uploaded or recorded.
- **Photo Picker (Zero-Permission):** Scanning a barcode from an image uses Android's system Photo Picker (`PickVisualMedia`), giving the app access only to the single image you choose—no broad storage permissions are requested.
- **Internet & Network State:** Used to query Open Food Facts / Open Prices APIs, sync Firebase Cloud Firestore, and display optional Google AdMob rewarded ads.

## 3. Third-Party Services
- **Firebase Authentication & Cloud Firestore (Google):** Account authentication and encrypted cloud data persistence.
- **Google AdMob:** Displays optional rewarded ads and reports verified ad revenue events.
- **Open Food Facts & Open Prices (ODbL):** Public product and price lookups by barcode.
- **Google ML Kit Barcode Scanning:** Processes barcodes on-device without uploading camera frames.

## 4. Data Deletion & Control
You can review your data and submit an account deletion request directly inside the app under **Profile -> Privacy & Account Deletion**. All user-scoped collections enforce strict owner-only access rules in Cloud Firestore.
