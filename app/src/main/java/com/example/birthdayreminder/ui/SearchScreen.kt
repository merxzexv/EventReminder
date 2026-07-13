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
import com.example.birthdayreminder.viewmodel.BirthdayViewModel
import java.time.LocalDate

@Composable
fun SearchScreen(viewModel: BirthdayViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Search birthdays by name") },
            singleLine = true
        )
        if (searchQuery.isNotBlank()) {
            if (searchResults.isEmpty()) {
                Text("No matching birthdays found.", style = MaterialTheme.typography.bodyMedium)
            } else {
                val today = remember { LocalDate.now() }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchResults) { birthday ->
                        BirthdayCard(birthday = birthday, today = today)
                    }
                }
            }
        }
    }
}
