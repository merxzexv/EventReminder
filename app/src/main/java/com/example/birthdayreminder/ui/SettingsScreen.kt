package com.example.birthdayreminder.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.birthdayreminder.data.NotificationStyle
import com.example.birthdayreminder.notifications.AlarmReceiver
import com.example.birthdayreminder.notifications.NotificationHelper
import com.example.birthdayreminder.notifications.NotificationSound
import com.example.birthdayreminder.ui.components.CategoryManagerDialog
import com.example.birthdayreminder.ui.components.ImportFormatDialog
import com.example.birthdayreminder.ui.components.SoundPickerDialog
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: BirthdayViewModel) {
    val defaultSchedule by viewModel.defaultReminderSchedule.collectAsStateWithLifecycle()
    val nextTrigger by viewModel.nextScheduledTrigger.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()
    val accentColor by viewModel.accentColor.collectAsStateWithLifecycle()
    val compactCards by viewModel.compactCards.collectAsStateWithLifecycle()

    val birthdays by viewModel.birthdays.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showSoundPicker by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var pendingImportText by remember { mutableStateOf<String?>(null) }
    var showPasteImportDialog by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var testDaysBefore by remember { mutableStateOf(0) }

    var expandedSection by remember { mutableStateOf<String?>(null) }

    var hasExactAlarm by remember {
        mutableStateOf(AlarmReceiver.canScheduleExactAlarms(context))
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) AlarmReceiver.scheduleDailyAlarm(context)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (text.isBlank()) {
                    importFeedback = "Selected file is empty."
                } else {
                    pendingImportText = text
                }
            }.onFailure {
                importFeedback = "Failed to read file."
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportBackupJson().toByteArray())
                }
                importFeedback = "Backup saved to file."
            }.onFailure {
                importFeedback = "Failed to save backup file."
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportCsvText().toByteArray())
                }
                importFeedback = "CSV saved to file."
            }.onFailure {
                importFeedback = "Failed to save CSV file."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // 1. Default Reminder Schedule Folder
        SettingsFolder(
            title = "Default Reminder Schedule",
            icon = Icons.Default.Schedule,
            expanded = expandedSection == "schedule",
            onToggle = {
                expandedSection = if (expandedSection == "schedule") null else "schedule"
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable default reminders")
                Switch(
                    checked = defaultSchedule.enabled,
                    onCheckedChange = {
                        viewModel.updateDefaultReminderSchedule(defaultSchedule.copy(enabled = it))
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Reminder time", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = String.format(
                            "%02d:%02d",
                            defaultSchedule.time.hour,
                            defaultSchedule.time.minute
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                OutlinedButton(onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m ->
                            viewModel.updateDefaultReminderSchedule(
                                defaultSchedule.copy(time = LocalTime.of(h, m))
                            )
                        },
                        defaultSchedule.time.hour,
                        defaultSchedule.time.minute,
                        false
                    ).show()
                }) {
                    Text("Change")
                }
            }

            Text("Notify before birthday:", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0 to "On day", 1 to "1 day", 3 to "3 days", 7 to "1 week").forEach { (days, label) ->
                    val selected = days in defaultSchedule.daysBefore
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) {
                                defaultSchedule.daysBefore - days
                            } else {
                                defaultSchedule.daysBefore + days
                            }
                            if (next.isNotEmpty()) {
                                viewModel.updateDefaultReminderSchedule(
                                    defaultSchedule.copy(daysBefore = next)
                                )
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notification sound", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = NotificationSound.getDisplayName(context, defaultSchedule.soundId),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                OutlinedButton(onClick = { showSoundPicker = true }) {
                    Text("Choose & Preview")
                }
            }
        }

        // 2. Notification Reliability Folder
        val nextText = nextTrigger?.format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' HH:mm"))
            ?: "None scheduled"
        SettingsFolder(
            title = "Notification Reliability",
            icon = Icons.Default.Alarm,
            expanded = expandedSection == "reliability",
            onToggle = {
                expandedSection = if (expandedSection == "reliability") null else "reliability"
            }
        ) {
            Text(
                text = "Next scheduled reminder: $nextText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Notification permission is not granted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(onClick = {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) {
                    Text("Grant Notification Permission")
                }
            }

            if (!hasExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Exact alarm permission is off. Reminders may be delayed by Android Doze.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                    hasExactAlarm = AlarmReceiver.canScheduleExactAlarms(context)
                }) {
                    Text("Allow Exact Alarms")
                }
            }

            Text("Notification type:", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NotificationStyle.entries.forEach { style ->
                    FilterChip(
                        selected = defaultSchedule.style == style,
                        onClick = {
                            viewModel.updateDefaultReminderSchedule(
                                defaultSchedule.copy(style = style)
                            )
                        },
                        label = { Text(style.label) }
                    )
                }
            }
            Text(
                text = defaultSchedule.style.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Test notification (for \"Test\"):", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0 to "Today", 1 to "1 day before", 3 to "3 days before").forEach { (days, label) ->
                    FilterChip(
                        selected = testDaysBefore == days,
                        onClick = { testDaysBefore = days },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    NotificationHelper(context).showTestNotification(
                        soundId = defaultSchedule.soundId,
                        style = defaultSchedule.style,
                        daysBefore = testDaysBefore
                    )
                }
            ) {
                Icon(
                    Icons.Default.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send Test Notification")
            }
        }

        // 3. Categories Folder
        SettingsFolder(
            title = "Categories",
            icon = Icons.Default.Category,
            expanded = expandedSection == "categories",
            onToggle = {
                expandedSection = if (expandedSection == "categories") null else "categories"
            }
        ) {
            Text(
                text = "Create, rename, recolor, or delete birthday categories.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { showCategoryManager = true }) {
                Text("Manage Categories")
            }
        }

        // 4. Appearance Folder
        SettingsFolder(
            title = "Appearance",
            icon = Icons.Default.Palette,
            expanded = expandedSection == "appearance",
            onToggle = {
                expandedSection = if (expandedSection == "appearance") null else "appearance"
            }
        ) {
            Text("Theme", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(null to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                    FilterChip(
                        selected = darkMode == mode,
                        onClick = { viewModel.updateDarkMode(mode) },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Dynamic Colors (Material You)")
                    Text(
                        text = "Automatically matches app colors to your device wallpaper on Android 12+. Turn off to pick a custom accent color.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dynamicColors,
                    onCheckedChange = { viewModel.updateDynamicColors(it) }
                )
            }

            Text(
                text = if (dynamicColors) "Accent Color (active when Dynamic Colors is off)" else "Accent Color",
                style = MaterialTheme.typography.labelMedium
            )
            val accentOptions = listOf(
                0xFF6650A4L, // Purple
                0xFF1E88E5L, // Blue
                0xFF00897BL, // Teal
                0xFFD81B60L, // Rose
                0xFFFB8C00L, // Amber
                0xFF43A047L  // Green
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accentOptions.forEach { hex ->
                    val isSelected = accentColor == hex
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        3.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { viewModel.updateAccentColor(hex) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Compact List View")
                    Text(
                        text = "Reduces row spacing to fit more birthdays on screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = compactCards,
                    onCheckedChange = { viewModel.updateCompactCards(it) }
                )
            }
        }

        // 5. Backup & Import Folder (all buttons share the same OutlinedButton style & color)
        SettingsFolder(
            title = "Backup & Import",
            icon = Icons.Default.Backup,
            expanded = expandedSection == "backup",
            onToggle = {
                expandedSection = if (expandedSection == "backup") null else "backup"
            }
        ) {
            Text("Export / Save", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = { saveJsonLauncher.launch("birthdays_backup.json") }) {
                    Text("Save Backup (.json)")
                }
                OutlinedButton(onClick = { saveCsvLauncher.launch("birthdays.txt") }) {
                    Text("Save CSV (.txt)")
                }
                OutlinedButton(onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_TEXT, viewModel.exportBackupJson())
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Full Backup"))
                }) {
                    Text("Share Backup")
                }
                OutlinedButton(onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, viewModel.exportCsvText())
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share CSV"))
                }) {
                    Text("Share CSV")
                }
                OutlinedButton(onClick = {
                    clipboardManager.setText(AnnotatedString(viewModel.exportBackupJson()))
                    importFeedback = "JSON backup copied to clipboard."
                }) {
                    Text("Copy JSON")
                }
                OutlinedButton(onClick = {
                    clipboardManager.setText(AnnotatedString(viewModel.exportCsvText()))
                    importFeedback = "CSV copied to clipboard."
                }) {
                    Text("Copy CSV")
                }
            }

            Text("Import / Manage", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = { importLauncher.launch("*/*") }) {
                    Text("Import File (.json / .txt)")
                }
                OutlinedButton(onClick = { showPasteImportDialog = true }) {
                    Text("Paste & Import Text")
                }
                OutlinedButton(
                    onClick = { showClearAllConfirm = true },
                    enabled = birthdays.isNotEmpty()
                ) {
                    Text("Clear All (${birthdays.size})")
                }
            }

            importFeedback?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 6. About Folder
        SettingsFolder(
            title = "About",
            icon = Icons.Default.Info,
            expanded = expandedSection == "about",
            showDivider = false,
            onToggle = {
                expandedSection = if (expandedSection == "about") null else "about"
            }
        ) {
            Text(
                text = "Fully offline and private birthday reminder with custom schedules, categories, and sounds.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Version 1.0",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = buildAnnotatedString {
                    append("Source code: ")
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append("github.com/merxzexv/EventReminder")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clickable {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/merxzexv/EventReminder"))
                    )
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/merxzexv"))
                        )
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("Made with ❤️ by ")
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append("MERX")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showSoundPicker) {
        SoundPickerDialog(
            selectedSoundId = defaultSchedule.soundId,
            allowDefaultOption = false,
            onSelect = { selectedId ->
                if (selectedId != null) {
                    viewModel.updateDefaultReminderSchedule(
                        defaultSchedule.copy(soundId = selectedId)
                    )
                }
                showSoundPicker = false
            },
            onDismiss = { showSoundPicker = false }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = categories,
            onSaveCategory = { viewModel.saveCategory(it) },
            onDeleteCategory = { viewModel.deleteCategory(it) },
            onDismiss = { showCategoryManager = false }
        )
    }

    pendingImportText?.let { textToImport ->
        ImportFormatDialog(
            initialText = textToImport,
            allowTextEdit = false,
            allowReplaceOption = true,
            onImport = { text, format, replace ->
                viewModel.importBirthdays(text, replaceExisting = replace, format = format) { count ->
                    val verb = if (replace) "Replaced with" else "Merged"
                    importFeedback = if (count > 0) "$verb $count birthdays." else "No valid birthdays found."
                }
                pendingImportText = null
            },
            onDismiss = { pendingImportText = null }
        )
    }

    if (showPasteImportDialog) {
        ImportFormatDialog(
            initialText = "",
            allowTextEdit = true,
            allowReplaceOption = true,
            onImport = { text, format, replace ->
                viewModel.importBirthdays(text, replaceExisting = replace, format = format) { count ->
                    val verb = if (replace) "Replaced with" else "Merged"
                    importFeedback = if (count > 0) "$verb $count birthdays." else "No valid birthdays found."
                }
                showPasteImportDialog = false
            },
            onDismiss = { showPasteImportDialog = false }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Clear all ${birthdays.size} birthdays?") },
            text = { Text("This will permanently delete all saved birthdays and their photos.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBirthdays(birthdays.map { it.id }.toSet())
                        importFeedback = "All birthdays cleared."
                        showClearAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsFolder(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    showDivider: Boolean = true,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand"
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}
