# DayQuest: personal free-time coach

DayQuest now has two modes: Daily coach (default) and the existing Skill challenges (assessments, XP, team missions). The I Am Free screen opens the coach even when no events match.

## Recommendation logic
- Inputs: available minutes, focus, energy and indoor/outdoor preference.
- A curated catalogue of 21 personal activity ideas includes movement, practical study, creativity, relaxation, social planning and productivity.
- Filter hard constraints first, exclude today's completed tasks, rank by energy fit then task duration, rotate the candidate order for Surprise me, and build a plan of up to three distinct tasks within the time budget. For an unrestricted focus, select at most one task per category.
- Tasks are estimates and optional suggestions, not booked events, verified attendance, health prescriptions or real-time venue recommendations.
- The coach does not require an external AI service, location access or network connection. The existing activity recommendation flow remains separate.

## Completion
Each task has concrete checklist steps. Completion is self-reported and persisted using a separate Preferences DataStore keyed by user ID and demo/live session. A task counts once per calendar day; the newest 1,000 records are retained. There is no cloud synchronization or awarding of verified XP for coach tasks. Existing skill challenge XP is unchanged.

## Evaluation
Run `./gradlew :app:testDebugUnitTest` (including FreeTimeCoachTest), and manually verify plan generation, changing filters, Surprise me, checklists, relaunching and switching accounts, accessibility and small-screen scrolling.

Future product experiments: opt-in reminders, optional organizer integrations, campus pilot, retention tracking with consent. Do not collect personal health data or introduce payments without a separate privacy and product review.
