package com.example.birthdayreminder.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.Category
import com.example.birthdayreminder.data.PersonReminderConfig
import com.example.birthdayreminder.ui.components.BirthdayCard
import com.example.birthdayreminder.ui.components.CategoryManagerDialog
import com.example.birthdayreminder.ui.components.PersonEditorSheet
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import com.example.birthdayreminder.viewmodel.ReminderFilter
import com.example.birthdayreminder.viewmodel.SortOption
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(viewModel: BirthdayViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filteredBirthdays by viewModel.filteredAndSortedBirthdays.collectAsStateWithLifecycle()
    val allBirthdays by viewModel.birthdays.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategoryFilters by viewModel.selectedCategoryFilters.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val reminderFilter by viewModel.reminderFilter.collectAsStateWithLifecycle()
    val defaultSchedule by viewModel.defaultReminderSchedule.collectAsStateWithLifecycle()
    val compactCards by viewModel.compactCards.collectAsStateWithLifecycle()

    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val today = remember { LocalDate.now() }

    var editingBirthday by remember { mutableStateOf<Birthday?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showReminderFilterMenu by remember { mutableStateOf(false) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showBulkCategoryDialog by remember { mutableStateOf(false) }
    var showBulkReminderDialog by remember { mutableStateOf(false) }

    fun exitSelectionMode() {
        selectionMode = false
        selectedIds = emptySet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            if (selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { exitSelectionMode() }) {
                            Icon(Icons.Default.Close, contentDescription = "Exit selection")
                        }
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    IconButton(onClick = {
                        val allFilteredIds = filteredBirthdays.map { it.id }.toSet()
                        selectedIds = if (selectedIds.size == allFilteredIds.size) {
                            emptySet()
                        } else {
                            allFilteredIds
                        }
                    }) {
                        Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "People",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${filteredBirthdays.size} of ${allBirthdays.size} birthdays",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(onClick = { showCategoryManager = true }) {
                            Icon(Icons.Default.Category, contentDescription = "Manage categories")
                        }
                        IconButton(onClick = { selectionMode = true }) {
                            Icon(Icons.Default.CheckBox, contentDescription = "Multi-select")
                        }
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("Search name, date, or category...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true
            )

            // Sort + Reminder Filter + Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    AssistChip(
                        onClick = { showSortMenu = true },
                        label = { Text(sortOption.label) },
                        leadingIcon = {
                            Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    viewModel.updateSortOption(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    FilterChip(
                        selected = reminderFilter != ReminderFilter.ALL,
                        onClick = { showReminderFilterMenu = true },
                        label = {
                            Text(
                                if (reminderFilter == ReminderFilter.ALL) "Reminder: All"
                                else reminderFilter.label
                            )
                        }
                    )
                    DropdownMenu(
                        expanded = showReminderFilterMenu,
                        onDismissRequest = { showReminderFilterMenu = false }
                    ) {
                        ReminderFilter.entries.forEach { filter ->
                            DropdownMenuItem(
                                text = { Text(filter.label) },
                                onClick = {
                                    viewModel.updateReminderFilter(filter)
                                    showReminderFilterMenu = false
                                }
                            )
                        }
                    }
                }

                if (selectedCategoryFilters.isNotEmpty()) {
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.clearCategoryFilters() },
                        label = { Text("Clear (${selectedCategoryFilters.size})") }
                    )
                }

                categories.forEach { cat ->
                    val isSelected = cat.id in selectedCategoryFilters
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.toggleCategoryFilter(cat.id) },
                        label = { Text(cat.name) }
                    )
                }
            }

            // Results List
            if (filteredBirthdays.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allBirthdays.isEmpty()) {
                            "No birthdays yet. Tap + to add one."
                        } else {
                            "No matching birthdays found."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    itemsIndexed(filteredBirthdays, key = { _, b -> b.id }) { index, birthday ->
                        val isSelected = birthday.id in selectedIds
                        BirthdayCard(
                            birthday = birthday,
                            today = today,
                            categoriesById = categoriesById,
                            selected = isSelected,
                            showDivider = index < filteredBirthdays.lastIndex,
                            compact = compactCards,
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (isSelected) {
                                        selectedIds - birthday.id
                                    } else {
                                        selectedIds + birthday.id
                                    }
                                } else {
                                    editingBirthday = birthday
                                }
                            },
                            onLongClick = {
                                if (!selectionMode) {
                                    selectionMode = true
                                    selectedIds = setOf(birthday.id)
                                }
                            }
                        )
                    }
                }
            }

            if (selectionMode && selectedIds.isNotEmpty()) {
                Surface(tonalElevation = 3.dp, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showBulkCategoryDialog = true }) {
                            Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Categories")
                        }
                        TextButton(onClick = { showBulkReminderDialog = true }) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reminder")
                        }
                        TextButton(
                            onClick = { showBulkDeleteConfirm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }

        if (!selectionMode) {
            FloatingActionButton(
                onClick = { isAddingNew = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add birthday")
            }
        }
    }

    if (isAddingNew || editingBirthday != null) {
        PersonEditorSheet(
            initialBirthday = editingBirthday,
            categories = categories,
            defaultSchedule = defaultSchedule,
            onSave = { saved ->
                viewModel.saveBirthday(saved)
                isAddingNew = false
                editingBirthday = null
            },
            onDelete = if (editingBirthday != null) {
                { toDelete ->
                    viewModel.deleteBirthdays(setOf(toDelete.id))
                    editingBirthday = null
                }
            } else null,
            onSaveCategory = { viewModel.saveCategory(it) },
            onDismiss = {
                isAddingNew = false
                editingBirthday = null
            }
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

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Delete ${selectedIds.size} birthdays?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteBirthdays(selectedIds)
                        showBulkDeleteConfirm = false
                        exitSelectionMode()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBulkCategoryDialog) {
        BulkCategoryDialog(
            categories = categories,
            count = selectedIds.size,
            onApply = { addIds, removeIds ->
                viewModel.bulkUpdateCategories(selectedIds, addIds, removeIds)
                showBulkCategoryDialog = false
                exitSelectionMode()
            },
            onDismiss = { showBulkCategoryDialog = false }
        )
    }

    if (showBulkReminderDialog) {
        BulkReminderDialog(
            count = selectedIds.size,
            defaultTime = defaultSchedule.time,
            defaultDays = defaultSchedule.daysBefore,
            onApply = { config ->
                viewModel.bulkUpdateReminderConfig(selectedIds, config)
                showBulkReminderDialog = false
                exitSelectionMode()
            },
            onDismiss = { showBulkReminderDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BulkCategoryDialog(
    categories: List<Category>,
    count: Int,
    onApply: (addIds: Set<String>, removeIds: Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var addIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var removeIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Categories ($count people)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Add categories:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = cat.id in addIds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                addIds = if (selected) addIds - cat.id else addIds + cat.id
                                removeIds = removeIds - cat.id
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
                Text("Remove categories:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = cat.id in removeIds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                removeIds = if (selected) removeIds - cat.id else removeIds + cat.id
                                addIds = addIds - cat.id
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(addIds, removeIds) },
                enabled = addIds.isNotEmpty() || removeIds.isNotEmpty()
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BulkReminderDialog(
    count: Int,
    defaultTime: LocalTime,
    defaultDays: Set<Int>,
    onApply: (PersonReminderConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("default") }
    var customTime by remember { mutableStateOf(defaultTime) }
    var customDays by remember { mutableStateOf(defaultDays) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder Schedule ($count people)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == "default", onClick = { mode = "default" })
                    Text("Restore default schedule")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == "mute", onClick = { mode = "mute" })
                    Text("Mute reminders")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == "custom", onClick = { mode = "custom" })
                    Text("Custom schedule")
                }

                if (mode == "custom") {
                    OutlinedButton(onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m -> customTime = LocalTime.of(h, m) },
                            customTime.hour,
                            customTime.minute,
                            false
                        ).show()
                    }) {
                        Text(String.format("Time: %02d:%02d", customTime.hour, customTime.minute))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "On day", 1 to "1 day", 3 to "3 days", 7 to "1 week").forEach { (d, label) ->
                            val selected = d in customDays
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val next = if (selected) customDays - d else customDays + d
                                    if (next.isNotEmpty()) customDays = next
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val config = when (mode) {
                    "default" -> PersonReminderConfig(useDefault = true)
                    "mute" -> PersonReminderConfig(useDefault = false, enabled = false)
                    else -> PersonReminderConfig(
                        useDefault = false,
                        enabled = true,
                        customTime = customTime,
                        customDaysBefore = customDays
                    )
                }
                onApply(config)
            }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
