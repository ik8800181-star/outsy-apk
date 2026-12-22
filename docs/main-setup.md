# Outsy — Make Your Free Time Count

Outsy is an Android activity discovery and social connection application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room**, **DataStore**, and **Supabase**.

---

## Android Compatibility
- **Minimum SDK:** Android 7.0 (`minSdk = 24`)
- **Target & Compile SDK:** Android 16 (`targetSdk = 36`, `compileSdk = 36`)
- **Language:** Kotlin + Jetpack Compose + Coroutines / Flow
- **Design System:** Deep Navy (`#0B1D33`), Electric Lime (`#B8F227`), Off-White (`#F6F8FB`), Soft Grey (`#E7ECF2`) with Light & Dark themes and locally bundled `Plus Jakarta Sans` & `Inter` typography.

---

## Key Features
1. **Home:** Outsy branding, personalized greeting, avatar & unread notification badge, search shortcut, prominent **I'm Free** planner card, categories, recommended, nearby, popular, trending, and upcoming meetups.
2. **I'm Free Smart Planner:** Recommends activities based on available time, budget (PKR), energy level, solo vs. social preference, indoor vs. outdoor preference, interests, and city — implemented behind `RecommendationProvider` (`RuleBasedRecommendationEngine`) so an AI backend can plug in cleanly.
3. **Discover:** Search and filter across 27 categories (Sports & Fitness, Social, Creative, Learning & Exploration) by city, date, budget, skill level, and indoor/outdoor, with optional coarse location detection (`ACCESS_COARSE_LOCATION`).
4. **Create & Manage Activities:** Host activities with validation and optional cover images via the zero-permission Android Photo Picker (`PickVisualMedia`). Hosts can edit, cancel, review join requests (accept/reject), and manage participants.
5. **Social, Safety & Notifications:** User profiles, saved/joined/hosted/history lists, in-app notification center (structured for FCM via `PushNotificationBridge`), plus Report Activity, Report User, Block User, and Privacy controls.
6. **Honest Demo Mode vs. Live Supabase Backend:** When `SUPABASE_URL` and `SUPABASE_ANON_KEY` are not configured, Outsy runs in **Demo Mode** with a clearly labeled banner and `DEMO` badges on sample activities so demo data is never mistaken for live events.

---

## Supabase Backend Setup
1. Create a free project at [supabase.com](https://supabase.com).
2. Open the **SQL Editor** and execute:
   - `supabase/schema.sql` (creates `profiles`, `activities`, `categories`, `activity_members`, `join_requests`, `saved_activities`, `interests`, `notifications`, `feedback`, `reports`, Row Level Security policies, and `activity-images` / `avatars` storage buckets).
   - `supabase/seed.sql` (populates categories and interests).
3. Copy `.env.example` to `.env` (or configure keys in the **Secrets** panel in AI Studio):
   ```properties
   SUPABASE_URL=https://YOUR_PROJECT_ID.supabase.co
   SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
   ```
   > **Security Note:** Only use your Supabase **anon / publishable** key in the Android client. Never put your `service_role` secret in `.env` or Android code.

---

## Building APKs

### Debug APK
```bash
gradle :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Signed Release APK / Play Store App Bundle
1. Generate an upload keystore (keep it private, never commit it):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Export signing environment variables:
   ```bash
   export KEYSTORE_PATH=/path/to/my-upload-key.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password
   ```
3. Build release APK or AAB:
   ```bash
   gradle :app:assembleRelease
   gradle :app:bundleRelease
   ```
