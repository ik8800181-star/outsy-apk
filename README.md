![Outsy — Two hours free? Find your game.](docs/preview/outsy.svg)

# Outsy · Android activity planner

**Find a game, a meetup or a solo activity that fits the time you actually have.**

You have two hours between classes, PKR 500 and no team. A cricket match starts in 20 minutes. Can you get there, play and make it back? Outsy uses your free time, budget and travel estimate to narrow down the options.

**Kotlin** · Jetpack Compose · Material 3 · Room · DataStore · Appwrite

## Pick a plan

| <img src="docs/preview/cricket.png" width="78" alt="cricket"> | <img src="docs/preview/cycling.png" width="78" alt="cycling"> | <img src="docs/preview/photography.png" width="78" alt="photography"> | <img src="docs/preview/music.png" width="78" alt="music"> | <img src="docs/preview/board_games.png" width="78" alt="board games"> | <img src="docs/preview/hiking.png" width="78" alt="hiking"> |
| :---: | :---: | :---: | :---: | :---: | :---: |
| Cricket | Cycling | Photography | Music | Board games | Hiking |

## Inside the app

<p align="center">
  <img src="docs/preview/login-320.png" alt="Outsy sign-in screen with the option to try sample activities" width="29%">
  &nbsp;&nbsp;
  <img src="docs/preview/discover-600.png" alt="Discover showing a sample cricket game in Peshawar with its cost, start time and remaining spots" width="58%">
</p>

*Sign-in and Discover rendered by the Android layout tests using sample data.*

Choose **Try with sample activities** to explore without an account. Search for a cricket match in **Discover**, adjust your budget in **I’m free**, or complete a short solo challenge in **Daily coach**.

## Can you make it back before class?

![A two-hour break with 15 minutes each for travel, warm-up, return and spare time around a one-hour match](docs/preview/plan.svg)

For a break from 4 to 6 pm with 15 minutes of travel each way, the earliest possible start is 4:15 pm and the latest finish is 5:45 pm. A one-hour match at 4:30 fits. The same match at 5:00 leaves no time to get back.

The planner checks scheduled events against the time window, available spots and budget before ranking them by preference. It uses Pakistan local time. Search supports Urdu text, and the planner recognizes city spelling variants such as Nowshera and Nowshehra.

## Behind the app

- **Android** · Kotlin and Jetpack Compose power the screens. Room and DataStore keep local data and preferences.
- **Planning** · A rule-based engine filters activities and explains why a match falls outside your available time.
- **Testing** · Automated checks cover demo onboarding, search, recommendations and attendance rules.

The previews show the v1 development build with sample data. Live attendance integration is staged.

[Activity artwork credits and license](docs/preview/fluent_emoji_LICENSE.txt)
