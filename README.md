# Outsy

**Find a game, a meetup or a solo activity that fits the time you actually have.**

You have two hours between classes, PKR 500 and no team. A cricket match starts in 20 minutes. Can you get there, play and make it back? Outsy uses your free time, budget and travel estimate to narrow down the options.

[Explore the Android app](https://github.com/ik8800181-star/outsy-apk/tree/release/v1) · [Get a debug APK](https://github.com/ik8800181-star/outsy-apk/actions/workflows/build-apk.yml?query=branch%3Arelease%2Fv1+is%3Asuccess) · [Read the planner tests](https://github.com/ik8800181-star/outsy-apk/blob/release/v1/app/src/test/java/pk/outsy/app/PlannerRegressionTest.kt)

**Kotlin** · Jetpack Compose · Material 3 · Room · DataStore · Appwrite

## Try it without an account

<p align="center">
  <img src="docs/preview/login-320.png" alt="Outsy sign-in screen with the option to try sample activities" width="29%">
  &nbsp;&nbsp;
  <img src="docs/preview/discover-600.png" alt="Discover showing a sample cricket game in Peshawar with its cost, start time and remaining spots" width="58%">
</p>

*Sign-in and Discover rendered by the Android layout tests using sample data.*

1. Open a successful [v1 build](https://github.com/ik8800181-star/outsy-apk/actions/workflows/build-apk.yml?query=branch%3Arelease%2Fv1+is%3Asuccess). Sign in to GitHub and download **Outsy-APK** under **Artifacts**. Unzip it to get the debug APK for Android 7.0 or newer.
2. Choose **Try with sample activities**. Open **Discover** and search for **Cricket**. Sample activities stay on the device.
3. Open **I’m free** and set your time window. Under **Budget, energy & group preferences**, change the travel estimate and budget. Sample schedules are illustrative.
4. For a short solo break, try **Daily coach**. Complete a guided activity and see your points update.

## How the planner works

For a break from 4 to 6 pm with 15 minutes of travel each way, the earliest possible start is 4:15 pm and the latest finish is 5:45 pm. A one-hour match at 4:30 fits. The same match at 5:00 leaves no time to get back.

The planner checks scheduled events against the time window, available spots and budget before ranking them by preference. It uses Pakistan local time. Search supports Urdu text, and the planner recognizes city spelling variants such as Nowshera and Nowshehra.

| Explore the code | What to look for |
| --- | --- |
| [Time and travel rules](https://github.com/ik8800181-star/outsy-apk/blob/release/v1/app/src/main/java/pk/outsy/app/domain/recommendation/FreeTimePlans.kt) | How the app explains why an event falls outside a break |
| [Recommendation engine](https://github.com/ik8800181-star/outsy-apk/blob/release/v1/app/src/main/java/pk/outsy/app/domain/recommendation/RuleBasedRecommendationEngine.kt) | How rule-based scoring orders eligible activities |
| [Daily coach](https://github.com/ik8800181-star/outsy-apk/blob/release/v1/app/src/main/java/pk/outsy/app/domain/quest/FreeTimeCoach.kt) | How short, self-directed tasks work offline |
| [Compose journey tests](https://github.com/ik8800181-star/outsy-apk/blob/release/v1/app/src/test/java/pk/outsy/app/OutsyRecommendationAndJourneyTest.kt) | How demo onboarding, search, hosting and profile navigation are exercised |

## Build the Android app

The featured version is on **release/v1**. It uses Appwrite for connected features. Attendance integration is staged. The public APK is a development build.

Use JDK 17 and Android SDK Platform 37. The following commands use a local debug signing key and the project's public client configuration.

```bash
git clone --branch release/v1 --single-branch https://github.com/ik8800181-star/outsy-apk.git
cd outsy-apk
cp -n .env.example .env
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi
./gradlew testDebugUnitTest assembleDebug --no-configuration-cache
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To run the backend rule tests with Node.js 22 or later, use the following command.

```bash
node --test functions/social/social.test.mjs functions/attendance/attendance.test.mjs
```

Keep server API keys and release signing credentials out of the Android project. See the [Appwrite setup guide](https://github.com/ik8800181-star/outsy-apk/blob/release/v1/docs/APPWRITE_DATABASE_SETUP.md) for backend configuration.

## Android 1.1 testing notes

The app opens on **I'm free**. Enter a budget and one-way travel minutes, then choose an end time or duration. Use **Play** to search games and equipment, enter overlapping schedules in Free Together or split a venue cost. The host button opens the three-step editor. Directions and sharing open the Android chooser. Calendar insertion is available for scheduled live activities.

The Android namespace is `pk.outsy.app`. The default application ID remains compatible with the existing Appwrite platform. Register any new ID with Appwrite and other identity providers before building with `-PoutsyApplicationId=pk.outsy.app`. CI uses a temporary debug signing key. Do not distribute it as a stable update channel.

### Live data contract

| Records | Access and behavior |
| --- | --- |
| profiles / public_profiles | Owner account data and a separately published directory |
| activities | Host, venue, PKR budget, Pakistan local schedule, UTC start/end and capacity |
| outsy_activity_attendees | Per-event participants including the host |
| join_requests | Requests and host-reviewed waitlist entries, oldest first |
| notifications | User-specific activity updates. The in-app screen also shows upcoming plans within two hours |
| outsy_social | Optional staging function for friends and messaging |

See the [table definitions](scripts/setup-appwrite.cjs), [social setup](functions/social/README.md) and [attendance migration](migrations/attendance.md). The legacy Supabase schema is historical. Android only connects to Appwrite. Keep server setup credentials in a separate, ignored `.env.server` outside the Android project.

The standard build uses host review for waitlists. Automatic promotion is staged in the attendance function for instant-join events. Keep server functions off until the staging schema, authenticated permissions, concurrent last-place handling and rollback have been validated. Background push delivery is not configured.
