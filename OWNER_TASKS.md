## Attendance integration
Provision outsy-attendance using functions/attendance/main.mjs in staging. Follow migrations/attendance.md before building with -PoutsyAttendance=true. The flag routes join, leave, remove, approve, decline and cancel through the function with no direct-write retry. Request creation, withdrawal, host edits and notification fan-out still require migration before production cutover. Keep the flag off until those gates pass.

# Release gates for Pakistan
- Keep the current package until you choose a permanent application ID. Register the new ID with Appwrite and Play before signing. Store KEYSTORE_PATH, STORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD in private CI, provision the upload keystore only on the runner and back it up securely.
- Approve privacy and terms drafts in Profile settings. Add the operator, contact, retention periods, reporting, deletion process, age policy and hosted URLs after legal review.
- Provision staging and back up data. Follow migrations/attendance.md. No migration has run.
- Configure verified recovery and email links, approve account erasure and username conflict handling. These flows still require implementation. Configure push credentials and crash reporting with privacy review. Neither service is active.
- Follow functions/social/README.md for staging. Verify score sync, chat and two-way blocks before enabling. Test on two phones with separate accounts, including failed uploads, edits, cancellation, offline restart and the final place.

## Earlier checklist
# Owner tasks required before Outsy can be sold or publicly released

These items require access or decisions that must remain with the owner. No production data, permissions, or secrets were changed by the release/v1 work.

## Appwrite console / staging project
- [ ] Create or confirm a dedicated **staging** Appwrite project; do not point test builds at production data.
- [ ] Confirm the staging database/table IDs, indexes, row-level permissions, storage bucket rules, and function deployment settings.
- [ ] Deploy and configure the social function only in staging. Supply its database ID through Appwrite Function environment variables; never place an API key in Android or Git.
- [ ] Verify Appwrite email/password, email verification, password recovery, session expiry, account deletion, and allowed Android platform/package ID.
- [ ] Approve and rehearse migration scripts in staging before any production migration. The repository must contain scripts and rollback notes first.
- [ ] Confirm the live app has no legacy Supabase runtime dependency before disabling/removing Supabase resources.

## Signing / Play Console
- [ ] Create and securely back up the Play upload keystore. Keep it outside the repository and provide credentials only through protected CI secrets.
- [ ] Configure protected GitHub Actions secrets for signing after key creation; never send passwords in chat.
- [ ] Confirm final application ID, Play developer account, store listing ownership, support email, and release track.
- [ ] Configure Play App Signing and upload the AAB for internal testing before production rollout.

## Legal / privacy / operations
- [ ] Supply reviewed privacy policy, terms, community guidelines, support contact, retention schedule, and account/data deletion web URLs.
- [ ] Confirm legal basis, consent wording, and retention for precise location, profile visibility, photos, chat, reports, and notifications in Pakistan and any target markets.
- [ ] Decide who reviews reports, handles urgent safety complaints, responds to account deletion requests, and moderates abusive hosts/events.
- [ ] Set up crash reporting and analytics projects, data access, retention, and consent configuration.
- [ ] Arrange backups, restore drills, incident response, and a named operational owner.

## Real-world QA access
- [ ] Provide two separate staging test accounts (never share passwords in chat); test registration, verification, login, create/edit/cancel, request/approve/decline/leave, chat, block/report, and account deletion on two devices.
- [ ] Test GPS on a physical Android phone with location enabled and both approximate/precise permission paths; test typed city/area/place and deny-permission fallback.
- [ ] Confirm image rights and retain license/source records for every bundled commercial-use asset.
- [ ] Test low bandwidth, offline recovery, small screens, dark mode, app restart, and Android back navigation.
