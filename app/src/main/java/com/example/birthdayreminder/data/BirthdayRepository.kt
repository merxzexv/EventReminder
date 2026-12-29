package com.example.birthdayreminder.data

import android.content.Context
import com.example.birthdayreminder.domain.BirthdayManager
import com.example.birthdayreminder.domain.ImportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.LocalTime

class BirthdayRepository(
    private val context: Context,
    private val dataStoreManager: DataStoreManager
) {
    private val ioMutex = Mutex()
    private val birthdaysFile = File(context.filesDir, "birthdays_v2.json")
    private val categoriesFile = File(context.filesDir, "categories_v2.json")

    private val _birthdays = MutableStateFlow<List<Birthday>>(emptyList())
    val birthdays: StateFlow<List<Birthday>> = _birthdays.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(DefaultCategories.all)
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    val birthdaysText: Flow<String> = dataStoreManager.birthdaysFlow
    val notificationTime: Flow<String> = dataStoreManager.notificationTimeFlow
    val defaultReminderSchedule: Flow<ReminderSchedule> = dataStoreManager.defaultReminderScheduleFlow
    val darkMode: Flow<String?> = dataStoreManager.darkModeFlow
    val dynamicColors: Flow<Boolean> = dataStoreManager.dynamicColorsFlow
    val accentColor: Flow<Long> = dataStoreManager.accentColorFlow
    val compactCards: Flow<Boolean> = dataStoreManager.compactCardsFlow
    val onboardingCompleted: Flow<Boolean> = dataStoreManager.onboardingCompletedFlow

    suspend fun ensureInitialized() {
        ioMutex.withLock {
            val migrated = dataStoreManager.migratedV2Flow.first()
            if (!migrated || !birthdaysFile.exists() || !categoriesFile.exists()) {
                withContext(Dispatchers.IO) {
                    val loadedCategories = if (categoriesFile.exists()) {
                        runCatching {
                            BirthdayJsonSerializer.categoriesFromJson(categoriesFile.readText())
                        }.getOrElse { DefaultCategories.all }
                    } else {
                        DefaultCategories.all
                    }
                    if (!categoriesFile.exists()) {
                        writeAtomically(
                            categoriesFile,
                            BirthdayJsonSerializer.categoriesToJson(loadedCategories)
                        )
                    }
                    _categories.value = loadedCategories

                    val loadedBirthdays = if (birthdaysFile.exists()) {
                        runCatching {
                            BirthdayJsonSerializer.birthdaysFromJson(birthdaysFile.readText())
                        }.getOrElse { emptyList() }
                    } else {
                        val legacyText = dataStoreManager.birthdaysFlow.first()
                        val parsed = BirthdayManager.parseBirthdays(legacyText)
                        writeAtomically(
                            birthdaysFile,
                            BirthdayJsonSerializer.birthdaysToJson(parsed)
                        )
                        parsed
                    }
                    _birthdays.value = loadedBirthdays
                }
                dataStoreManager.markMigratedV2()
            } else {
                if (_categories.value.isEmpty() || _birthdays.value.isEmpty()) {
                    withContext(Dispatchers.IO) {
                        if (categoriesFile.exists()) {
                            _categories.value = runCatching {
                                BirthdayJsonSerializer.categoriesFromJson(categoriesFile.readText())
                            }.getOrElse { DefaultCategories.all }
                        }
                        if (birthdaysFile.exists()) {
                            _birthdays.value = runCatching {
                                BirthdayJsonSerializer.birthdaysFromJson(birthdaysFile.readText())
                            }.getOrElse { emptyList() }
                        }
                    }
                }
            }
        }
    }

    private suspend fun saveBirthdaysLocked(list: List<Birthday>) {
        withContext(Dispatchers.IO) {
            writeAtomically(birthdaysFile, BirthdayJsonSerializer.birthdaysToJson(list))
        }
        _birthdays.value = list
    }

    private suspend fun saveCategoriesLocked(list: List<Category>) {
        withContext(Dispatchers.IO) {
            writeAtomically(categoriesFile, BirthdayJsonSerializer.categoriesToJson(list))
        }
        _categories.value = list
    }

    private fun writeAtomically(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }

    suspend fun upsertBirthday(birthday: Birthday) {
        ensureInitialized()
        ioMutex.withLock {
            val current = _birthdays.value.toMutableList()
            val idx = current.indexOfFirst { it.id == birthday.id }
            if (idx >= 0) {
                val oldPhoto = current[idx].photoPath
                if (oldPhoto != null && oldPhoto != birthday.photoPath) {
                    AvatarStorage.deleteAvatar(oldPhoto)
                }
                current[idx] = birthday
            } else {
                current.add(birthday)
            }
            saveBirthdaysLocked(current)
        }
    }

    suspend fun deleteBirthdays(ids: Set<String>) {
        if (ids.isEmpty()) return
        ensureInitialized()
        ioMutex.withLock {
            val toDelete = _birthdays.value.filter { it.id in ids }
            toDelete.forEach { AvatarStorage.deleteAvatar(it.photoPath) }
            val remaining = _birthdays.value.filterNot { it.id in ids }
            saveBirthdaysLocked(remaining)
        }
    }

    suspend fun bulkUpdateCategories(
        ids: Set<String>,
        addCategoryIds: Set<String>,
        removeCategoryIds: Set<String>
    ) {
        if (ids.isEmpty()) return
        ensureInitialized()
        ioMutex.withLock {
            val updated = _birthdays.value.map { b ->
                if (b.id in ids) {
                    b.copy(categoryIds = (b.categoryIds + addCategoryIds) - removeCategoryIds)
                } else {
                    b
                }
            }
            saveBirthdaysLocked(updated)
        }
    }

    suspend fun bulkUpdateReminderConfig(ids: Set<String>, config: PersonReminderConfig) {
        if (ids.isEmpty()) return
        ensureInitialized()
        ioMutex.withLock {
            val updated = _birthdays.value.map { b ->
                if (b.id in ids) b.copy(reminderConfig = config) else b
            }
            saveBirthdaysLocked(updated)
        }
    }

    suspend fun upsertCategory(category: Category) {
        ensureInitialized()
        ioMutex.withLock {
            val current = _categories.value.toMutableList()
            val idx = current.indexOfFirst { it.id == category.id }
            if (idx >= 0) {
                current[idx] = category
            } else {
                current.add(category)
            }
            saveCategoriesLocked(current)
        }
    }

    suspend fun deleteCategory(categoryId: String) {
        ensureInitialized()
        ioMutex.withLock {
            val updatedCategories = _categories.value.filterNot { it.id == categoryId }
            saveCategoriesLocked(updatedCategories)

            val updatedBirthdays = _birthdays.value.map { b ->
                if (categoryId in b.categoryIds) {
                    b.copy(categoryIds = b.categoryIds - categoryId)
                } else {
                    b
                }
            }
            saveBirthdaysLocked(updatedBirthdays)
        }
    }

    suspend fun importBirthdaysFromText(
        text: String,
        replaceExisting: Boolean,
        format: ImportFormat = ImportFormat.AUTO
    ): Int {
        ensureInitialized()
        val trimmed = text.trim()
        val effectiveFormat = if (format == ImportFormat.AUTO) {
            BirthdayManager.detectFormat(trimmed)
        } else {
            format
        }

        if (effectiveFormat == ImportFormat.JSON || trimmed.startsWith("{")) {
            // Full JSON backup
            val root = JSONObject(trimmed)
            val importedCats = if (root.has("categories")) {
                BirthdayJsonSerializer.categoriesFromJson(root.getJSONArray("categories").toString())
            } else emptyList()
            val importedBirthdays = if (root.has("birthdays")) {
                BirthdayJsonSerializer.birthdaysFromJson(root.getJSONArray("birthdays").toString())
            } else emptyList()

            ioMutex.withLock {
                if (importedCats.isNotEmpty()) {
                    val mergedCats = if (replaceExisting) importedCats else {
                        val byId = _categories.value.associateBy { it.id }.toMutableMap()
                        importedCats.forEach { byId[it.id] = it }
                        byId.values.toList()
                    }
                    saveCategoriesLocked(mergedCats)
                }
                val mergedBirthdays = if (replaceExisting) importedBirthdays else {
                    val byId = _birthdays.value.associateBy { it.id }.toMutableMap()
                    importedBirthdays.forEach { byId[it.id] = it }
                    byId.values.toList()
                }
                saveBirthdaysLocked(mergedBirthdays)
            }
            if (root.has("defaultSchedule")) {
                val ds = root.getJSONObject("defaultSchedule")
                val daysArr = ds.optJSONArray("daysBefore")
                val days = if (daysArr != null) {
                    (0 until daysArr.length()).map { daysArr.getInt(it) }.toSet().ifEmpty { setOf(0) }
                } else setOf(0)
                val time = runCatching { LocalTime.parse(ds.optString("time", "00:00")) }
                    .getOrElse { LocalTime.of(0, 0) }
                dataStoreManager.saveDefaultReminderSchedule(
                    ReminderSchedule(
                        enabled = ds.optBoolean("enabled", true),
                        time = time,
                        daysBefore = days,
                        soundId = ds.optString("soundId", "morning_breeze")
                    )
                )
            }
            return importedBirthdays.size
        } else {
            val parsed = BirthdayManager.parseBirthdays(text, effectiveFormat)
            if (parsed.isEmpty()) return 0
            ioMutex.withLock {
                val next = if (replaceExisting) {
                    _birthdays.value.forEach { AvatarStorage.deleteAvatar(it.photoPath) }
                    parsed
                } else {
                    val existingKeys = _birthdays.value.map { "${it.name.lowercase()}|${it.date}" }.toSet()
                    val toAdd = parsed.filterNot { "${it.name.lowercase()}|${it.date}" in existingKeys }
                    _birthdays.value + toAdd
                }
                saveBirthdaysLocked(next)
            }
            return parsed.size
        }
    }

    suspend fun updateBirthdaysText(text: String) {
        dataStoreManager.saveBirthdays(text)
        importBirthdaysFromText(text, replaceExisting = true)
    }

    suspend fun updateNotificationTime(time: String) {
        val current = defaultReminderSchedule.first()
        val parsed = runCatching { LocalTime.parse(time) }.getOrElse { current.time }
        dataStoreManager.saveDefaultReminderSchedule(current.copy(time = parsed))
    }

    suspend fun updateDefaultReminderSchedule(schedule: ReminderSchedule) {
        dataStoreManager.saveDefaultReminderSchedule(schedule)
    }

    suspend fun updateDarkMode(mode: String?) {
        dataStoreManager.saveDarkMode(mode)
    }

    suspend fun updateDynamicColors(enabled: Boolean) {
        dataStoreManager.saveDynamicColors(enabled)
    }

    suspend fun updateAccentColor(colorHex: Long) {
        dataStoreManager.saveAccentColor(colorHex)
    }

    suspend fun updateCompactCards(compact: Boolean) {
        dataStoreManager.saveCompactCards(compact)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStoreManager.saveOnboardingCompleted(completed)
    }
}
