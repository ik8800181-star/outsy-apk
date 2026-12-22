# Friends and public score pilot

**Status** — Staging code only. The standard APK runs the two-person demo locally. No production migration, live messaging or public score publication is included in that build.

## Staging setup

- Use an isolated Appwrite project and synthetic accounts. Reuse the current profiles, public_profiles and activities schemas. Verify that IDs match the authenticated users, only owners can edit their own profiles, blockedUsersJson is readable by the server, and profilePublic matches the user's actual choice. Check that account registration prevents impersonating another user's public record.
- Add an empty outsy_social table to the staging database. Deny all client table and row grants. Required string columns are kind (16), actor (36), target (36), value (500). Index (kind, actor), (kind, target) and the message ordering query if needed. No client should be able to read or write these rows directly.
- Use a Node 22 Appwrite Function with ID outsy-social and entry point main.mjs. The code uses Node built-ins. Disable execution logging and restrict execution to authenticated users. Supply OUTSY_DATABASE_ID. Use the platform's dynamic row read/write credentials only in the function. Verify the function receives the endpoint, project ID, user JWT and user ID. A missing or mismatched identity fails closed. Keep secrets out of builds and logs.
- Run `node --test functions/social/social.test.mjs`. Only after provisioning, connect a separate staging build using the existing Android project configuration and `./gradlew :app:assembleDebug -PoutsySocial=true`. Never enable this switch against production for a classroom demonstration.

## Access and points

Public-profile users in the pilot can see each other's name, handle and score before friendship. Both directions of blocking and private profiles are excluded. No emails, task history or locations are exposed by this API. Only the recipient can accept. Chat requires a current accepted pair and returns the most recent 50 messages. Replies appear on refresh. Removal makes the previous thread inaccessible. Old messages and approval rows remain on the server until an approved deletion policy is implemented.

Users can submit today's self-reported task IDs from Friends. Only the signed-in user's server date in Asia/Karachi counts. Fixed values and one unique credit per user/day/task prevent client-chosen amounts and duplicate submissions. The public total only counts credits submitted to that server. Local history is separate. No sensor or third party verifies exercise. Never attach financial rewards to these points.

## Before release

Test with separate devices and real staging credentials, including concurrent requests, reversed blocks, withdrawal, private profiles, rate limits, expired sessions, reconnecting, long messages and deletion. The directory is bounded to 100 profiles and scans fewer than 5,000 credit rows. Larger sets fail closed. Replace the scan with indexed totals before scaling. Add abuse reporting in chat, rate limits, appropriate consent, retention and erasure, idempotent message retries, and transaction-level checks for concurrent block/removal. Test the API endpoint and permissions independently. The in-memory tests do not exercise Appwrite's hosted runtime or verify its configuration.
