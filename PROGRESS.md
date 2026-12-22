# Verified build c93acd4
GitHub Actions 50251120134 passed the Android debug tests, social and simulated attendance checks, and APK build. Earlier run 50250662040 failed on returning from DayQuest. Fixed navigation and preserved the journey assertions. Runs were grouped, individual intermediate commits were not all built.
Reviewed 320dp login and 600dp dark Discover. APK v2 signature, digest and 27 distinct fallback images verified.
Remaining work includes two-phone Appwrite testing, server function integration and permission migration, reliable push delivery, account recovery, verification, unique handles, deletion, crash reporting, live social setup, complete offline states, additional device layouts and release signing. See OWNER_TASKS.md. Production was untouched.

# Pakistan release track\n\nBoth requested source branches and release/v1 are ancestors of the tested planner build de93cbe. Preserving all three histories.\n# Outsy release/v1 progress

Last updated: 2026-12-17

## Existing-feature quality audit
- [x] Added `QUALITY_AUDIT.md` with confirmed source/CI findings, severity, user impact, correction guidance, and feature-by-feature acceptance checks.
- [x] Confirmed a release build regression: missing `displayState` in `OutsyViewModel` made `MainActivity` fail compilation; restored demo display-state handling in commit `e0db112`.
- [ ] Verify commit `e0db112` with Actions run #213; at the latest check its unit-test step was still running.
- [ ] Fix the next failing test/build issue from actual CI logs before claiming the branch builds.
- [ ] Implement P0/P1 reliability and security fixes in isolated phases with tests; do not alter production Appwrite data/permissions from this repository-only session.

## Branch and safety
- [x] Created `release/v1` from `improve/commercial-quality-v1`.
- [x] Integrated the Pakistan-location branch into `release/v1` with a merge commit. The conflicting shared-artwork file was intentionally kept from the commercial branch, which has per-category bundled assets and license documentation.
- [x] Left `main` and all source branches unchanged.
- [x] Kept the merge isolated to `release/v1`; no production Appwrite data or permissions were changed.

## Phase 1 — branch audit / backend
- [x] Compared `improve/commercial-quality-v1` and `fix/pakistan-cities-location`; they had diverged from their common base.
- [x] Confirmed Appwrite is the only enabled live backend in `OutsyRepository` (`isSupabaseConfigured` returns false). Legacy Supabase classes and dead fallback code remain for reference; they were not deleted without a full call-site removal review.
- [x] Recorded release and owner blockers in `OWNER_TASKS.md`.
- [x] Identified client-supplied identity/ownership values in Appwrite data-service methods as a P0 security risk; details and remediation are in `QUALITY_AUDIT.md`.
- [ ] Complete staging security review of Appwrite table/row permissions and verify server-derived identity.
- [ ] Move activity creation/edit/cancel and membership/request/approval/decline/leave/capacity writes behind authenticated Appwrite Functions with atomic capacity checks.
- [ ] Add staged migration and rollback scripts only after staging schema is confirmed.

## Phase 2 — build / tests / APK
- [x] Inspected Actions run #203: compilation succeeded, but the test task failed and the APK build/upload were skipped.
- [x] Found the failing Compose journey test waited for text in a lazy list before scrolling; off-screen rows are not composed until the list scrolls. Restored a scroll-to-node assertion rather than weakening the test.
- [x] Made demo seed recovery restore missing activities when the local activity table is empty.
- [x] Added `release/v1` to the APK workflow push triggers.
- [ ] Latest release/v1 CI run #211 was still running its unit-test step at the last check. No passing test/build result or APK artifact is confirmed yet.
- [ ] After tests pass, confirm APK artifact exists and download it.
- [ ] Configure protected signing secrets and produce a signed release AAB after owner setup.

## Phase 3 — accounts
- [x] Confirmed Appwrite email/password sign-up, sign-in, and current-session logout code paths exist.
- [ ] Email verification, password reset, session-expiry recovery, and account deletion are not verified; account deletion is not implemented in the inspected service.
- [ ] Verify startup session identity with Appwrite and test with real staging accounts.

## Phase 4 — activities
- [ ] Replace date/time text and weekday presets with native date/time pickers and canonical timestamp/timezone storage.
- [ ] Verify create/edit/cancel and second-user visibility.

## Phase 5 — joining
- [ ] Client-side checks are not sufficient for capacity or ownership. Implement server-authoritative membership/request functions with atomic last-slot handling.
- [ ] Test request, approve, decline, leave, retries, and simultaneous joins with two staging accounts.

## Phase 6 — location
- [x] Added fine/coarse runtime permission handling for the I’m Free location action and retained Pakistan-only reverse-geocode acceptance.
- [x] Removed the fixed city catalogue from I’m Free and Discover location entry; both accept a typed city, area, or place.
- [x] Typed location matching now checks activity city and venue fields in Discover and the free-time recommendation engine.
- [ ] GPS permission flows and geocoding are not verified on a physical device; typed-place matching is not verified against live Appwrite records.

## Phase 7 — images
- [x] Kept the commercial branch's per-category bundled artwork and image license file.
- [ ] Verify each asset's commercial-use license and record individual provenance.
- [ ] Verify host upload, remote URL persistence after restart, retry/error handling, and unique no-repeat imagery across separate activities. These are not fully verified.

## Phase 8 — free time
- [x] Commercial branch contains the Free Time Coach, DayQuest, and I’m Free components.
- [ ] Consolidate the screens into one guided flow and verify that real events are clearly distinguished from self-directed ideas.

## Phase 9 — social and safety
- [x] Commercial branch contains Friends UI/service code and a staging social-function implementation with unit tests.
- [ ] Live chat, notifications, block/report enforcement, moderation, account erasure, and Appwrite function deployment are not verified.
- [ ] Run two-user staging tests and abuse/reporting tests.

## Phase 10 — UI
- [ ] Audit loading/empty/error/offline states, dark mode, accessibility, compact screens, and system back navigation on physical devices.

## Phase 11 — release
- [ ] Configure private upload signing and produce a signed AAB.
- [ ] Publish privacy policy and account/data deletion links.
- [ ] Configure crash reporting, backups, support, and operational monitoring.

## Known release blockers
- No confirmed passing CI run or downloadable APK yet.
- The current CI pipeline has only a debug APK path, not a Play-ready signed AAB.
- Appwrite staging project/schema/permissions and function deployment require owner access.
- Two-user, GPS, image upload, offline, and physical-device verification remain outstanding.
- See `OWNER_TASKS.md` for the owner-only setup and access tasks.

- 1. Preserve merged city, artwork and planner baseline — source committed. See CI for verification. Live deployment and device checks pending.

- 2. Five labelled tabs and DayQuest through the planner — source committed. See CI for verification. Live deployment and device checks pending.

- 3. Simplify Home to free time, city and friend plans — source committed. See CI for verification. Live deployment and device checks pending.

- 4. Include round-trip travel and clarify planner matches — source committed. See CI for verification. Live deployment and device checks pending.

- 5. Stage Discover filters and link venues to Maps — source committed. See CI for verification. Live deployment and device checks pending.

- 6. Three-step hosting with deliberate category, solo and approval choices — source committed. See CI for verification. Live deployment and device checks pending.

- 7. Move joining up, allow withdrawal and stage transactional attendance function — source committed. See CI for verification. Live deployment and device checks pending.

- 8. Separate profile settings, surface points and clear unauthorized sessions — source committed. See CI for verification. Live deployment and device checks pending.

- 9. Refresh open conversations and preserve unsent drafts — source committed. See CI for verification. Live deployment and device checks pending.

- 10. Add release gates, policy drafts, edit alerts and server tests — source committed. See CI for verification. Live deployment and device checks pending.

- Restore the planner at its time selector when returning from DayQuest after phase 6 journey failure — source committed. See CI for verification. Live deployment and device checks pending.

- Record build evidence and remaining release gates [skip ci] — source committed. See CI for verification. Live deployment and device checks pending.

- Connect Android attendance commands to staged Appwrite function and test authorization boundaries — source committed. See CI for verification. Live deployment and device checks pending.
