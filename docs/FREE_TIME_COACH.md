# Outsy | Class demonstration and evaluation

## The problem

A student has a short break, no specific idea and no guarantee that a group activity fits. Outsy offers a personal task immediately and keeps the event search separate. With more time, the same person can see a friend's hosted game and coordinate with them.

## Three-minute walkthrough

Use Demo Mode. All sample accounts and conversations are on one device. Never enter private information. The sample accounts can be switched by anyone holding the phone.

1. Choose **I'm Free → 5 min → Fitness**. With medium energy and a fresh day, start Push-up practice. Notice that Finish is unavailable until every step is checked. If you are demonstrating rather than exercising, explain that you're simulating the checklist on a demo account.
2. Finish, then open **DayQuest → Daily coach**. Show the 10-point increase and today's history. Revisit the same filters. A completed task cannot earn another reward today. If you have rehearsed this task already, choose a different unfinished idea and note its displayed value.
3. Change to Low energy using the daily coach's Change control. Explain why push-ups are excluded. Try Surprise me and compare the time budget. Show a very short break with no matching event and point out the difference between a suggested idea and a listing.
4. Choose **Home → Friends**. Switch to Hamza. Search for @ayaan_outsy to see Ayaan's demo points before connecting. Send a request. Switch to Ayaan, accept it, and open Activity to see Hamza's sample events. With the original demo account you can open a card or save it.
5. Open Friends, choose Message, send a question about a game and go back. Switch to Hamza, open the chat and reply. Return to Ayaan to see the reply. Use Remove friend to demonstrate the access boundary. Clear demo friends and chats at the end if desired. This leaves task points intact.

## How the decision works

FreeTimeCoach filters 21 suggestions by time, place, energy, focus, solo preference and completion today. It ranks matching interest categories first, then energy fit and duration, using a deterministic tie breaker. A category match may recommend a general exercise for a sports interest. Surprise me rotates through the eligible choices. I'm Free shows the first pick. The full planner fits up to three different tasks in the time budget, avoiding repeated categories for Anything. It is a rule-based system and works offline.

## Points and privacy

A checklist is self-reported. It cannot prove somebody exercised. Five minutes earns 10 points, with one extra point per additional estimated minute up to 30. The app checks every step, task ID and local date, then records the completion and total in one DataStore edit. This prevents double credit from overlapping taps. History retains the latest 1,000 entries. Previously saved valid entries contribute to the initial device score. Skill challenge XP remains separate. A phone reset or uninstall can erase the local score. The app does not need a camera, contact list or location to award points.

Demo profile search shows totals and supports mutual requests, hosted activity listings and text chat. No real person receives a demo message. Online functionality requires the separate staging function and is disabled by default. See [staging notes](../functions/social/README.md).

## Small usability study

Ask five students for consent and let them try the tasks without coaching. Use anonymous participant numbers. Record the actual results. Stop if they are uncomfortable.

| Task | Measure | Proposed target |
| --- | --- | --- |
| Find a useful five-minute task | Seconds from Home to Start and number of wrong turns | 4 of 5 within 30 seconds |
| Explain the reward | Can the student predict duplicate credit and distinguish XP? | 4 of 5 correct |
| Identify what is real | Can the student distinguish a suggested idea, demo listing and confirmed booking? | All 5 correct |
| Find a person's score and request friendship | Time and help requests | 4 of 5 without assistance |
| Message after acceptance | Can the student predict who sees a message and who sees the score? | All 5 correct |

These are proposed criteria. No user-study results are claimed. For the presentation, bring a record of one observed problem, the change it led to and the result of a repeat test. Check compact phones, large text, dark mode, TalkBack, rotation and offline recovery.
