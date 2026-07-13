package com.example.birthdayreminder.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.BirthdayRepository
import com.example.birthdayreminder.domain.BirthdayCalculator
import com.example.birthdayreminder.domain.BirthdayManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val todayBirthdays: List<Birthday> = emptyList(),
    val nextBirthday: Birthday? = null,
    val statistics: Map<String, Int> = emptyMap(),
    val sortedBirthdays: List<Birthday> = emptyList()
)

class BirthdayViewModel(private val repository: BirthdayRepository) : ViewModel() {

    val birthdaysText: StateFlow<String> = repository.birthdaysText.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    val notificationTime: StateFlow<String> = repository.notificationTime.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "00:00"
    )

    val birthdays: StateFlow<List<Birthday>> = birthdaysText
        .map { text ->
            BirthdayManager.parseBirthdays(text)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val homeUiState: StateFlow<HomeUiState> = birthdays
        .map { list ->
            val today = LocalDate.now()
            val sorted = list.sortedBy { BirthdayCalculator.getDaysUntilNextBirthday(it.date, today) }
            HomeUiState(
                todayBirthdays = list.filter { BirthdayCalculator.isToday(it.date, today) },
                nextBirthday = sorted.firstOrNull { !BirthdayCalculator.isToday(it.date, today) },
                statistics = BirthdayCalculator.getStatistics(list, today),
                sortedBirthdays = sorted
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )

    val searchResults: StateFlow<List<Birthday>> = birthdays
        .combine(_searchQuery) { list, query ->
            if (query.isBlank()) {
                emptyList()
            } else {
                list.filter { it.name.contains(query, ignoreCase = true) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val darkMode: StateFlow<String?> = repository.darkMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val dynamicColors: StateFlow<Boolean> = repository.dynamicColors.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    fun updateBirthdaysText(text: String) {
        viewModelScope.launch {
            repository.updateBirthdaysText(text)
        }
    }

    fun updateDarkMode(mode: String?) {
        viewModelScope.launch {
            repository.updateDarkMode(mode)
        }
    }

    fun updateDynamicColors(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDynamicColors(enabled)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateNotificationTime(time: String) {
        viewModelScope.launch {
            repository.updateNotificationTime(time)
        }
    }
}
