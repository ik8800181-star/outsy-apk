package pk.outsy.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.data.remote.Friend
import pk.outsy.app.data.remote.FriendService
import pk.outsy.app.data.remote.FriendSnapshot
import pk.outsy.app.ui.components.UserAvatar
import pk.outsy.app.ui.viewmodel.OutsyUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun FriendsScreen(state: OutsyUiState, onBack: () -> Unit, openActivity: (String) -> Unit,
    toggleSave: (String) -> Unit, block: (String, String) -> Unit) {
    val demo = state.session.isDemoSession
    val owner = state.session.currentUserId
    var actor by rememberSaveable(owner, demo) { mutableStateOf(owner) }
    val me = if (demo) actor else owner
    key(me, demo) {
        FriendDirectory(state, me, onBack, openActivity, toggleSave, block) { actor = it }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FriendDirectory(state: OutsyUiState, me: String, onBack: () -> Unit,
    openActivity: (String) -> Unit, toggleSave: (String) -> Unit, block: (String, String) -> Unit,
    switch: (String) -> Unit) {
    val context = LocalContext.current
    val demo = state.session.isDemoSession
    val api = remember { FriendService(context, demo, me) }
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<FriendSnapshot?>(null) }
    var selected by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf("People") }
    var confirm by remember { mutableStateOf<Friend?>(null) }
    var reset by remember { mutableStateOf(false) }

    fun load(action: String = "list", id: String = "", body: String = "") {
        if (busy) return
        busy = true
        error = false
        scope.launch {
            try {
                val result = api.call(action, id, body)
                data = result
                selected = if (action in setOf("send", "chat")) id else ""
                if (action == "send") draft = ""
                if (action == "accept") { tab = "Friends"; query = "" }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                error = true
                if (action == "chat" && selected.isEmpty()) {
                    selected = ""
                    data = null
                    draft = ""
                }
            } finally { busy = false }
        }
    }
    LaunchedEffect(me) { load() }
    LaunchedEffect(selected) {
        val peer = selected
        while (peer.isNotBlank() && selected == peer) {
            kotlinx.coroutines.delay(12000)
            if (!busy && selected == peer) load("chat", peer)
        }
    }
    val people = data?.people.orEmpty().filter { it.id !in state.blockedUserIds }
    val self = people.find { it.id == me }
    val others = people.filter { it.id != me }
    val friend = others.find { it.id == selected && it.relation == "friends" }
    val friends = others.filter { it.relation == "friends" }
    val requests = others.count { it.relation == "incoming" }
    val events = state.visibleActivities.filter { activity ->
        !activity.isCancelled && !pk.outsy.app.domain.recommendation.FreeTimePlans.past(activity) && friends.any { it.id == activity.hostId }
    }.sortedByDescending { it.createdAtEpochMs }
    fun back() {
        if (selected.isBlank()) onBack()
        else if (!busy) { selected = ""; draft = "" }
    }
    BackHandler(enabled = selected.isNotBlank()) { back() }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { back() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
            }
            Text(friend?.name ?: "Friends", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton(enabled = !busy, onClick = { if (friend != null) load("chat", friend.id) else load() }) {
                Text("Refresh")
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error) Text("Couldn’t confirm that change. Refresh before trying again.", color = MaterialTheme.colorScheme.error)
        if (friend != null) {
            Text(if (demo) "Demo chat · On this phone only" else "Friends only · Refresh for replies",
                style = MaterialTheme.typography.labelMedium)
            if (!demo) TextButton(onClick = { block(friend.id, friend.name); selected = ""; draft = "" }, enabled = !busy) {
                Text("Block user")
            }
            val messages = data?.messages.orEmpty()
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                if (messages.isEmpty()) item { Text("No messages yet. Ask when they’re free for a game.") }
                items(messages.asReversed()) { note ->
                    val mine = note.author == me
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Surface(shape = MaterialTheme.shapes.large,
                            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                            Text(note.text, Modifier.widthIn(max = 260.dp).padding(12.dp))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(draft, { if (it.length <= 500) draft = it }, Modifier.weight(1f).testTag("message"),
                    label = { Text("Message") }, supportingText = { Text("${draft.length}/500") }, maxLines = 3, enabled = !busy)
                Button(enabled = !busy && draft.isNotBlank(), onClick = { load("send", friend.id, draft.trim()) }) {
                    Text("Send")
                }
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().testTag("friends_list"), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)) {
            if (demo) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Local demo · Switch perspective", style = MaterialTheme.typography.titleSmall)
                        Text("Try both sides of a conversation on this phone.",
                            style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DemoSeedData.demoProfiles.filter { it.id !in state.blockedUserIds }.forEach { person ->
                                FilterChip(selected = person.id == me, onClick = { switch(person.id) },
                                    enabled = !busy, label = { Text(person.name.substringBefore(" ")) },
                                    modifier = Modifier.testTag("as_" + person.id))
                            }
                        }
                    }
                }
            }
            if (self != null) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("@${self.username}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text("${self.points} points", style = MaterialTheme.typography.titleMedium)
                }
                Text("Anyone who finds your public profile can see your score. Your checklist stays private.",
                    style = MaterialTheme.typography.bodySmall)
                if (!demo) OutlinedButton(onClick = { load("sync") }, enabled = !busy) {
                    Text("Add today’s completed tasks to public score")
                }
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("People", "Friends", "Activity").forEach { label ->
                        FilterChip(selected = tab == label, onClick = { tab = label; query = "" },
                            label = { Text(if (label == "Friends" && requests > 0) "Friends ($requests)" else label) })
                    }
                }
            }
            if (tab == "Activity") {
                if (events.isEmpty()) item { Text("When friends host activities, you’ll see their listings here.") }
                items(events, key = { "event-" + it.id }) { event ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            androidx.compose.foundation.Image(
                                androidx.compose.ui.res.painterResource(pk.outsy.app.ui.components.drawableForCategory(event.category)),
                                event.category.displayName, Modifier.size(48.dp))
                            Text(event.hostName + if (demo) " · Sample event" else " · Hosted", style = MaterialTheme.typography.labelLarge)
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text("${event.date} · ${event.time} · ${event.city}")
                            if (me == state.session.currentUserId) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { openActivity(event.id) }) { Text("View activity") }
                                    TextButton(onClick = { toggleSave(event.id) }) {
                                        Text(if (event.id in state.savedActivityIds) "Unsave" else "Save")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("friend_search"),
                        label = { Text("Name or @username") }, singleLine = true)
                }
                val needle = query.trim().removePrefix("@")
                val results = others.filter { person ->
                    (tab == "People" || person.relation != "none") &&
                        (person.name.contains(needle, true) || person.username.contains(needle, true))
                }.sortedWith(compareByDescending<Friend> { it.relation == "incoming" }.thenByDescending { it.points })
                if (results.isEmpty() && data != null) item {
                    Text(if (query.isBlank() && tab == "Friends") "Find someone in People to send a request." else "No matching profiles.")
                }
                items(results, key = { "person-" + it.id }) { p ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UserAvatar(name = p.name, avatarUrl = state.allProfiles.firstOrNull { it.id == p.id && it.profilePublic }?.avatarUrl, size = 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                                    Text("@" + p.username, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${p.points} pts", style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.testTag("score_" + p.id))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (p.relation) {
                                    "incoming" -> {
                                        Button({ load("accept", p.id) }, enabled = !busy, modifier = Modifier.testTag("accept_" + p.id)) { Text("Accept") }
                                        TextButton({ load("remove", p.id) }, enabled = !busy) { Text("Decline") }
                                    }
                                    "sent" -> OutlinedButton({ load("remove", p.id) }, enabled = !busy) { Text("Cancel request") }
                                    "friends" -> {
                                        Button({ load("chat", p.id) }, enabled = !busy, modifier = Modifier.testTag("chat_" + p.id)) { Text("Message") }
                                        TextButton({ confirm = p }, enabled = !busy) { Text("Remove friend") }
                                    }
                                    "none" -> Button({ load("request", p.id) }, enabled = !busy, modifier = Modifier.testTag("add_" + p.id)) { Text("Add friend") }
                                }
                            }
                        }
                    }
                }
            }
            if (demo) item { TextButton({ reset = true }, enabled = !busy) { Text("Clear demo friends and chats") } }
        }
    }
    if (confirm != null || reset) AlertDialog(
        onDismissRequest = { confirm = null; reset = false },
        title = { Text(if (reset) "Clear local demo conversations?" else "Remove ${confirm?.name}?") },
        text = { Text(if (reset) "Requests and friendships in the demo will also be cleared. Your points stay." else "The conversation will disappear for both people.") },
        confirmButton = { TextButton({
            if (reset) load("reset") else confirm?.let { load("remove", it.id) }
            confirm = null
            reset = false
        }) { Text(if (reset) "Clear demo" else "Remove") } },
        dismissButton = { TextButton({ confirm = null; reset = false }) { Text("Cancel") } }
    )
}
