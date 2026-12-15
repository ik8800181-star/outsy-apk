# Outsy Appwrite database bootstrap

This script creates the initial TablesDB schema for the existing Outsy Appwrite project. It is idempotent: rerunning it skips tables and columns that already exist. It does not delete data, modify existing columns, create users, or grant public permissions.

## Project configuration

- Endpoint: `https://sgp.cloud.appwrite.io/v1`
- Project ID: `6b1bf73000391fdad2db`
- Database ID: `6b1bff0100392814c7eb`

## 1. Create a server API key

In Appwrite Console, open **API keys → Create API key**. Give it only the scopes needed for this one-time schema setup:

- `tables.read`
- `tables.write`
- `columns.read`
- `columns.write`
- `buckets.read`
- `buckets.write`

If the Console presents different scope names, use the equivalent read/write scopes for Tables, Columns, and Storage buckets. Do not use this key in the Android app.

## 2. Run locally

Install Node.js 18 or newer. In a terminal:

```bash
mkdir outsy-appwrite-setup
cd outsy-appwrite-setup
npm init -y
npm install node-appwrite
```

Download the current `scripts/setup-appwrite.cjs` from the `migration/appwrite-backend` branch into this folder as `setup-appwrite.cjs`.

Create a local file named `.env`:

```dotenv
APPWRITE_ENDPOINT=https://sgp.cloud.appwrite.io/v1
APPWRITE_PROJECT_ID=6b1bf73000391fdad2db
APPWRITE_DATABASE_ID=6b1bff0100392814c7eb
APPWRITE_API_KEY=PASTE_YOUR_SERVER_API_KEY_HERE
```

Keep `.env` private. Do not upload it to GitHub, send it in chat, or put the API key in Android code.

Run:

```bash
node setup-appwrite.cjs
```

## Tables created

- `profiles` (existing table is preserved; missing columns are added)
- `public_profiles` (public-safe profile fields only)
- `activities`
- `friendships`
- `join_requests`
- `notifications`
- `outsy_activity_attendees`
- `saved_activities`
- `reports`
- `feedback`
- `blocked_users`
- `skill_assessments`
- `quest_progress`
- `quest_submissions`
- `team_missions`
- `team_mission_contributions`

All new columns are initially optional. The setup script enables row security and adds authenticated-user Create permission to the tables. It grants table-level Read only to `activities`, `outsy_activity_attendees`, `public_profiles`, `team_missions`, and `team_mission_contributions` for signed-in discovery and collaboration. Private saved items, blocked-user lists, and DayQuest progress are stored in owner-only `profiles` rows. Notification content and join-request details are row-scoped to their recipients. It also creates the `outsy-media` Storage bucket for user-uploaded images. Uploaded image files are readable publicly so they can render in activity cards; updates and deletes remain owner-scoped.

The script is a schema bootstrap and permission setup. The Android repository now uses Appwrite for the main activity and social data paths, plus Appwrite Storage and DayQuest profile state. Live account, permission, upload and multi-user flows still require end-to-end testing in the Appwrite project.
