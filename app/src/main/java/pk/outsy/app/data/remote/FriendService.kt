package pk.outsy.app.data.remote

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import pk.outsy.app.BuildConfig
import pk.outsy.app.data.local.CoachHistory
import pk.outsy.app.data.local.DemoSeedData
import io.appwrite.services.Functions
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.demoFriends by preferencesDataStore(name = "outsy_demo_friends")

data class Friend(val id: String, val name: String, val username: String, val points: Int, val relation: String)
data class Note(val author: String, val text: String)
data class FriendSnapshot(val people: List<Friend>, val messages: List<Note> = emptyList())

class FriendService(context: Context, private val demo: Boolean, private val me: String) {
    private val app = context.applicationContext

    suspend fun call(action: String, peer: String = "", body: String = ""): FriendSnapshot {
        if (demo) return sample(action, peer, body)
        check(BuildConfig.OUTSY_SOCIAL && AppwriteClientProvider.isInitialized())
        val payload = JSONObject().put("action", action).put("peer", peer).put("text", body)
        if (action == "sync") {
            val day = CoachHistory.today()
            val progress = CoachHistory(app, me, false).progress.first()
            payload.put("day", day).put("tasks", JSONArray(CoachHistory.completedOn(progress.records, day).toList()))
        }
        val result = Functions(AppwriteClientProvider.client).createExecution(
            functionId = "outsy-social", body = payload.toString(), async = false
        )
        check(result.responseStatusCode == 200L)
        val data = JSONObject(result.responseBody)
        check(data.getString("me") == me)
        val people = data.getJSONArray("people")
        return FriendSnapshot(List(people.length()) {
            val person = people.getJSONObject(it)
            Friend(person.getString("id"), person.getString("name"), person.getString("username"),
                person.getInt("points"), person.getString("relation"))
        }, notes(data.getJSONArray("messages")))
    }

    private fun notes(array: JSONArray) = List(array.length()) {
        val item = array.getJSONObject(it)
        Note(item.getString("author"), item.getString("text"))
    }

    // A local two-sided rehearsal. Only the demo directory can ever select an identity.
    private suspend fun sample(action: String, peer: String, body: String): FriendSnapshot {
        val profiles = DemoSeedData.demoProfiles
        require(profiles.any { it.id == me })
        if (peer.isNotEmpty()) require(peer != me && profiles.any { it.id == peer })
        val store = app.demoFriends
        val key = stringPreferencesKey("pairs")
        val record = if (action == "list" || action == "chat") store.data.first() else store.edit { prefs ->
            val pairs = JSONObject(prefs[key] ?: "{}")
            if (action == "reset") {
                prefs.remove(key)
                return@edit
            }
            require(peer.isNotEmpty())
            val id = pair(peer)
            val entry = pairs.optJSONObject(id) ?: JSONObject()
            val relation = relation(entry)
            when (action) {
                "request" -> {
                    check(relation == "none")
                    entry.put("from", me)
                }
                "accept" -> {
                    check(relation == "incoming")
                    entry.put("accepted", true)
                }
                "remove" -> pairs.remove(id)
                "send" -> {
                    check(relation == "friends" && body.isNotBlank() && body.length <= 500)
                    val messages = entry.optJSONArray("messages") ?: JSONArray()
                    messages.put(JSONObject().put("author", me).put("text", body))
                    while (messages.length() > 50) messages.remove(0)
                    entry.put("messages", messages)
                }
                else -> error("Unsupported action")
            }
            if (action != "remove") pairs.put(id, entry)
            prefs[key] = pairs.toString()
        }
        val pairs = JSONObject(record[key] ?: "{}")
        val people = profiles.map { p ->
            val score = CoachHistory(app, p.id, true).progress.first().total
            Friend(p.id, p.name, p.username, score, if (p.id == me) "me" else relation(pairs.optJSONObject(pair(p.id))))
        }
        val messages = if (action in setOf("chat", "send")) {
            val entry = pairs.getJSONObject(pair(peer))
            check(relation(entry) == "friends")
            notes(entry.optJSONArray("messages") ?: JSONArray())
        } else emptyList()
        return FriendSnapshot(people, messages)
    }

    private fun pair(peer: String) = listOf(me, peer).sorted().joinToString("|")

    private fun relation(pair: JSONObject?): String = when {
        pair == null || !pair.has("from") -> "none"
        pair.optBoolean("accepted") -> "friends"
        pair.optString("from") == me -> "sent"
        else -> "incoming"
    }
}
