# Scan2Money — itch.io Public Publish Kit

Everything inside `/itch_assets/` is prepared for publishing **Scan2Money** (`com.scanqrj`) publicly on **itch.io**.

## 1. Included Promotional Photos (`itch_assets/`)
1. `01_itch_cover_630x500.png` (`630×500`) — Upload to **Cover image** on itch.io.
2. `02_itch_banner_1280x720.png` (`1280×720`) — Upload to **Page Banner / Header / Social Promo Thumbnail**.
3. `03_store_icon_512x512.png` (`512×512`) — Crisp square **App Icon / Emblem**.
4. **Real App UI Screenshots (`1080×1920`) — Upload all 6 to the itch.io Screenshots sidebar:**
   - `04_screenshot_home_dashboard.png` — Home Wallet & Live Dashboard
   - `05_screenshot_live_scanner.png` — Real-Time CameraX + ML Kit Barcode Scanner
   - `06_screenshot_price_compare.png` — Global Store Price Comparison & Trend Chart
   - `07_screenshot_referrals_rewards.png` — Refer Friends (+50 PTS Each) & Receipt Vault
   - `08_screenshot_usdt_earnings.png` — 10% Rewarded Ad Share & BEP-20 USDT Withdrawal
   - `09_screenshot_qr_studio.png` — Custom QR Generator & Offline Cache

## 2. Included Copy-Paste Store Text (`itch_assets/`)
- `ITCH_IO_PAGE_HTML.html` — Ready-to-paste rich HTML store description for itch.io's Description editor.
- `PRIVACY_POLICY.md` — Accurate Privacy Policy & Permissions disclosure for Scan2Money.
- `RELEASE_NOTES_v1.0.md` — Launch announcement / Devlog post for v1.0.

---

## 3. Copy-Paste itch.io Project Form Fields

- **Title:** `Scan2Money — Barcode, QR & Rewards`
- **Project URL slug:** `scan2money`
- **Short description / tagline:** `Scan barcodes & QR codes, compare global store prices, refer friends for +50 PTS, and earn rewards.`
- **Classification:** `Tools` (or `Other`)
- **Kind of project:** `Downloadable`
- **Pricing:** `Free` (or `$0 / Name Your Own Price` for supporter tips)
- **Release status:** `Released`
- **Tags:** `android`, `barcode-scanner`, `qr-code`, `price-comparison`, `rewards`, `utility`, `productivity`

---

## 4. Upload & Go-Live Checklist
1. **Export Signed APK:** From AI Studio, open the menu -> **Generate APK** to export a fresh signed `.apk` containing the Referral update.
2. **Upload APK to itch.io:** In itch.io **Edit Game -> Uploads**, upload your signed `.apk`, check **Android** under Platform, and select **This file will be installed / played on Android**.
3. **Upload Cover & All 6 Screenshots:** Set `01_itch_cover_630x500.png` as your Cover Image, optionally upload `02_itch_banner_1280x720.png` as your Banner in **Edit Theme**, and upload screenshots `04` through `09` in order.
4. **Publish Live:** Paste `ITCH_IO_PAGE_HTML.html` into the Description box, set **Visibility & access** to **Public**, click **Save**, and publish `RELEASE_NOTES_v1.0.md` in **Devlogs**.
5. **Firebase Console Pre-Flight (`qr-scan-1f52e`):**
   - Publish your updated `firestore.rules` (including `/referral_codes` and `/referrals` rules) in Firebase Console -> **Firestore Database -> Rules**.
   - Ensure your **Release Keystore SHA-1 / SHA-256** fingerprints are added in Firebase Console -> **Project Settings -> Your Apps (Android)** so Google Sign-In works for public users installing the itch.io APK.
   - In AdMob Console, create a dedicated Banner Ad Unit ID and update `admob_banner_unit_id` in `res/values/strings.xml` before final APK export.
