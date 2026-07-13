package com.example.birthdayreminder.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.birthdayreminder.domain.BirthdayManager
import com.example.birthdayreminder.viewmodel.BirthdayViewModel

@Composable
fun SettingsScreen(viewModel: BirthdayViewModel) {
    val birthdaysText by viewModel.birthdaysText.collectAsStateWithLifecycle()
    val notificationTime by viewModel.notificationTime.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()

    var editableText by remember(birthdaysText) { mutableStateOf(birthdaysText) }
    var showHelp by remember { mutableStateOf(false) }
    
    val invalidEntries = remember(editableText) {
        BirthdayManager.getInvalidEntries(editableText)
    }

    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val text = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                val validBirthdays = BirthdayManager.parseBirthdays(text)
                if (validBirthdays.isNotEmpty()) {
                    viewModel.updateBirthdaysText(text)
                }
            } catch (e: Exception) {
                // Ignore gracefully
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {


        // 2. Birthday Database
        Text(text = "Birthday Database", style = MaterialTheme.typography.titleLarge)
        Column(modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { showHelp = !showHelp }) {
                    Text(if (showHelp) "Hide Format Help" else "Show Format Help")
                }
                if (showHelp) {
                    Text(
                        text = """Formats supported:
1. Name, YYYY-MM-DD
2. Gender, Num, String, Num, Name, YYYY-MM-DD

Example:
John Smith, 1995-05-15
Male, 1, Blue, 10, Robert Brown, 1980-03-12""",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                
                OutlinedTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                    label = { Text("Birthdays (CSV format)") },
                    supportingText = {
                        if (invalidEntries.isNotEmpty()) {
                            Text(
                                text = "Invalid entries: ${invalidEntries.size}",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    isError = invalidEntries.isNotEmpty()
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { editableText = birthdaysText }) {
                        Text("Undo")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { viewModel.updateBirthdaysText(editableText) }) {
                        Text("Save")
                    }
            }
        }

        // 3. Notifications
        Text(text = "Notifications", style = MaterialTheme.typography.titleLarge)
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Notification Time: $notificationTime")
                Button(onClick = {
                    val parts = notificationTime.split(":")
                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
                    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    android.app.TimePickerDialog(context, { _, h, m ->
                        viewModel.updateNotificationTime(String.format("%02d:%02d", h, m))
                    }, hour, minute, false).show()
                }) {
                    Text("Select Notification Time")
                }
                
                val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    Button(onClick = {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }) {
                        Text("Enable Notification Permission")
                    }
            }
        }

        // 4. Appearance
        Text(text = "Appearance", style = MaterialTheme.typography.titleLarge)
        Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode")
                    Switch(
                        checked = darkMode == "dark",
                        onCheckedChange = { 
                            if (it) viewModel.updateDarkMode("dark") else viewModel.updateDarkMode("light") 
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dynamic Colors")
                    Switch(checked = dynamicColors, onCheckedChange = { viewModel.updateDynamicColors(it) })
            }
        }

        // 5. Backup
        Text(text = "Backup", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, birthdaysText)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Export Birthdays"))
            }) {
                Text("Export (.txt)")
            }
            Button(onClick = {
                importLauncher.launch("text/plain")
            }) {
                Text("Import (.txt)")
            }
        }

        // 6. About
        Text(text = "About", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "BirthdayReminder v1.0\nYour birthdays stay private on your device.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}
