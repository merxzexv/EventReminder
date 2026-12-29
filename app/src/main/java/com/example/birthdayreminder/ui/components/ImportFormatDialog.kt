package com.example.birthdayreminder.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.birthdayreminder.domain.BirthdayManager
import com.example.birthdayreminder.domain.ImportFormat

@Composable
fun ImportFormatDialog(
    initialText: String?,
    allowTextEdit: Boolean,
    allowReplaceOption: Boolean = true,
    onImport: (text: String, format: ImportFormat, replaceExisting: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText ?: "") }
    var selectedFormat by remember { mutableStateOf(ImportFormat.AUTO) }

    val checkResult = remember(text, selectedFormat) {
        if (text.isBlank()) null else BirthdayManager.checkFormat(text, selectedFormat)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (allowTextEdit) "Paste & Import Birthdays" else "Confirm Import Format") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (allowTextEdit) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp),
                        placeholder = { Text("Alice, 1995-05-15\nMale, 1, Blue, 10, Robert, 1980-03-12") }
                    )
                }

                if (checkResult != null) {
                    val detectedLabel = if (checkResult.detectedFormat == ImportFormat.AUTO) {
                        "Unknown / Mixed"
                    } else {
                        checkResult.detectedFormat.label
                    }
                    Text(
                        text = "Format check: $detectedLabel (${checkResult.validCount} valid, ${checkResult.invalidCount} invalid)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (checkResult.validCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Text("Select format:", style = MaterialTheme.typography.labelMedium)
                ImportFormat.entries.forEach { fmt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedFormat = fmt }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedFormat == fmt,
                            onClick = { selectedFormat = fmt }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = fmt.label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(text, selectedFormat, false) },
                enabled = (checkResult?.validCount ?: 0) > 0
            ) {
                Text(if (allowReplaceOption) "Merge" else "Import")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                if (allowReplaceOption) {
                    OutlinedButton(
                        onClick = { onImport(text, selectedFormat, true) },
                        enabled = (checkResult?.validCount ?: 0) > 0
                    ) {
                        Text("Replace All")
                    }
                }
            }
        }
    )
}
