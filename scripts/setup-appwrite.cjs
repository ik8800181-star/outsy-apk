/**
 * Outsy Appwrite TablesDB bootstrap.
 *
 * Safe to re-run: creates missing tables and columns, never deletes or overwrites data.
 * Run locally only. Never commit .env.server or expose APPWRITE_API_KEY.
 *
 * Requires Node.js 18+ and: npm install node-appwrite
 */
const fs = require("node:fs");
const path = require("node:path");
const { Client, TablesDB, Storage, Query, Permission, Role } = require("node-appwrite");

function loadEnvFile() {
  const file = path.resolve(process.cwd(), ".env.server");
  if (!fs.existsSync(file)) return;
  for (const raw of fs.readFileSync(file, "utf8").split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith("#")) continue;
    const index = line.indexOf("=");
    if (index < 1) continue;
    const key = line.slice(0, index).trim();
    const value = line.slice(index + 1).trim().replace(/^["']|["']$/g, "");
    if (!process.env[key]) process.env[key] = value;
  }
}
loadEnvFile();

const CONFIG = {
  endpoint: process.env.APPWRITE_ENDPOINT || "https://sgp.cloud.appwrite.io/v1",
  projectId: process.env.APPWRITE_PROJECT_ID || "6b1bf73000391fdad2db",
  databaseId: process.env.APPWRITE_DATABASE_ID || "6b1bff0100392814c7eb",
  apiKey: process.env.APPWRITE_API_KEY,
};

if (!CONFIG.apiKey) {
  console.error("Missing APPWRITE_API_KEY. Put it in a local .env.server file; never commit or share it.");
  process.exit(1);
}

const client = new Client()
  .setEndpoint(CONFIG.endpoint)
  .setProject(CONFIG.projectId)
  .setKey(CONFIG.apiKey);
const tablesDB = new TablesDB(client);
const storage = new Storage(client);

// All columns are optional initially to avoid blocking existing app data.
// Tighten required fields and permissions after the repository's data mapping is verified.
const schemas = {
  profiles: [
    ["userId", "varchar", 64], ["username", "varchar", 50],
    ["fullName", "varchar", 120], ["bio", "text"],
    ["avatarUrl", "url"], ["xp", "integer"], ["level", "integer"],
    ["createdAt", "datetime"], ["updatedAt", "datetime"],
    ["email", "varchar", 254], ["city", "varchar", 100],
    ["interestsJson", "text"], ["shareLocation", "boolean"],
    ["profilePublic", "boolean"], ["hostedCount", "integer"],
    ["joinedCount", "integer"], ["savedActivitiesJson", "text"],
    ["notificationsJson", "text"], ["blockedUsersJson", "text"],
    ["dayQuestStateJson", "text"],
  ],
  public_profiles: [
    ["userId", "varchar", 64], ["username", "varchar", 50],
    ["fullName", "varchar", 120], ["bio", "text"], ["avatarUrl", "url"],
    ["city", "varchar", 100], ["interestsJson", "text"],
    ["shareLocation", "boolean"], ["profilePublic", "boolean"],
    ["hostedCount", "integer"], ["joinedCount", "integer"], ["updatedAt", "datetime"],
  ],
  activities: [
    ["creatorId", "varchar", 64], ["title", "varchar", 160],
    ["description", "text"], ["category", "varchar", 60],
    ["locationName", "varchar", 180], ["latitude", "float"],
    ["longitude", "float"], ["startsAt", "datetime"],
    ["endsAt", "datetime"], ["maxParticipants", "integer"],
    ["participantCount", "integer"], ["budget", "float"],
    ["status", "varchar", 30], ["imageUrl", "url"],
    ["createdAt", "datetime"], ["updatedAt", "datetime"],
    ["activityDate", "varchar", 40], ["activityTime", "varchar", 40],
    ["venue", "varchar", 180], ["city", "varchar", 100],
    ["hostId", "varchar", 64], ["hostName", "varchar", 120],
    ["hostUsername", "varchar", 60], ["hostAvatarUrl", "url"],
    ["skillLevel", "varchar", 30], ["estimatedCostPkr", "integer"],
    ["durationMinutes", "integer"], ["energyLevel", "varchar", 20],
    ["isOutdoor", "boolean"], ["isSoloFriendly", "boolean"],
    ["isCancelled", "boolean"], ["isTrending", "boolean"], ["isPopular", "boolean"],
  ],
  friendships: [
    ["requesterId", "varchar", 64], ["recipientId", "varchar", 64],
    ["status", "varchar", 30], ["createdAt", "datetime"],
    ["updatedAt", "datetime"],
  ],
  join_requests: [
    ["activityId", "varchar", 64], ["requesterId", "varchar", 64],
    ["creatorId", "varchar", 64], ["status", "varchar", 30],
    ["message", "text"], ["createdAt", "datetime"],
    ["updatedAt", "datetime"],
    ["requesterName", "varchar", 120], ["requesterUsername", "varchar", 60],
    ["requesterAvatarUrl", "url"], ["activityTitle", "varchar", 160], ["requestIdsJson", "text"],
  ],
  notifications: [
    ["userId", "varchar", 64], ["type", "varchar", 60],
    ["title", "varchar", 160], ["body", "text"],
    ["relatedId", "varchar", 64], ["isRead", "boolean"],
    ["createdAt", "datetime"], ["message", "text"], ["activityId", "varchar", 64],
  ],
  outsy_activity_attendees: [
    ["activityId", "varchar", 64], ["userId", "varchar", 64],
    ["userName", "varchar", 120], ["username", "varchar", 60],
    ["avatarUrl", "url"], ["role", "varchar", 30], ["createdAt", "datetime"],
  ],
  saved_activities: [
    ["userId", "varchar", 64], ["activityId", "varchar", 64], ["createdAt", "datetime"],
  ],
  reports: [
    ["reporterId", "varchar", 64], ["targetType", "varchar", 40],
    ["targetId", "varchar", 64], ["reason", "varchar", 120],
    ["details", "text"], ["status", "varchar", 30], ["createdAt", "datetime"],
  ],
  feedback: [
    ["userId", "varchar", 64], ["rating", "integer"],
    ["message", "text"], ["createdAt", "datetime"],
  ],
  blocked_users: [
    ["ownerId", "varchar", 64], ["userId", "varchar", 64],
    ["userName", "varchar", 120], ["createdAt", "datetime"],
  ],
  skill_assessments: [
    ["userId", "varchar", 64], ["skillArea", "varchar", 80],
    ["score", "integer"], ["estimatedLevel", "varchar", 30],
    ["answersJson", "text"], ["completedAt", "datetime"],
  ],
  quest_progress: [
    ["userId", "varchar", 64], ["questId", "varchar", 100],
    ["skillArea", "varchar", 80], ["status", "varchar", 30],
    ["difficulty", "varchar", 30], ["score", "float"],
    ["attemptCount", "integer"], ["startedAt", "datetime"],
    ["completedAt", "datetime"], ["feedback", "text"],
  ],
  quest_submissions: [
    ["userId", "varchar", 64], ["questId", "varchar", 100],
    ["submissionType", "varchar", 40], ["textContent", "text"],
    ["evidenceFileId", "varchar", 64], ["evidenceUrl", "url"],
    ["answersJson", "text"], ["status", "varchar", 30],
    ["score", "float"], ["evaluationJson", "text"],
    ["submittedAt", "datetime"], ["evaluatedAt", "datetime"],
  ],
  team_missions: [
    ["creatorId", "varchar", 64], ["title", "varchar", 160],
    ["description", "text"], ["status", "varchar", 30],
    ["startsAt", "datetime"], ["endsAt", "datetime"],
    ["maxParticipants", "integer"], ["createdAt", "datetime"],
  ],
  team_mission_contributions: [
    ["missionId", "varchar", 64], ["userId", "varchar", 64],
    ["role", "varchar", 80], ["contribution", "text"],
    ["evidenceFileId", "varchar", 64], ["status", "varchar", 30],
    ["submittedAt", "datetime"],
  ],
};

const methodFor = {
  varchar: "createVarcharColumn",
  text: "createTextColumn",
  integer: "createIntegerColumn",
  float: "createFloatColumn",
  boolean: "createBooleanColumn",
  datetime: "createDatetimeColumn",
  url: "createUrlColumn",
};

async function listTables() {
  const response = await tablesDB.listTables({ databaseId: CONFIG.databaseId });
  return response.tables || [];
}
async function listColumns(tableId) {
  // Appwrite returns a limited page by default. Fetch every page so columns
  // beyond the first page are not mistaken for missing columns.
  const all = [];
  const pageSize = 100;
  for (let offset = 0; ; offset += pageSize) {
    const response = await tablesDB.listColumns({
      databaseId: CONFIG.databaseId,
      tableId,
      queries: [Query.limit(pageSize), Query.offset(offset)],
    });
    const page = response.columns || [];
    all.push(...page);
    if (page.length < pageSize) break;
  }
  return all;
}

function columnDefinition([key, type, size]) {
  const appwriteType = type === "float" ? "double" : type;
  const column = { key, type: appwriteType, required: false };
  if (type === "varchar") column.size = size;
  return column;
}

async function ensureTable(tableId, columns) {
  let existing = (await listTables()).find((item) => item.$id === tableId);
  if (!existing) {
    console.log("Creating table:", tableId);
    try {
      await tablesDB.createTable({
        databaseId: CONFIG.databaseId,
        tableId,
        name: tableId.replace(/_/g, " ").replace(/\b\w/g, (c) => c.toUpperCase()),
        columns: columns.map(columnDefinition),
        permissions: [],
        rowSecurity: true,
      });
      console.log("  Created with", columns.length, "columns.");
      return;
    } catch (error) {
      if (error.code !== 409 && !/already exists|requested ID/i.test(error.message || "")) {
        throw error;
      }
      console.log("  Appwrite reports this ID already exists; waiting for it to appear in the table list.");
      // Appwrite can briefly report an ID conflict before the table becomes
      // visible to listTables. Poll the database instead of immediately
      // querying a table that may not yet be available.
      for (let attempt = 0; attempt < 10; attempt++) {
        await new Promise((resolve) => setTimeout(resolve, 1500));
        existing = (await listTables()).find((item) => item.$id === tableId);
        if (existing) break;
      }
      if (!existing) {
        console.warn(
          "  WARNING: Appwrite has a conflicting hidden ID for '" + tableId +
          "'. Skipping this table safely and continuing; no data was deleted."
        );
        return;
      }
    }
  }

  console.log("Table already exists:", tableId, "- checking columns");
  const present = new Set((await listColumns(tableId)).map((column) => column.key));
  for (const definition of columns) {
    const [key, type, size] = definition;
    if (present.has(key)) {
      console.log("  Exists:", key);
      continue;
    }
    const method = methodFor[type];
    if (!method || typeof tablesDB[method] !== "function") {
      throw new Error("Unsupported column type/method: " + type + " / " + method);
    }
    const args = {
      databaseId: CONFIG.databaseId,
      tableId,
      key,
      required: false,
    };
    if (type === "varchar") args.size = size;
    console.log("  Adding column:", key, "(" + type + ")");
    try {
      await tablesDB[method](args);
    } catch (error) {
      if (error.code !== 409 && !/already exists|must be unique/i.test(error.message || "")) {
        throw error;
      }
      console.log("  Already exists in Appwrite; continuing:", key);
    }
  }
}

async function ensureMediaBucket() {
  const bucketId = "outsy-media";
  const buckets = await storage.listBuckets();
  if ((buckets.buckets || []).some((bucket) => bucket.$id === bucketId)) {
    console.log("Storage bucket already exists:", bucketId);
    return;
  }
  try {
    await storage.createBucket({
      bucketId,
      name: "Outsy Media",
      permissions: [Permission.create(Role.users())],
      fileSecurity: true,
      maximumFileSize: 10 * 1024 * 1024,
      allowedFileExtensions: ["jpg", "jpeg", "png", "webp"],
      stripMetadata: true,
      enabled: true,
    });
    console.log("Created private-upload media bucket:", bucketId);
  } catch (error) {
    if (error.code === 409 || /already exists|requested ID/i.test(error.message || "")) {
      console.warn("Storage bucket ID already exists but is not visible; image uploads may need Console inspection.");
      return;
    }
    throw error;
  }
}

async function main() {
  console.log("Outsy Appwrite schema setup");
  console.log("Project:", CONFIG.projectId);
  console.log("Database:", CONFIG.databaseId);
  const tables = await listTables();
  console.log("Existing tables:", tables.map((table) => table.$id).join(", ") || "(none)");
  for (const [tableId, columns] of Object.entries(schemas)) {
    await ensureTable(tableId, columns);
  }

  // Appwrite requires table-level Create permission before a signed-in client
  // can create rows with narrower per-row permissions. Preserve all existing
  // permissions and add only Create for authenticated users.
  const createPermission = Permission.create(Role.users());
  const visibleTables = await listTables();
  for (const tableId of Object.keys(schemas)) {
    const table = visibleTables.find((item) => item.$id === tableId);
    if (!table) continue; // A known hidden-ID conflict is safely skipped above.
    const existingPermissions = table.$permissions || table.permissions || [];
    const requiredPermissions = [createPermission];
    // Activities and attendee rows are discoverable to signed-in users;
    // private rows in all other tables remain accessible only by row grants.
    if (["activities", "outsy_activity_attendees", "team_missions", "team_mission_contributions", "public_profiles"].includes(tableId)) {
      requiredPermissions.push(Permission.read(Role.users()));
    }
    const mergedPermissions = [...new Set([...existingPermissions, ...requiredPermissions])];
    if (mergedPermissions.length === existingPermissions.length) continue;
    await tablesDB.updateTable({
      databaseId: CONFIG.databaseId,
      tableId,
      permissions: mergedPermissions,
      rowSecurity: true,
    });
    console.log("  Applied least-privilege table permissions:", tableId);
  }

  await ensureMediaBucket();

  console.log("\nSchema setup requests completed.");
  console.log("Note: new tables have row security enabled and no public permissions.");
  console.log("Next: verify columns in Console, then configure least-privilege user permissions.");
}
main().catch((error) => {
  console.error("\nSetup failed:", error.message || error);
  if (error.code === 401 || error.code === 403) {
    console.error("Check the API key and its scopes: tables.read, tables.write, columns.read, columns.write, buckets.read, buckets.write.");
  }
  process.exit(1);
});
