package com.example.birthdayreminder.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.domain.BirthdayCalculator
import com.example.birthdayreminder.ui.components.BirthdayCard
import com.example.birthdayreminder.ui.components.PersonEditorSheet
import com.example.birthdayreminder.ui.components.StatisticCard
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import java.time.LocalDate

private enum class UpcomingFilter(val label: String) {
    NEXT_7_DAYS("Next 7 Days"),
    THIS_MONTH("This Month"),
    ALL("All")
}

@Composable
fun HomeScreen(viewModel: BirthdayViewModel) {
    val today = remember { LocalDate.now() }
    val uiState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val defaultSchedule by viewModel.defaultReminderSchedule.collectAsStateWithLifecycle()
    val compactCards by viewModel.compactCards.collectAsStateWithLifecycle()

    val categoriesById = remember(categories) { categories.associateBy { it.id } }

    var upcomingFilter by remember { mutableStateOf(UpcomingFilter.NEXT_7_DAYS) }
    var editingBirthday by remember { mutableStateOf<Birthday?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }

    val filteredUpcoming = remember(uiState.sortedBirthdays, upcomingFilter, today) {
        when (upcomingFilter) {
            UpcomingFilter.NEXT_7_DAYS -> uiState.sortedBirthdays.filter {
                val days = BirthdayCalculator.getDaysUntilNextBirthday(it.date, today)
                days in 1..7
            }
            UpcomingFilter.THIS_MONTH -> uiState.sortedBirthdays.filter {
                it.date.month == today.month && !BirthdayCalculator.isToday(it.date, today)
            }
            UpcomingFilter.ALL -> uiState.sortedBirthdays
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
        ) {
            item {
                Text(
                    text = "Today's Birthdays",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                if (uiState.todayBirthdays.isEmpty()) {
                    Text(
                        text = "No birthdays today",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                } else {
                    Column {
                        uiState.todayBirthdays.forEachIndexed { index, birthday ->
                            BirthdayCard(
                                birthday = birthday,
                                today = today,
                                categoriesById = categoriesById,
                                showDivider = index < uiState.todayBirthdays.lastIndex,
                                compact = compactCards,
                                onClick = { editingBirthday = birthday }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.statistics.forEach { (label, value) ->
                        StatisticCard(
                            label = label,
                            value = value.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Upcoming Birthdays",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UpcomingFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = upcomingFilter == filter,
                            onClick = { upcomingFilter = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            if (filteredUpcoming.isEmpty()) {
                item {
                    Text(
                        text = when (upcomingFilter) {
                            UpcomingFilter.NEXT_7_DAYS -> "No birthdays in the next 7 days."
                            UpcomingFilter.THIS_MONTH -> "No remaining birthdays this month."
                            UpcomingFilter.ALL -> "No birthdays added yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                itemsIndexed(filteredUpcoming, key = { _, b -> b.id }) { index, birthday ->
                    BirthdayCard(
                        birthday = birthday,
                        today = today,
                        categoriesById = categoriesById,
                        showDivider = index < filteredUpcoming.lastIndex,
                        compact = compactCards,
                        onClick = { editingBirthday = birthday }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { isAddingNew = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add birthday")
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
}
