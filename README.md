# BUY SELL INDIA (Android)

Modern Indian online marketplace Android app built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Supabase**.

- **App Name:** Buy Sell India
- **Package Name (`applicationId`):** `com.buysellindia.app`
- **Platform:** Android (minSdk 24, targetSdk 37)
- **Backend:** Supabase (Auth + PostgreSQL Database + Storage + Row Level Security)

---

## Features

- **Mobile Number (+91) & Password Auth:** Login & Signup via Supabase Auth (AES-256-GCM Keystore encrypted session persistence).
- **Home Feed:** Hero banner, categories, featured carousel, latest 2-column grid, city filter, pull/tap refresh.
- **Search & Nearby Search:** Keyword, category, condition, city filters + real GPS **Near Me** radius filter (`5 km`, `25 km`, `100 km`, `All`) & **Nearest first** sorting.
- **Sell Product & Photo Upload:** Zero-permission Android Photo Picker, automatic JPEG compression, upload to Supabase Storage `product-photos` bucket, optional GPS location tag, toggle to show/hide mobile number for Call/WhatsApp.
- **Product Details:** Full specs, seller card, Share, Save to Wishlist, Make Offer, Buy Now, **Call** (dialer), **WhatsApp** (`wa.me`), and **In-App Chat**.
- **Buyer ↔ Seller Chat:** Real conversation inbox & live-polling chat room protected by participant-only RLS.
- **Saved Products & Profile:** Cloud-synced wishlist, My Listings (Mark Sold / Relist / Delete), Incoming & Sent Offers (Accept / Decline), Edit Profile.

---

## 1. Supabase Backend Setup (5 Minutes)

1. Create a free project at [https://supabase.com](https://supabase.com).
2. Open **SQL Editor → New Query**, paste the entire contents of [`supabase/schema.sql`](supabase/schema.sql), and click **Run**.
   - This creates all tables (`profiles`, `products`, `saved_products`, `offers`, `conversations`, `messages`), RLS policies, triggers, and the `product-photos` Storage bucket.
3. Open **Authentication → Providers → Email**:
   - Turn **OFF** `Confirm email` so users who sign up with their Mobile Number + Password can log in immediately without SMS/email verification gateways.
4. Open **Settings → API** and copy:
   - `Project URL` → `SUPABASE_URL`
   - `anon public` key → `SUPABASE_ANON_KEY`
   - *(NEVER put your `service_role` key inside the Android app or GitHub!)*

---

## 2. Secrets Configuration

### In AI Studio Build
Add these two secrets in the **AI Studio Secrets panel**:
- `SUPABASE_URL`
- `SUPABASE_ANON_KEY`

### Local Development
Copy `.env.example` to `.env` (already gitignored) and fill in your two values. **Never commit `.env` to GitHub.**

---

## 3. Build APK & Play Store AAB from Android Mobile (GitHub Actions)

### Step A: Add GitHub Repository Secrets
Open your GitHub repository on mobile/desktop:
**Settings → Secrets and variables → Actions → New repository secret**

For **Debug APK** (`android.yml`):
- `SUPABASE_URL`
- `SUPABASE_ANON_KEY`

For **Signed Release APK & Play Store AAB** (`release-aab.yml`), also add:
- `KEYSTORE_BASE64` — Base64-encoded upload keystore (`my-upload-key.jks`, alias must be `upload`)
- `STORE_PASSWORD` — Keystore password
- `KEY_PASSWORD` — Key password

Generate a Play Store upload keystore (run once on any computer or Termux):
```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 my-upload-key.jks > keystore_base64.txt
```
Copy the content of `keystore_base64.txt` into the `KEYSTORE_BASE64` GitHub Secret, then delete the local `.txt` file.

### Step B: Run Workflow from Android Phone
1. Open the GitHub mobile app or Chrome → your repo → **Actions**.
2. Tap **Build Debug APK & Run Tests** (or **Build Play Store AAB & Release APK**).
3. Tap **Run workflow**.
4. Once green, scroll down to **Artifacts** and download:
   - `BUY-SELL-INDIA-Debug-APK`
   - `BUY-SELL-INDIA-PlayStore-AAB` (upload `.aab` directly to Google Play Console)
   - `BUY-SELL-INDIA-Release-APK`

---

## 4. Security Notes

- No API keys, `.env`, `.jks`/`.keystore`, or `service_role` tokens are committed in this repository.
- All database tables enforce **Row Level Security (RLS)** so private profiles, wishlists, offers, and chat messages are restricted strictly to authorized owners/participants.
- Android uses `usesCleartextTraffic="false"` (HTTPS only), `allowBackup="false"`, zero-permission Photo Picker, and `ACTION_DIAL` instead of `CALL_PHONE`.
- Remember: Android APKs can be decompiled; always ensure Supabase RLS is enabled on every table and never include `service_role` keys in client builds.
