package pk.outsy.app.ui.screens

import android.net.Uri
import androidx.compose.ui.graphics.Color
import pk.outsy.app.domain.recommendation.FreeTimePlans
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.heightIn
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.domain.model.SkillLevel
import pk.outsy.app.ui.theme.OutsyCoral
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavyDeep

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateActivityScreen(
    defaultCity: String,
    publishing: Boolean = false,
    editingActivity: OutsyActivity? = null,
    onBack: (() -> Unit)? = null,
    onPublish: (
        existingId: String?,
        title: String,
        category: ActivityCategory,
        description: String,
        date: String,
        time: String,
        city: String,
        venue: String,
        maxParticipants: Int,
        skillLevel: SkillLevel,
        estimatedCostPkr: Int,
        durationMinutes: Int,
        energyLevel: EnergyLevel,
        isOutdoor: Boolean,
        soloFriendly: Boolean,
        imageUri: Uri?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val zone = java.util.TimeZone.getTimeZone("Asia/Karachi")
    fun calendar() = java.util.Calendar.getInstance(zone)
    var title by rememberSaveable(editingActivity?.id) { mutableStateOf(editingActivity?.title ?: "") }
    var selectedCategory by rememberSaveable(editingActivity?.id) {
        mutableStateOf(editingActivity?.category ?: ActivityCategory.CRICKET)
    }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var description by rememberSaveable(editingActivity?.id) { mutableStateOf(editingActivity?.description?.removePrefix("[Host approval] ") ?: "") }
    var date by rememberSaveable(editingActivity?.id) { mutableStateOf(editingActivity?.let { FreeTimePlans.eventDay(it) } ?: FreeTimePlans.day()) }
    var time by rememberSaveable(editingActivity?.id) { mutableStateOf(editingActivity?.time ?: "") }
    var city by rememberSaveable(editingActivity?.id, defaultCity) {
        mutableStateOf(editingActivity?.city ?: defaultCity)
    }
    var venue by rememberSaveable(editingActivity?.id) { mutableStateOf(editingActivity?.venue ?: "") }
    var maxParticipantsText by rememberSaveable(editingActivity?.id) {
        mutableStateOf((editingActivity?.maxParticipants ?: 8).toString())
    }
    var skillLevel by rememberSaveable(editingActivity?.id) {
        mutableStateOf(editingActivity?.skillLevel ?: SkillLevel.ALL_LEVELS)
    }
    var budgetText by rememberSaveable(editingActivity?.id) {
        mutableStateOf((editingActivity?.estimatedCostPkr ?: 0).toString())
    }
    var durationMinutes by rememberSaveable(editingActivity?.id) {
        mutableStateOf(editingActivity?.durationMinutes ?: 90)
    }
    var energyLevel by rememberSaveable(editingActivity?.id) {
        mutableStateOf(editingActivity?.energyLevel ?: EnergyLevel.MEDIUM)
    }
    var isOutdoor by rememberSaveable(editingActivity?.id) { mutableStateOf(editingActivity?.isOutdoor ?: true) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    var offered by rememberSaveable { mutableStateOf("") }
    var needed by rememberSaveable { mutableStateOf("") }
    var step by rememberSaveable { mutableStateOf(1) }
    var chosen by rememberSaveable { mutableStateOf(editingActivity != null) }
    var solo by rememberSaveable { mutableStateOf(editingActivity?.isSoloFriendly ?: false) }
    var approval by rememberSaveable { mutableStateOf(editingActivity?.description?.startsWith("[Host approval] ") == true) }
    val scroll = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(step) { scroll.scrollToItem(0) }
    androidx.activity.compose.BackHandler(enabled = step > 1) { step-- }
    LazyColumn(state = scroll,
        modifier = modifier
            .testTag("create_list")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Column {
                    Text(
                        text = if (editingActivity == null) "Host an Activity" else "Edit Activity",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Choose a public meeting point and tell people what to bring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (step == 3 && editingActivity == null) item {
            Text("Hosting checklist", style = MaterialTheme.typography.titleMedium)
            Text("1. Share the listing after publishing.\n2. Check Manage activity for requests and the roster.\n3. Confirm the venue before you leave.")
        }
        item { Text("Step $step of 3 · " + listOf("What & when","Place & photo","Capacity & joining")[step-1], style = MaterialTheme.typography.titleLarge) }
        if (step == 1) {
        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Activity Name *") },
                placeholder = { Text("e.g., Evening cricket practice") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_title_input")
            )
        }

        item {
            ExposedDropdownMenuBox(
                expanded = categoryMenuExpanded,
                onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded }
            ) {
                OutlinedTextField(
                    value = if (!chosen) "Choose category" else "${selectedCategory.displayName} (${selectedCategory.group.label})",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category *") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false }
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            leadingIcon = { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(pk.outsy.app.ui.components.drawableForCategory(cat)), null, Modifier.size(32.dp)) },
                            text = { Text(cat.displayName) },
                            onClick = {
                                chosen = true; selectedCategory = cat
                                categoryMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; validationError = null },
                label = { Text("Description *") },
                placeholder = { Text("What should participants bring, expect, and look forward to?") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_description_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Date and time · Pakistan time", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Today", "Tomorrow").forEachIndexed { i, label ->
                        FilterChip(selected = date == FreeTimePlans.day(i),
                            onClick = { date = FreeTimePlans.day(i); validationError = null },
                            label = { Text(label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(onClick = {
                        val c = calendar()
                        FreeTimePlans.start(date, "12:00")?.let { c.timeInMillis = it }
                        android.app.DatePickerDialog(context, { _, year, month, day ->
                            date = java.lang.String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                            validationError = null
                        }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show()
                    }) { Text(date) }
                    androidx.compose.material3.OutlinedButton(onClick = {
                        val c = calendar()
                        FreeTimePlans.start(FreeTimePlans.day(), time)?.let { c.timeInMillis = it }
                        android.app.TimePickerDialog(context, { _, h, m ->
                            time = java.lang.String.format(java.util.Locale.US, "%d:%02d %s", (h+11)%12+1, m, if (h < 12) "AM" else "PM")
                            validationError = null
                        }, c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE), false).show()
                    }) { Text(time.ifBlank { "Choose time" }) }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Skill Level", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkillLevel.entries.forEach { level ->
                        FilterChip(
                            selected = skillLevel == level,
                            onClick = { skillLevel = level },
                            label = { Text(level.label) }
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Duration & Energy", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "1h", 90 to "1.5h", 120 to "2h", 180 to "3h").forEach { (mins, label) ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                    EnergyLevel.entries.forEach { energy ->
                        FilterChip(
                            selected = energyLevel == energy,
                            onClick = { energyLevel = energy },
                            label = { Text("${energy.label} Energy") }
                        )
                    }
                }
            }
        }

        } else if (step == 2) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; validationError = null },
                    label = { Text("City *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_city_input")
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it; validationError = null },
                    label = { Text("Venue / Spot *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_venue_input")
                )
            }
        }

        // Photo Picker Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("create_pick_image_button"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(Modifier.fillMaxSize()) {
                    pk.outsy.app.ui.components.ActivityCoverImage(
                        imageUrl = pickedImageUri?.toString() ?: editingActivity?.imageUrl,
                        category = selectedCategory, contentDescription = selectedCategory.displayName + " cover",
                        modifier = Modifier.fillMaxSize(), artworkModifier = Modifier.padding(bottom = 26.dp)
                    )
                    Surface(Modifier.align(Alignment.BottomCenter).padding(6.dp), shape = RoundedCornerShape(14.dp),
                        color = OutsyNavyDeep) {
                        Text(if (pickedImageUri != null || editingActivity?.imageUrl != null) "Change photo" else "Add a photo · optional",
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Color.White,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (pickedImageUri != null) {
                androidx.compose.material3.TextButton(onClick = { pickedImageUri = null }) { Text("Undo photo selection") }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isOutdoor) "Outdoor Activity" else "Indoor Activity",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Choose where people will meet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isOutdoor,
                        onCheckedChange = { isOutdoor = it }
                    )
                }
            }
        }

        } else {
        if (editingActivity == null) item {
            OutlinedTextField(offered, { offered = it.take(100) }, label = { Text("Kit available · e.g. two bats") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(needed, { needed = it.take(100) }, label = { Text("Kit needed · e.g. tennis ball") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = maxParticipantsText,
                    onValueChange = { maxParticipantsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Capacity incl. host") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cost (PKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column {
                Text("Can someone come alone?")
                Switch(checked = solo, onCheckedChange = { solo = it })
                Text("Request host approval")
                Switch(checked = approval, onCheckedChange = { approval = it })
                Text("Approval is enforced by this app version. Older clients may still allow instant joining.")
                Text("$title · $date · $time\n$venue, $city · $durationMinutes min")
            }
        }
        }
        if (!validationError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OutsyCoral.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = OutsyCoral,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (step > 1) item { androidx.compose.material3.TextButton(onClick = { step--; validationError = null }) { Text("Previous") } }
        if (step < 3) item {
            Button(modifier = Modifier.fillMaxWidth(), onClick = {
                validationError = when {
                    step == 1 && (!chosen || title.isBlank() || description.isBlank()) -> "Choose a category and enter a name and description."
                    step == 1 && (FreeTimePlans.start(date,time) ?: 0L) <= System.currentTimeMillis() -> "Choose a future start."
                    step == 2 && (city.isBlank() || venue.isBlank()) -> "Enter the city and venue."
                    else -> null
                }
                if (validationError == null) step++
            }) { Text("Continue") }
        } else {
        item {
            Button(
                enabled = !publishing,
                onClick = {
                    val maxP = maxParticipantsText.toIntOrNull() ?: 0
                    val cost = budgetText.toIntOrNull() ?: -1
                    val start = FreeTimePlans.start(date, time)
                    if (start == null || start <= System.currentTimeMillis()) {
                        validationError = "Choose a future date and time."
                        return@Button
                    }
                    if (cost < 0) {
                        validationError = "Enter a cost in PKR. Use 0 for a free event."
                        return@Button
                    }
                    if (maxP < (editingActivity?.currentParticipants ?: 0)) {
                        validationError = "Capacity cannot be lower than the current attendance."
                        return@Button
                    }
                    if (title.isBlank() || description.isBlank() || city.isBlank() || venue.isBlank()) {
                        validationError = "Please fill in title, description, city, and venue."
                        return@Button
                    }
                    if (maxP < 2) {
                        validationError = "Maximum participants must be at least 2."
                        return@Button
                    }
                    onPublish(
                        editingActivity?.id,
                        title,
                        selectedCategory,
                        (if (approval) "[Host approval] " else "") + listOfNotNull(description.trim(),
                            offered.trim().takeIf { it.isNotEmpty() }?.let { "Kit available: $it" },
                            needed.trim().takeIf { it.isNotEmpty() }?.let { "Kit needed: $it" }).joinToString("\n"),
                        date,
                        time,
                        city,
                        venue,
                        maxP,
                        skillLevel,
                        cost,
                        durationMinutes,
                        energyLevel,
                        isOutdoor,
                        solo,
                        pickedImageUri
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OutsyLime,
                    contentColor = OutsyNavyDeep
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("create_publish_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (publishing) "Saving…" else if (editingActivity == null) "Publish activity" else "Save changes",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

