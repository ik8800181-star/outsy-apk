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
