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

## Appwrite Backend Setup (Migration in Progress)

Outsy is being migrated from Supabase to Appwrite Cloud. The Android Appwrite SDK foundation is in place on the `migration/appwrite-backend` branch. The repository/data operations are not yet switched over; do not treat this branch as a completed live backend until the remaining migration and build verification are finished.

1. Create a project at [Appwrite Cloud](https://cloud.appwrite.io).
2. In **Project Settings**, copy the API endpoint and Project ID.
3. Under **Platforms**, add an Android platform using this exact application ID: `com.aistudio.outsy.qkmztr`.
4. Under **Auth**, enable Email/Password.
5. Configure the app's secrets (copy `.env.example` to `.env`, or use the AI Studio Secrets panel):
   ```properties
   APPWRITE_ENDPOINT=https://YOUR_REGION.cloud.appwrite.io/v1
   APPWRITE_PROJECT_ID=YOUR_APPWRITE_PROJECT_ID
   ```
6. Never put an Appwrite server API key in the Android app. Database and storage access must be controlled with Appwrite table/bucket permissions and authenticated user sessions.

The Appwrite client is initialized by `AppwriteClientProvider`. The remaining migration work includes replacing Supabase authentication, profile/activity CRUD, image uploads, and realtime synchronization with Appwrite services, then running a clean Android build and multi-device tests.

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

<!-- appwrite-migration-build-check -->
