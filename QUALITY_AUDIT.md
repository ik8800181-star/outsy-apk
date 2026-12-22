# Outsy existing-feature quality audit

Branch reviewed: `release/v1`
Date: 2026-12-17
Scope: correctness, reliability, consistency, usability and safe behaviour of features already present. This is a source-code audit, not a claim that every issue has been reproduced on a device.

Severity:
- **P0**: release-blocking security/data integrity risk.
- **P1**: core user flow can fail or mislead users.
- **P2**: degraded behaviour, scale, usability or maintainability.
- **Not verified**: needs staging backend, two accounts, device or runtime test.

## Confirmed from source / CI

| ID | Severity | Existing area | Evidence and user impact | Required correction |
|---|---|---|---|---|
| Q-001 | P1 | Demo mode / app startup | Latest CI run #212 failed compilation because `MainActivity` calls `OutsyViewModel.displayState(state)`, but that method and its `demoRequested` state were absent after the branch integration. | Restored the demo state flag, display-state projection, activation on entering demo and reset on logout in commit `e0db112`. Run #213 is the verification run; outcome pending. |
| Q-002 | P0 | Appwrite activity writes | `AppwriteDataService` builds owner permissions and creator/host fields from caller-provided `activity.hostId`; participant, request, profile, notification, block and report methods similarly accept user IDs. A modified client can attempt writes as another user unless Appwrite row rules/functions independently reject them. | Derive identity from authenticated Appwrite session inside server functions. Validate host ownership and requester identity server-side. Do not trust IDs supplied by the Android client. Verify table-level and row-level permissions in staging. |
| Q-003 | P0 | Join / capacity | `OutsyRepository.joinActivityInstant` checks cached `spotsLeft` and existing local members before writing a participant. Concurrent users can both pass this check for the last space. | One authenticated server function must atomically check activity state/capacity, enforce uniqueness and create membership. Return authoritative roster/count. |
| Q-004 | P1 | Activity and profile discovery | Appwrite profile and activity queries use `Query.limit(100)`; attendee loading also uses a 100-row limit. Older records silently disappear once a table exceeds the limit. | Add cursor pagination, stable sorting and incremental loading. Test beyond 100 records and across page boundaries. |
| Q-005 | P1 | Save / block / notification data | Saved activities, blocked users and notification indexes are stored as JSON lists on a single profile/index row. Concurrent read-modify-write operations can overwrite one another. | Store each save/block/notification as an independently indexed row with unique constraints and paginated queries, or use server-side atomic transactions. |
| Q-006 | P1 | Profile update | Repository updates Room first and swallows Appwrite profile/public-profile errors. The UI can appear saved locally while the server remains unchanged, then lose the change on another device. | Use pending/synced/error state; show retry and distinguish local-only from server-confirmed changes. Do not silently report success. |
| Q-007 | P1 | Notification actions | Notification creation and read updates catch and ignore remote failures. The local list can diverge from the account's other devices. | Show sync state, retry safely, and reconcile from the server after reconnect. Make notification IDs idempotent. |
| Q-008 | P1 | Account registration and recovery | Inspected `AppwriteAuthService` implements email/password registration, sign-in and sign-out. It contains no email-verification, password-recovery or account-deletion methods. Registration creates a session immediately. | Add Appwrite verification and recovery flows, expiry/invalid-link handling and server-side account deletion with dependent-data cleanup. Test email delivery in staging. |
| Q-009 | P1 | Activity creation | `CreateActivityScreen` uses weekday chips and editable free-text date/time. This permits invalid, ambiguous or past dates and does not provide a canonical timestamp/timezone. | Use date/time pickers; validate future start, end/duration, timezone and daylight-saving edge cases; store UTC timestamp plus timezone/locale display. |
| Q-010 | P1 | Image upload | Upload failure handling differs by backend path; the legacy Supabase branch can return the original local URI on upload failure. Such a URI is not a durable public image reference on other devices. | Live publishing must fail visibly if upload fails. Store only remote storage IDs/URLs; add retry, file validation, size limits, ownership checks and restart/second-device tests. |
| Q-011 | P1 | Activity lifecycle | Cancellation writes activity update and then separately sends notifications. A notification failure is swallowed, and no durable outbox/retry is evident. | Commit state change and notification/outbox event together server-side; retry delivery without duplicating notifications. |
| Q-012 | P1 | Join request workflow | Request creation and notifications are separate operations. The client caches the request after remote creation, and approval/decline must be checked against the host's server identity and current capacity. | Enforce state transitions on server: pending→approved/declined/cancelled only; host-only decision; no duplicate pending requests; recheck capacity at approval. |
| Q-013 | P1 | Backend source of truth | Appwrite is the enabled path, but Supabase classes and fallback code remain. Multiple paths increase risk of different validation, error and persistence behaviour. | Remove dead Supabase runtime paths only after a call-site and data-migration audit. Keep one documented backend and one repository contract. |
| Q-014 | P2 | Account profile defaults | Appwrite sign-in and registration fallback profile creation defaults city to Lahore. That can silently misrepresent a user who has not selected a city. | Use an explicit “Choose your city” empty state; preserve the user's entered city and never assume Lahore. |
| Q-015 | P2 | Remote refresh / offline state | Repository catches transient activity-refresh errors and retains Room cache without exposing whether data is stale. Users can mistake old activities for current listings. | Add last-synced timestamp, offline/stale banner, retry action and clear distinction between cached and current data. |
| Q-016 | P2 | Feedback / report / block | Feedback, reports and blocks can be written locally before remote operations that are swallowed. This can make the UI imply a report/block was submitted when it was not. | Server-confirm these safety actions, show a receipt/status, retry securely, and enforce blocks on server-side discovery, chat and notifications. |
| Q-017 | P2 | User-facing join controls | A pending join request is represented by a disabled button with no cancel-request action. If the request was sent in error, user has no way to withdraw it in that state. | Add a clear cancel-request action and server-side pending→cancelled transition, or clearly explain how to contact the host. |
| Q-018 | P2 | Image rights | The commercial branch has an artwork license file, but the source audit did not establish per-file provenance and license terms for every asset. | Add an asset inventory with filename, source URL, author, license, date acquired and any attribution requirement. Verify host-uploaded image moderation and takedown. |

## Existing-feature behaviour that needs systematic verification

These are acceptance checks, not claims that each feature is currently broken.

| Existing feature | Normal behaviour required |
|---|---|
| Sign up / login / logout | Clear validation; duplicate email and username handled; keyboard/email autofill; errors explained; session restored only for the correct account; logout clears private cached state. |
| Home / activity feeds | No fake or duplicate events; cancelled/full/past activities labelled or hidden appropriately; stable ordering; refresh and offline state; blocked hosts excluded consistently. |
| Discover / search | Search by title, category, host, city and venue; filters combine predictably; clearing search restores results; pagination does not reset filters; empty/error/loading states differ. |
| Activity cards | Correct category artwork; remote image failure fallback; long titles and Urdu/large text do not clip; consistent date, location, cost and capacity labels. |
| Activity details | Card and detail values agree; host identity correct; cancelled/full/past state prevents joining; save/share/report controls have clear success/error feedback. |
| Create / edit / cancel | Validate required fields and participant capacity; prevent past events and invalid costs; preserve data when editing; only host can edit/cancel; cancellation visible to all attendees. |
| Join / leave / request | Duplicate taps safe; last place never overbooked; host cannot join as attendee; no self-approval; pending request state syncs on another device; leave frees capacity exactly once. |
| Profile / avatar | Upload persists remotely; profile edits survive restart and another device; privacy setting enforced by server, not just hidden UI; no broken image or stale profile cache. |
| Saved activities | Save/unsave idempotent; state consistent across screens/devices; deleted/cancelled activity handled cleanly. |
| Notifications | Correct recipient and activity; unread count accurate; opening navigates to the right item; mark-read persists; cancelled/deleted targets show a safe fallback. |
| Friends / social | Request state transitions are consistent; no self/duplicate requests; blocked users cannot re-contact or appear in protected surfaces; private profile rules enforced. |
| DayQuest / Free Time Coach / I'm Free | Recommendations are deterministic for same inputs where expected; no fabricated live events; no irrelevant city matches; saved progress survives restart; reset and back navigation work. |
| Location | Permission denial is non-fatal; typed location still works; GPS never overrides a manually selected place without consent; location is not shared when sharing is off. |
| Settings / theme | Dark theme covers dialogs, sheets, text fields and system bars; preferences survive restart; accessibility labels and touch targets are adequate. |
| Navigation | Back from sheets/details returns to previous context; no duplicate destinations; login/logout resets protected navigation; process recreation restores a safe screen. |

## Additional engineering checks before public launch

- Add integration tests against an isolated Appwrite staging project, including permission-denial tests for every protected operation.
- Add two-account end-to-end tests for profile privacy, activity ownership, join requests, capacity, notifications, blocking and cancellation.
- Add Room migration tests from every released schema version; test upgrade without clearing app data.
- Add request timeouts, bounded retries with jitter, idempotency keys and cancellation propagation. Do not retry non-idempotent writes blindly.
- Validate all remote data at repository boundaries: missing/unknown enum values, malformed dates, empty IDs, negative prices/capacity, impossible participant counts and unsafe URLs.
- Add structured logs with request IDs and redaction. Never log passwords, tokens, precise location or private message bodies.
- Check dependency updates, Android target SDK, exported components, backup policy, cleartext traffic, network security config and release minification.
- Add accessibility checks: TalkBack labels, contrast, dynamic font scaling, keyboard navigation, RTL/Urdu layout and minimum touch size.
- Test poor connectivity, app process death during writes, duplicate taps, expired sessions, clock/timezone changes and storage permission changes.
- Verify crash reporting, backup/restore and incident response before inviting real users.

## Audit limits

No physical device, live Appwrite staging project, two test accounts, Play Console or legal approval was available during this source review. Any runtime-dependent item remains **not verified** until tested in those environments.
