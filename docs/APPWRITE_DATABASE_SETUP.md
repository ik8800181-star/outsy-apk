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

If the Console presents different scope names, use the equivalent read/write scopes for Tables and Columns. Do not use this key in the Android app.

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
- `activities`
- `friendships`
- `join_requests`
- `notifications`
- `activity_members`
- `saved_activities`
- `reports`
- `feedback`
- `blocked_users`
- `skill_assessments`
- `quest_progress`
- `quest_submissions`
- `team_missions`
- `team_mission_contributions`

All new columns are initially optional to avoid blocking migration while we verify the existing Kotlin data models. New tables are created with row security enabled and no public permissions. This is intentionally restrictive; the app will need carefully scoped per-user permissions before normal users can read or write rows.

The script is a schema bootstrap, not the completed Supabase-to-Appwrite migration. Authentication, repository CRUD, file uploads, realtime, data mapping, indexes, and permission rules still need implementation and testing.
