package com.example.birthdayreminder.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.birthdayreminder.ui.components.BirthdayCard
import com.example.birthdayreminder.ui.components.CountdownCard
import com.example.birthdayreminder.ui.components.StatisticCard
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import java.time.LocalDate

@Composable
fun HomeScreen(viewModel: BirthdayViewModel) {
    val today = remember { LocalDate.now() }
    val uiState by viewModel.homeUiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Today's Birthdays",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (uiState.todayBirthdays.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No birthdays today",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.todayBirthdays.forEach { birthday ->
                        BirthdayCard(birthday = birthday, today = today)
                    }
                }
            }
        }

        item {
            CountdownCard(birthday = uiState.nextBirthday, today = today)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
            Text(
                text = "Upcoming Birthdays",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(uiState.sortedBirthdays, key = { it.id }) { birthday ->
            BirthdayCard(birthday = birthday, today = today)
        }
    }
}
