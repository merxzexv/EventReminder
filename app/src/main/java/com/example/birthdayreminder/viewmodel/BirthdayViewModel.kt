package com.example.birthdayreminder.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.birthdayreminder.data.Birthday
import com.example.birthdayreminder.data.BirthdayJsonSerializer
import com.example.birthdayreminder.data.BirthdayRepository
import com.example.birthdayreminder.data.Category
import com.example.birthdayreminder.data.PersonReminderConfig
import com.example.birthdayreminder.data.ReminderSchedule
import com.example.birthdayreminder.domain.BirthdayCalculator
import com.example.birthdayreminder.domain.BirthdayManager
import com.example.birthdayreminder.domain.ImportFormat
import com.example.birthdayreminder.notifications.AlarmReceiver
import com.example.birthdayreminder.notifications.ReminderScheduleCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

enum class SortOption(val label: String) {
    UPCOMING("Upcoming"),
    NAME_ASC("Name (A-Z)"),
    NAME_DESC("Name (Z-A)"),
    AGE_YOUNGEST("Youngest first"),
    AGE_OLDEST("Oldest first"),
    MONTH_DAY("Calendar (Jan-Dec)")
}

enum class ReminderFilter(val label: String) {
    ALL("All"),
    CUSTOM_ONLY("Custom schedule"),
    DEFAULT_ONLY("Default schedule"),
    DISABLED_ONLY("Muted")
}

data class HomeUiState(
    val todayBirthdays: List<Birthday> = emptyList(),
    val nextBirthday: Birthday? = null,
    val statistics: Map<String, Int> = emptyMap(),
    val sortedBirthdays: List<Birthday> = emptyList()
)

class BirthdayViewModel(
    private val appContext: Context,
    private val repository: BirthdayRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            AlarmReceiver.scheduleDailyAlarm(appContext)
        }
    }

    val birthdays: StateFlow<List<Birthday>> = repository.birthdays
    val categories: StateFlow<List<Category>> = repository.categories

    val defaultReminderSchedule: StateFlow<ReminderSchedule> =
        repository.defaultReminderSchedule.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReminderSchedule()
        )

    val notificationTime: StateFlow<String> = defaultReminderSchedule
        .map { String.format("%02d:%02d", it.time.hour, it.time.minute) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "00:00"
        )

    val nextScheduledTrigger: StateFlow<LocalDateTime?> = combine(
        birthdays,
        defaultReminderSchedule
    ) { list, schedule ->
        ReminderScheduleCalculator.findNextTriggerTime(list, schedule, LocalDateTime.now())
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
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
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedCategoryFilters = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategoryFilters: StateFlow<Set<String>> = _selectedCategoryFilters

    private val _sortOption = MutableStateFlow(SortOption.UPCOMING)
    val sortOption: StateFlow<SortOption> = _sortOption

    private val _reminderFilter = MutableStateFlow(ReminderFilter.ALL)
    val reminderFilter: StateFlow<ReminderFilter> = _reminderFilter

    val filteredAndSortedBirthdays: StateFlow<List<Birthday>> = combine(
        birthdays,
        categories,
        _searchQuery,
        _selectedCategoryFilters,
        _sortOption,
        _reminderFilter
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val list = args[0] as List<Birthday>
        @Suppress("UNCHECKED_CAST")
        val cats = args[1] as List<Category>
        val query = args[2] as String
        @Suppress("UNCHECKED_CAST")
        val catFilters = args[3] as Set<String>
        val sort = args[4] as SortOption
        val remFilter = args[5] as ReminderFilter

        val catMap = cats.associateBy { it.id }
        val trimmedQuery = query.trim()
        val today = LocalDate.now()

        val filtered = list.filter { b ->
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                b.name.contains(trimmedQuery, ignoreCase = true) ||
                    b.date.toString().contains(trimmedQuery, ignoreCase = true) ||
                    b.categoryIds.any { catId ->
                        catMap[catId]?.name?.contains(trimmedQuery, ignoreCase = true) == true
                    }
            }

            val matchesCats = if (catFilters.isEmpty()) {
                true
            } else {
                b.categoryIds.any { it in catFilters }
            }

            val matchesReminder = when (remFilter) {
                ReminderFilter.ALL -> true
                ReminderFilter.CUSTOM_ONLY -> !b.reminderConfig.useDefault && b.reminderConfig.enabled
                ReminderFilter.DEFAULT_ONLY -> b.reminderConfig.useDefault
                ReminderFilter.DISABLED_ONLY -> !b.reminderConfig.useDefault && !b.reminderConfig.enabled
            }

            matchesQuery && matchesCats && matchesReminder
        }

        when (sort) {
            SortOption.UPCOMING -> filtered.sortedBy {
                if (BirthdayCalculator.isToday(it.date, today)) -1L
                else BirthdayCalculator.getDaysUntilNextBirthday(it.date, today)
            }
            SortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
            SortOption.AGE_YOUNGEST -> filtered.sortedByDescending { it.date }
            SortOption.AGE_OLDEST -> filtered.sortedBy { it.date }
            SortOption.MONTH_DAY -> filtered.sortedWith(
                compareBy({ it.date.monthValue }, { it.date.dayOfMonth }, { it.name.lowercase() })
            )
        }
    }
        .flowOn(Dispatchers.Default)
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

    val accentColor: StateFlow<Long> = repository.accentColor.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0xFF6650A4L
    )

    val compactCards: StateFlow<Boolean> = repository.compactCards.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val onboardingCompleted: StateFlow<Boolean?> = repository.onboardingCompleted
        .map<Boolean, Boolean?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleCategoryFilter(categoryId: String) {
        val current = _selectedCategoryFilters.value
        _selectedCategoryFilters.value = if (categoryId in current) {
            current - categoryId
        } else {
            current + categoryId
        }
    }

    fun clearCategoryFilters() {
        _selectedCategoryFilters.value = emptySet()
    }

    fun updateSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun updateReminderFilter(filter: ReminderFilter) {
        _reminderFilter.value = filter
    }

    fun saveBirthday(birthday: Birthday) {
        viewModelScope.launch {
            repository.upsertBirthday(birthday)
            AlarmReceiver.scheduleDailyAlarm(appContext)
        }
    }

    fun deleteBirthdays(ids: Set<String>) {
        viewModelScope.launch {
            repository.deleteBirthdays(ids)
            AlarmReceiver.scheduleDailyAlarm(appContext)
        }
    }

    fun bulkUpdateCategories(
        ids: Set<String>,
        addCategoryIds: Set<String>,
        removeCategoryIds: Set<String>
    ) {
        viewModelScope.launch {
            repository.bulkUpdateCategories(ids, addCategoryIds, removeCategoryIds)
        }
    }

    fun bulkUpdateReminderConfig(ids: Set<String>, config: PersonReminderConfig) {
        viewModelScope.launch {
            repository.bulkUpdateReminderConfig(ids, config)
            AlarmReceiver.scheduleDailyAlarm(appContext)
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            repository.upsertCategory(category)
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
            _selectedCategoryFilters.value = _selectedCategoryFilters.value - categoryId
        }
    }

    fun updateDefaultReminderSchedule(schedule: ReminderSchedule) {
        viewModelScope.launch {
            repository.updateDefaultReminderSchedule(schedule)
            AlarmReceiver.scheduleDailyAlarm(appContext)
        }
    }

    fun updateNotificationTime(time: String) {
        viewModelScope.launch {
            repository.updateNotificationTime(time)
            AlarmReceiver.scheduleDailyAlarm(appContext)
        }
    }

    fun importBirthdays(
        text: String,
        replaceExisting: Boolean,
        format: ImportFormat = ImportFormat.AUTO,
        onComplete: (Int) -> Unit = {}
    ) {
        viewModelScope.launch {
            val count = repository.importBirthdaysFromText(text, replaceExisting, format)
            AlarmReceiver.scheduleDailyAlarm(appContext)
            onComplete(count)
        }
    }

    fun exportCsvText(): String = BirthdayManager.toCsvText(birthdays.value)

    fun exportBackupJson(): String = BirthdayJsonSerializer.exportFullBackupJson(
        birthdays = birthdays.value,
        categories = categories.value,
        defaultSchedule = defaultReminderSchedule.value
    )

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

    fun updateAccentColor(colorHex: Long) {
        viewModelScope.launch {
            repository.updateAccentColor(colorHex)
        }
    }

    fun updateCompactCards(compact: Boolean) {
        viewModelScope.launch {
            repository.updateCompactCards(compact)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
        }
    }
}
