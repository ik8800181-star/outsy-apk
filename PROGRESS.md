# Outsy release/v1 progress

Last updated: 2026-12-17

## Branch and safety
- [x] Created `release/v1` from `improve/commercial-quality-v1` (starting commit `04cc2d933c05b654d87396ac4aa532a0f8f91b57`).
- [x] Left `main` and all source branches unchanged.
- [x] Audited branch graph: `improve/commercial-quality-v1` is 13 commits ahead of `improve/real-world-quality`; `fix/pakistan-cities-location` diverges from commercial-quality-v1 by 13 commits on each side, with common base `f742b45feba10733b0e8b361807b2f9d633ae689`.
- [ ] Integrate location branch changes into release/v1 and review conflicts; no merge to main.

## Phase 1 — branch audit / backend source of truth
- [x] Reviewed commercial-quality branch and location branch file-level changes.
- [x] Confirmed Appwrite client SDK is present and the commercial branch's readiness notes identify Appwrite as the intended live backend.
- [ ] Complete a runtime dependency audit proving all live auth/data/storage paths use Appwrite only; legacy Supabase classes remain and must not be deleted until call sites are proven unused.
- [ ] Audit Appwrite row permissions, server-derived identity, host ownership, membership uniqueness, capacity races, reports/blocks, and notification writes.
- [ ] Add server-side transactional functions for protected activity/member operations; staging Appwrite provisioning is an owner task.
- [ ] Add migration and rollback scripts only after schema and target environment are confirmed.

## Phase 2 — build / tests / APK
- [x] Inspected latest failing Actions run #203 (commit `ff2ff29`): Kotlin compilation completed; unit tests failed.
- [x] Identified exact failing test: `OutsyRecommendationAndJourneyTest.demo mode onboarding navigates through core Outsy tabs`, line 85, a Compose scroll lookup for a cricket event after entering a search query.
- [ ] Fix the test/underlying async UI issue without weakening assertions.
- [ ] Run complete unit test suite and debug APK build; upload APK artifact only after both pass.
- [ ] Build and verify signed release AAB after owner supplies signing setup.

## Phase 3 — accounts
- [ ] Verify sign-up, email verification, login, session restore/expiry, password reset, logout, and account deletion end to end.
- [ ] Add/verify account deletion function and data-erasure policy.

## Phase 4 — activities
- [ ] Replace text date/time with date/time pickers and canonical timestamp/timezone storage.
- [ ] Verify create/edit/cancel and visibility from a second account.

## Phase 5 — joining
- [ ] Move request/approve/decline/leave/capacity enforcement to authenticated server functions with atomic membership/capacity checks.
- [ ] Test concurrent attempts for the last slot with two staging accounts.

## Phase 6 — location
- [ ] Integrate Pakistan location changes into release/v1.
- [ ] Remove hard-coded city restrictions from user-facing location entry; support searchable typed Pakistani city/area/place plus optional GPS and permission-denied fallback.
- [ ] Verify location on a physical device. Not verified by CI.

## Phase 7 — images
- [x] Commercial branch includes category-specific bundled artwork and an artwork license file.
- [ ] Audit each bundled image's source/license and record per-asset provenance.
- [ ] Verify uploaded photos persist as remote storage URLs, restart stability, upload errors, and fallback rendering.
- [ ] Unique-per-activity random/remote artwork behavior is not verified or implemented as a general guarantee.

## Phase 8 — free time
- [x] Commercial branch includes Free Time Coach, DayQuest, and I'm Free recommendation code.
- [ ] Consolidate these into one coherent flow and test real event vs self-directed idea labeling.

## Phase 9 — social and safety
- [x] Commercial branch includes Friends UI/service and a staging social-function implementation with unit tests.
- [ ] Chat is not verified as live production messaging; deploy function in staging, verify auth/blocks/private profiles, abuse reporting, and retention.
- [ ] Verify notifications, block/report enforcement, and account deletion across backend.

## Phase 10 — UI
- [ ] Audit loading/empty/error/offline states, small-screen layouts, dark mode, accessibility, and system back navigation.
- [ ] Verify on physical devices.

## Phase 11 — release
- [ ] Configure private upload signing and produce signed AAB.
- [ ] Add privacy policy and account deletion links.
- [ ] Configure crash reporting and operational monitoring.

## Current known blockers / failing checks
- Latest checked Actions run #203: test task failed; build and artifact upload were skipped.
- Test failure at line 85 is a Compose semantics lookup that cannot find the expected cricket card after search; investigate state timing and data/filter conditions before changing assertions.
- The CI workflow has a debug keystore only; debug APK is not a Play-ready signed release.
- Appwrite staging configuration and physical-device/two-user access are unavailable in this repository-only session.
