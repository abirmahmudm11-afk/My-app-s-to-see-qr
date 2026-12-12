# Scan2Money — Google Play Store Listing & Asset Guide

All graphics inside `/play_store_assets/` are sized to exact **Google Play Console** specifications and comply with Play Metadata policies (app name `Scan2Money` <= 30 chars, zero buzzwords like "Best/#1/Free", no emojis, no unverified claims).

## 1. Upload Files (`play_store_assets/`)
1. **App Icon (`512×512` PNG):** `01_play_icon_512x512.png`
2. **Feature Graphic (`1024×500` PNG):** `02_play_feature_graphic_1024x500.png`
3. **Phone Screenshots (`1080×1920`, 9:16 PNG — upload all 6 in order):**
   - `03_screen_home_dashboard.png` — Live Cloud Wallet & Scan Dashboard
   - `04_screen_live_scanner.png` — Instant CameraX + ML Kit Barcode & QR Scanner
   - `05_screen_product_prices.png` — Global Product Info & Live Store Prices
   - `06_screen_referral_rewards.png` — Invite Friends (+50 PTS Each) & Receipt Vault
   - `07_screen_usdt_earnings.png` — 10% Rewarded Ad Share & BEP-20 USDT Cashout
   - `08_screen_qr_studio.png` — Custom QR Generator & Offline Cache

---

## 2. Copy-Paste Play Console Text Fields
- **App Name (10 / 30 chars):** `Scan2Money`
- **Short Description (78 / 80 chars):** `Scan product barcodes, compare global store prices, invite friends, earn PTS.`
- **Full Description:**

```text
Scan2Money helps you turn everyday product scans, receipts, and QR codes into live store price comparisons and digital reward points.

KEY FEATURES
• Instant Barcode & QR Scanner: Real-time detection powered by CameraX and Google ML Kit supporting EAN-13, EAN-8, UPC-A, UPC-E, Code 128, and QR codes—plus zero-permission photo gallery barcode scanning.
• Global Product & Price Lookup: View ingredients, Nutri-Score, Eco-Score, and crowdsourced store prices powered by Open Food Facts and Open Prices (ODbL).
• Invite Friends & Earn Bonus PTS: Share your personal referral code (S2M-XXXXXX) from the Rewards or Profile tab. Both you and your invited friend earn +50 PTS when claimed.
• Reward Wallet & Receipt Vault: Track your points ledger, submit store receipts for review, and redeem PTS toward payouts or vouchers.
• Optional Rewarded Ads & BEP-20 Withdrawals: Watch optional AdMob rewarded ads to credit 10% of ad revenue share in USD toward BEP-20 USDT withdrawals starting at $1.00 USD.
• Built-in QR Studio: Create and save crisp high-resolution QR codes for links, Wi-Fi networks, promo codes, and wallet addresses.
```

---

## 3. Pre-Release Technical Checklist
- Export a **signed Android App Bundle (`.aab`)** from AI Studio (`scan2money-release.aab` / updated build with Referral system).
- Register your **Play App Signing SHA-1 & SHA-256** fingerprints in **Firebase Console -> Project Settings (`qr-scan-1f52e`)** so Google Sign-In works for Play Store users.
- Publish the updated `firestore.rules` (including `/referral_codes` and `/referrals`) in Firebase Console.
- Add your **Privacy Policy URL** (you can host `itch_assets/PRIVACY_POLICY.md`) in Google Play Console -> **App Content -> Privacy Policy**.
- Complete **App Content -> Data Safety** and **Advertising ID** declarations (Google Sign-In, Firebase Firestore, Google AdMob).
