package com.example.birthdayreminder.ui.components

import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.birthdayreminder.data.AvatarStorage
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.Category
import com.example.birthdayreminder.data.PersonReminderConfig
import com.example.birthdayreminder.data.ReminderSchedule
import com.example.birthdayreminder.notifications.NotificationSound
import com.example.birthdayreminder.utils.DateUtils
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonEditorSheet(
    initialBirthday: Birthday?,
    categories: List<Category>,
    defaultSchedule: ReminderSchedule,
    onSave: (Birthday) -> Unit,
    onDelete: ((Birthday) -> Unit)?,
    onSaveCategory: (Category) -> Unit,
    onDismiss: () -> Unit,
    initialDate: LocalDate = LocalDate.now().minusYears(25)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val personId = remember(initialBirthday) {
        initialBirthday?.id ?: UUID.randomUUID().toString()
    }
    var name by remember(initialBirthday) { mutableStateOf(initialBirthday?.name ?: "") }
    var date by remember(initialBirthday, initialDate) {
        mutableStateOf(initialBirthday?.date ?: initialDate)
    }
    var gender by remember(initialBirthday) { mutableStateOf(initialBirthday?.gender ?: "") }
    var photoPath by remember(initialBirthday) { mutableStateOf(initialBirthday?.photoPath) }
    var selectedCategoryIds by remember(initialBirthday) {
        mutableStateOf(initialBirthday?.categoryIds ?: emptySet())
    }

    var useDefaultSchedule by remember(initialBirthday) {
        mutableStateOf(initialBirthday?.reminderConfig?.useDefault ?: true)
    }
    var customEnabled by remember(initialBirthday) {
        mutableStateOf(initialBirthday?.reminderConfig?.enabled ?: true)
    }
    var customTime by remember(initialBirthday) {
        mutableStateOf(initialBirthday?.reminderConfig?.customTime ?: defaultSchedule.time)
    }
    var customDaysBefore by remember(initialBirthday) {
        mutableStateOf(initialBirthday?.reminderConfig?.customDaysBefore ?: defaultSchedule.daysBefore)
    }
    var customSoundId by remember(initialBirthday) {
        mutableStateOf(initialBirthday?.reminderConfig?.customSoundId)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = AvatarStorage.saveAvatarFromUri(context, personId, uri)
                if (savedPath != null) {
                    photoPath = savedPath
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialBirthday == null) "Add Birthday" else "Edit Birthday",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (initialBirthday != null && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Profile Circle (tap to add/change photo) + Name & Birth Date beside it
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoPath == null) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = "Add photo",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        } else {
                            AvatarView(
                                name = name.ifBlank { "?" },
                                photoPath = photoPath,
                                size = 84.dp
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = "Change photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    if (photoPath != null) {
                        TextButton(
                            onClick = { photoPath = null },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("Remove", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedCard(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Birth Date", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = DateUtils.formatDisplayDate(date),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Icon(
                                Icons.Default.CalendarToday,
                                contentDescription = "Pick date",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = gender,
                onValueChange = { gender = it },
                label = { Text("Gender / Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Categories Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Categories", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showNewCategoryDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = cat.id in selectedCategoryIds
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategoryIds = if (isSelected) {
                                    selectedCategoryIds - cat.id
                                } else {
                                    selectedCategoryIds + cat.id
                                }
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Personalized Reminder Schedule Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reminder Schedule", style = MaterialTheme.typography.titleMedium)
                    if (!useDefaultSchedule) {
                        TextButton(onClick = {
                            useDefaultSchedule = true
                            customEnabled = true
                            customTime = defaultSchedule.time
                            customDaysBefore = defaultSchedule.daysBefore
                            customSoundId = null
                        }) {
                            Icon(
                                Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore Default")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Use default schedule")
                        val defaultDaysText = defaultSchedule.daysBefore.sorted().joinToString(", ") {
                            when (it) {
                                0 -> "On day"
                                1 -> "1d before"
                                else -> "${it}d before"
                            }
                        }
                        Text(
                            text = String.format(
                                "%02d:%02d • %s • %s",
                                defaultSchedule.time.hour,
                                defaultSchedule.time.minute,
                                defaultDaysText,
                                NotificationSound.getDisplayName(context, defaultSchedule.soundId)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useDefaultSchedule,
                        onCheckedChange = { useDefaultSchedule = it }
                    )
                }

                if (!useDefaultSchedule) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Enable reminders for this person")
                                Switch(
                                    checked = customEnabled,
                                    onCheckedChange = { customEnabled = it }
                                )
                            }

                            if (customEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = String.format(
                                            "Time: %02d:%02d",
                                            customTime.hour,
                                            customTime.minute
                                        )
                                    )
                                    OutlinedButton(onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m -> customTime = LocalTime.of(h, m) },
                                            customTime.hour,
                                            customTime.minute,
                                            false
                                        ).show()
                                    }) {
                                        Text("Change Time")
                                    }
                                }

                                Text("Notify me:", style = MaterialTheme.typography.labelMedium)
                                val presetDays = listOf(0 to "On day", 1 to "1 day", 3 to "3 days", 7 to "1 week")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    presetDays.forEach { (days, label) ->
                                        val selected = days in customDaysBefore
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                val next = if (selected) customDaysBefore - days else customDaysBefore + days
                                                if (next.isNotEmpty()) customDaysBefore = next
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                val soundLabel = if (customSoundId == null) {
                                    "Default (${NotificationSound.getDisplayName(context, defaultSchedule.soundId)})"
                                } else {
                                    NotificationSound.getDisplayName(context, customSoundId)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Sound", style = MaterialTheme.typography.labelMedium)
                                        Text(soundLabel, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    OutlinedButton(onClick = { showSoundPicker = true }) {
                                        Text("Choose")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save / Cancel Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isNotEmpty()) {
                            val reminderConfig = if (useDefaultSchedule) {
                                PersonReminderConfig(useDefault = true)
                            } else {
                                PersonReminderConfig(
                                    useDefault = false,
                                    enabled = customEnabled,
                                    customTime = customTime,
                                    customDaysBefore = customDaysBefore,
                                    customSoundId = customSoundId
                                )
                            }
                            onSave(
                                Birthday(
                                    id = personId,
                                    name = trimmedName,
                                    date = date,
                                    gender = gender.trim().ifBlank { null },
                                    photoPath = photoPath,
                                    categoryIds = selectedCategoryIds,
                                    reminderConfig = reminderConfig,
                                    originalLine = initialBirthday?.originalLine ?: ""
                                )
                            )
                        }
                    },
                    enabled = name.trim().isNotEmpty()
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showSoundPicker) {
        SoundPickerDialog(
            selectedSoundId = customSoundId,
            allowDefaultOption = true,
            defaultSoundLabel = NotificationSound.getDisplayName(context, defaultSchedule.soundId),
            onSelect = {
                customSoundId = it
                showSoundPicker = false
            },
            onDismiss = { showSoundPicker = false }
        )
    }

    if (showNewCategoryDialog) {
        CategoryEditDialog(
            initial = null,
            onSave = { catName, colorHex ->
                val newCat = Category(
                    id = "cat_${UUID.randomUUID()}",
                    name = catName,
                    colorHex = colorHex
                )
                onSaveCategory(newCat)
                selectedCategoryIds = selectedCategoryIds + newCat.id
                showNewCategoryDialog = false
            },
            onDismiss = { showNewCategoryDialog = false }
        )
    }

    if (showDeleteConfirm && initialBirthday != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${initialBirthday.name}?") },
            text = { Text("This will permanently remove this birthday and any custom reminder settings.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialBirthday)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
