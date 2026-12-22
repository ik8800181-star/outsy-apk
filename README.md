![Outsy — Two hours free? Find your game.](docs/preview/outsy.svg)

# Outsy 1.1 · Android

**Can you play a match and still get back to class?** Give Outsy your free time, budget in PKR and travel time each way. It checks which activities fit, explains near misses and suggests solo ideas when there’s no game nearby.

[Get the Android test build](https://github.com/ik8800181-star/outsy-apk/actions/runs/51084141577) · [Explore Play](#play-with-friends) · [See all 17 previews](#plan-a-break)

Sign in to GitHub, download **Outsy-APK** from **Artifacts**, unzip it and choose **Try with sample activities** after installation. This is a debug build for Android 7.0 and later. [More builds](https://github.com/ik8800181-star/outsy-apk/actions/workflows/build-apk.yml)

## Plan a break

*These Android layout tests use fictional profiles and sample events. Select a screen for a full-size view.*

| **I’m free** | **Home** | **Discover** |
| :---: | :---: | :---: |
| [![I’m free](docs/preview/planner.png)](docs/preview/planner.png) | [![Home](docs/preview/home.png)](docs/preview/home.png) | [![Discover](docs/preview/discover.png)](docs/preview/discover.png) |
| Set your end time, budget and commute. | See your next plan and local activities. | Find a game by time, cost or popularity. |

![Two-hour break with travel, warm-up, a one-hour game and time to return](docs/preview/plan.svg)

With 15 minutes of travel each way, a 4–6 pm break gives you until 5:45 pm to finish. A one-hour match at 4:30 fits. A 5 pm start leaves no time to return.

## Play with friends

| **Play** | **Activity details** | **Friends** |
| :---: | :---: | :---: |
| [![Play](docs/preview/play.png)](docs/preview/play.png) | [![Activity details](docs/preview/game.png)](docs/preview/game.png) | [![Friends](docs/preview/friends.png)](docs/preview/friends.png) |
| Enter everyone’s hours to find a shared break. Split the venue cost. | Check open spots, get directions or share a plan. | Explore connections and scores in the local demo. |

## Host a meetup

| **Create** | **Manage** | **Notifications** |
| :---: | :---: | :---: |
| [![Create](docs/preview/create.png)](docs/preview/create.png) | [![Manage](docs/preview/manage.png)](docs/preview/manage.png) | [![Notifications](docs/preview/notifications.png)](docs/preview/notifications.png) |
| Set the time, venue and equipment needs. | Review requests, check the roster and edit a plan. | Open requests and catch upcoming reminders. |

## Make progress

| **Daily coach** | **Skill challenges** | **Host profile** |
| :---: | :---: | :---: |
| [![Daily coach](docs/preview/coach.png)](docs/preview/coach.png) | [![Skill challenges](docs/preview/skills.png)](docs/preview/skills.png) | [![Host profile](docs/preview/host.png)](docs/preview/host.png) |
| Start a short solo activity and earn points. | Check your starting level and follow your progress. | See who runs the game and what else they host. |

## Set up your account

| **Sign in** | **Register** | **Profile** |
| :---: | :---: | :---: |
| [![Sign in](docs/preview/login.png)](docs/preview/login.png) | [![Register](docs/preview/register.png)](docs/preview/register.png) | [![Profile](docs/preview/profile.png)](docs/preview/profile.png) |
| Try the demo without an account. | Pick a username and a city. | Manage saved plans, interests and privacy. |

## Compact and large layouts

<p align="center">
  <a href="docs/preview/login-320.png"><img src="docs/preview/login-320.png" width="29%" alt="Sign in on a compact phone in light mode"></a>
  <a href="docs/preview/discover-600.png"><img src="docs/preview/discover-600.png" width="58%" alt="Discover on a wider Android display"></a>
</p>

## Pick a plan

| <img src="docs/preview/cricket.png" width="78" alt="cricket"> | <img src="docs/preview/cycling.png" width="78" alt="cycling"> | <img src="docs/preview/photography.png" width="78" alt="photography"> | <img src="docs/preview/music.png" width="78" alt="music"> | <img src="docs/preview/board_games.png" width="78" alt="board games"> | <img src="docs/preview/hiking.png" width="78" alt="hiking"> |
| :---: | :---: | :---: | :---: | :---: | :---: |
| Cricket | Cycling | Photography | Music | Board games | Hiking |

<details>
<summary>Explore 21 more activity categories</summary>

| <img src="docs/preview/badminton.png" width="56" alt="Badminton"> Badminton | <img src="docs/preview/basketball.png" width="56" alt="Basketball"> Basketball | <img src="docs/preview/book_clubs.png" width="56" alt="Book Clubs"> Book Clubs |
| :--- | :--- | :--- |
| <img src="docs/preview/cafe_meetups.png" width="56" alt="Cafe Meetups"> Cafe Meetups | <img src="docs/preview/city_exploration.png" width="56" alt="City Exploration"> City Exploration | <img src="docs/preview/coding_meetups.png" width="56" alt="Coding Meetups"> Coding Meetups |
| <img src="docs/preview/community_events.png" width="56" alt="Community Events"> Community Events | <img src="docs/preview/content_creation.png" width="56" alt="Content Creation"> Content Creation | <img src="docs/preview/educational_events.png" width="56" alt="Educational Events"> Educational Events |
| <img src="docs/preview/food_exploration.png" width="56" alt="Food Exploration"> Food Exploration | <img src="docs/preview/football.png" width="56" alt="Football"> Football | <img src="docs/preview/group_hangouts.png" width="56" alt="Group Hangouts"> Group Hangouts |
| <img src="docs/preview/gym.png" width="56" alt="Gym"> Gym | <img src="docs/preview/language_exchange.png" width="56" alt="Language Exchange"> Language Exchange | <img src="docs/preview/movie_meetups.png" width="56" alt="Movie Meetups"> Movie Meetups |
| <img src="docs/preview/painting.png" width="56" alt="Painting"> Painting | <img src="docs/preview/running.png" width="56" alt="Running"> Running | <img src="docs/preview/sketching.png" width="56" alt="Sketching"> Sketching |
| <img src="docs/preview/tennis.png" width="56" alt="Tennis"> Tennis | <img src="docs/preview/workshops.png" width="56" alt="Workshops"> Workshops | <img src="docs/preview/yoga.png" width="56" alt="Yoga"> Yoga |

</details>

**Built with** Kotlin, Jetpack Compose, Material 3, Room, DataStore and Appwrite.

The test build uses host-reviewed waitlists. Automatic promotion and live social functions are staged. Free Together uses manually entered schedules. Reminders appear inside the app.

[Activity illustration credits](docs/preview/fluent_emoji_LICENSE.txt)

## Developer guide

| Explore the code | What to look for |
| --- | --- |
| [Time and travel rules](app/src/main/java/pk/outsy/app/domain/recommendation/FreeTimePlans.kt) | How the app explains why an event falls outside a break |
| [Recommendation engine](app/src/main/java/pk/outsy/app/domain/recommendation/RuleBasedRecommendationEngine.kt) | How rule-based scoring orders eligible activities |
| [Daily coach](app/src/main/java/pk/outsy/app/domain/quest/FreeTimeCoach.kt) | How short, self-directed tasks work offline |
| [Compose journey tests](app/src/test/java/pk/outsy/app/OutsyRecommendationAndJourneyTest.kt) | How demo onboarding, search, hosting and profile navigation are exercised |

## Build the Android app

Use JDK 17 and Android SDK Platform 37. The following commands use a local debug signing key and the project's public client configuration.

```bash
git clone https://github.com/ik8800181-star/outsy-apk.git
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

Keep server API keys and release signing credentials out of the Android project. See the [Appwrite setup guide](docs/APPWRITE_DATABASE_SETUP.md) for backend configuration.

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
