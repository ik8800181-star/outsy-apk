package com.example.ui.screens

import android.net.Uri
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
import com.example.domain.model.ActivityCategory
import com.example.domain.model.EnergyLevel
import com.example.domain.model.OutsyActivity
import com.example.domain.model.SkillLevel
import com.example.ui.theme.OutsyCoral
import com.example.ui.theme.OutsyLime
import com.example.ui.theme.OutsyNavyDeep

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateActivityScreen(
    defaultCity: String,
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
        imageUri: Uri?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember(editingActivity) { mutableStateOf(editingActivity?.title ?: "") }
    var selectedCategory by remember(editingActivity) {
        mutableStateOf(editingActivity?.category ?: ActivityCategory.CRICKET)
    }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var description by remember(editingActivity) { mutableStateOf(editingActivity?.description ?: "") }
    var date by remember(editingActivity) { mutableStateOf(editingActivity?.date ?: "Today") }
    var time by remember(editingActivity) { mutableStateOf(editingActivity?.time ?: "5:30 PM") }
    var city by remember(editingActivity, defaultCity) {
        mutableStateOf(editingActivity?.city ?: defaultCity)
    }
    var venue by remember(editingActivity) { mutableStateOf(editingActivity?.venue ?: "") }
    var maxParticipantsText by remember(editingActivity) {
        mutableStateOf((editingActivity?.maxParticipants ?: 8).toString())
    }
    var skillLevel by remember(editingActivity) {
        mutableStateOf(editingActivity?.skillLevel ?: SkillLevel.ALL_LEVELS)
    }
    var budgetText by remember(editingActivity) {
        mutableStateOf((editingActivity?.estimatedCostPkr ?: 0).toString())
    }
    var durationMinutes by remember(editingActivity) {
        mutableStateOf(editingActivity?.durationMinutes ?: 90)
    }
    var energyLevel by remember(editingActivity) {
        mutableStateOf(editingActivity?.energyLevel ?: EnergyLevel.MEDIUM)
    }
    var isOutdoor by remember(editingActivity) { mutableStateOf(editingActivity?.isOutdoor ?: true) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    LazyColumn(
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
                        text = "Bring people together around a real-world experience.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                if (pickedImageUri != null) {
                    AsyncImage(
                        model = pickedImageUri,
                        contentDescription = "Selected activity cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Add optional activity photo",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add Optional Activity Photo",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Uses secure Android Photo Picker",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Activity Name *") },
                placeholder = { Text("e.g., Sunset Badminton at Model Town Park") },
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
                    value = "${selectedCategory.displayName} (${selectedCategory.group.label})",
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
                            text = { Text("${cat.displayName} — ${cat.group.label}") },
                            onClick = {
                                selectedCategory = cat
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
                Text("Date & Time *", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Today", "Tomorrow", "Friday", "Saturday", "Sunday").forEach { preset ->
                        FilterChip(
                            selected = date == preset,
                            onClick = { date = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; validationError = null },
                    label = { Text("City *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_city_input")
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it; validationError = null },
                    label = { Text("Venue / Spot *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("create_venue_input")
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = maxParticipantsText,
                    onValueChange = { maxParticipantsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Max Participants") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Est. Cost (PKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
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
                    listOf(60 to "1h", 90 to "1.5h", 120 to "2h", 180 to "3h").forEach { (mins, label) ->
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
                            text = "Toggle whether this takes place outdoors or indoors",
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

        item {
            Button(
                onClick = {
                    val maxP = maxParticipantsText.toIntOrNull() ?: 8
                    val cost = budgetText.toIntOrNull() ?: 0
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
                        description,
                        date.ifBlank { "Today" },
                        time.ifBlank { "5:30 PM" },
                        city,
                        venue,
                        maxP,
                        skillLevel,
                        cost,
                        durationMinutes,
                        energyLevel,
                        isOutdoor,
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
                    .height(54.dp)
                    .testTag("create_publish_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (editingActivity == null) "Publish Activity" else "Save Changes",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}
