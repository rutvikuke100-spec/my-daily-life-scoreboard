package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DailyHistorySummary
import com.example.data.DailyRecordEntity
import com.example.data.DateUtils
import com.example.data.FIXED_MAX_TOTAL
import com.example.data.PreferencesManager
import com.example.data.ReminderSettings
import com.example.data.ScorecardDatabase
import com.example.data.ScorecardRepository
import com.example.data.SectionId
import com.example.data.TaskEntity
import com.example.export.ScorecardExporter
import com.example.reminder.DailyReminderReceiver
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab { TODAY, HISTORY }

sealed class InterstitialAction {
    data object CopyScore : InterstitialAction()
    data object ShareWhatsApp : InterstitialAction()
}

data class ScorecardUiState(
    val activeTab: AppTab = AppTab.TODAY,
    val selectedSectionFilter: SectionId? = null,
    val language: AppLanguage = AppLanguage.MR,
    val selectedDateKey: String = DateUtils.todayKey(),
    val userName: String = "",
    val tasks: List<TaskEntity> = emptyList(),
    val checkedTaskIds: Set<Long> = emptySet(),
    val earnedPointsByTask: Map<Long, Int> = emptyMap(),
    val sectionScores: Map<SectionId, Int> = SectionId.entries.associateWith { 0 },
    val sectionMaxes: Map<SectionId, Int> = SectionId.entries.associateWith { it.defaultMax },
    val actualGrandTotal: Int = 0,
    val maxPossibleTotal: Int = FIXED_MAX_TOTAL,
    val completedTasksCount: Int = 0,
    val totalTasksCount: Int = 0,
    val history: List<DailyHistorySummary> = emptyList(),
    val streakDays: Int = 0,
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val showNameDialog: Boolean = false,
    val showReminderDialog: Boolean = false,
    val showInAppReminderBanner: Boolean = false,
    val showResetDialog: Boolean = false,
    val editingTask: TaskEntity? = null,
    val addingTaskSection: SectionId? = null,
    val showTaskEditor: Boolean = false,
    val customSectionTitles: Map<SectionId, String> = emptyMap(),
    val editingSectionTitle: SectionId? = null,
    val showSectionTitleEditor: Boolean = false,
    val pendingInterstitialAction: InterstitialAction? = null,
    val isSavingRecord: Boolean = false,
    val isExportingImage: Boolean = false,
    val isSharingCard: Boolean = false,
    val isLoaded: Boolean = false
) {
    fun tasksForSection(section: SectionId): List<TaskEntity> =
        tasks.filter { it.sectionCode == section.code }

    fun taskEarnedPoints(taskId: Long): Int = earnedPointsByTask[taskId] ?: 0

    fun sectionActualScore(section: SectionId): Int = sectionScores[section] ?: 0

    fun sectionMaxScore(section: SectionId): Int = section.defaultMax

    fun sectionScoresMap(): Map<SectionId, Int> = sectionScores

    fun sectionMaxesMap(): Map<SectionId, Int> = SectionId.entries.associateWith { it.defaultMax }

    fun recomputeDerived(
        newTasks: List<TaskEntity> = tasks,
        newCheckedIds: Set<Long> = checkedTaskIds,
        newEarnedPoints: Map<Long, Int> = earnedPointsByTask
    ): ScorecardUiState {
        val sanitizedEarned = if (newTasks.isEmpty()) {
            newEarnedPoints
        } else {
            buildMap {
                newTasks.forEach { task ->
                    val raw = newEarnedPoints[task.id] ?: 0
                    val clamped = raw.coerceIn(0, task.points)
                    if (clamped > 0) put(task.id, clamped)
                }
            }
        }

        val sanitizedChecked = if (newTasks.isEmpty()) {
            newCheckedIds
        } else {
            sanitizedEarned.keys
        }

        val scores = SectionId.entries.associateWith { sec ->
            newTasks.filter { it.sectionCode == sec.code }
                .sumOf { sanitizedEarned[it.id] ?: 0 }
        }
        // Keep section maximums and grand total maximum strictly fixed at their original totals (75)
        val fixedMaxes = SectionId.entries.associateWith { it.defaultMax }
        val grand = scores.values.sum()
        val doneCount = newTasks.count { (sanitizedEarned[it.id] ?: 0) > 0 }

        return copy(
            tasks = newTasks,
            checkedTaskIds = sanitizedChecked,
            earnedPointsByTask = sanitizedEarned,
            sectionScores = scores,
            sectionMaxes = fixedMaxes,
            actualGrandTotal = grand,
            maxPossibleTotal = FIXED_MAX_TOTAL,
            completedTasksCount = doneCount,
            totalTasksCount = newTasks.size
        )
    }
}

class ScorecardViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ScorecardDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = ScorecardRepository(database.scorecardDao(), prefs)

    private val _uiState = MutableStateFlow(ScorecardUiState())
    val uiState: StateFlow<ScorecardUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var savedGlobalUserName: String = ""
    private var latestHistoryByDate: Map<String, Int> = emptyMap()
    private var pendingLegacyCheckedIds: Set<Long>? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultTasksSeeded()
            observeData()
            loadDateRecord(DateUtils.todayKey())
        }
    }

    private fun observeData() {
        viewModelScope.launch {
            val dataFlow = combine(
                repository.allTasks,
                repository.allRecords
            ) { tasks, records -> Pair(tasks, records) }

            val prefsFlow = combine(
                repository.userNameFlow,
                repository.reminderSettingsFlow,
                repository.languageFlow,
                repository.sectionTitlesFlow
            ) { globalName, reminder, language, sectionTitles ->
                PrefsBundle(globalName, reminder, language, sectionTitles)
            }

            combine(dataFlow, prefsFlow) { (tasks, records), prefsBundle ->
                savedGlobalUserName = prefsBundle.userName
                val historyItems = records
                    .sortedByDescending { it.dateKey }
                    .map { record -> buildHistorySummary(record, tasks) }
                latestHistoryByDate = historyItems.associate { it.dateKey to it.actualTotal }
                Quad(tasks, historyItems, latestHistoryByDate, prefsBundle)
            }.collect { (tasks, history, historyTotals, prefsBundle) ->
                _uiState.update { current ->
                    val hydratedEarned = pendingLegacyCheckedIds?.takeIf { tasks.isNotEmpty() }?.let { legacyIds ->
                        pendingLegacyCheckedIds = null
                        buildMap {
                            tasks.forEach { task ->
                                if (task.id in legacyIds) put(task.id, task.points)
                            }
                        }
                    } ?: current.earnedPointsByTask

                    val updated = current.recomputeDerived(
                        newTasks = tasks,
                        newCheckedIds = current.checkedTaskIds,
                        newEarnedPoints = hydratedEarned
                    )
                    updated.copy(
                        history = history,
                        streakDays = computeStreakDays(
                            historyTotals = historyTotals,
                            activeDateKey = updated.selectedDateKey,
                            activeScore = updated.actualGrandTotal
                        ),
                        reminderSettings = prefsBundle.reminderSettings,
                        language = prefsBundle.language,
                        customSectionTitles = prefsBundle.sectionTitles,
                        userName = current.userName.ifEmpty { prefsBundle.userName },
                        isLoaded = true
                    )
                }
            }
        }
    }

    private data class PrefsBundle(
        val userName: String,
        val reminderSettings: ReminderSettings,
        val language: AppLanguage,
        val sectionTitles: Map<SectionId, String>
    )

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private fun buildHistorySummary(
        record: DailyRecordEntity,
        tasks: List<TaskEntity>
    ): DailyHistorySummary {
        val checkedIds = ScorecardRepository.parseCheckedIds(record.checkedTaskIdsJson)
        val savedEarnedMap = ScorecardRepository.parseTaskEarnedPoints(record.manualSubtotalsJson)
        val savedSubtotals = ScorecardRepository.parseManualSubtotals(record.manualSubtotalsJson)
        val sectionActuals = SectionId.entries.associateWith { section ->
            if (savedEarnedMap != null) {
                tasks.filter { it.sectionCode == section.code }
                    .sumOf { (savedEarnedMap[it.id] ?: 0).coerceIn(0, it.points) }
            } else {
                val liveValue = tasks.filter { it.sectionCode == section.code && it.id in checkedIds }
                    .sumOf { it.points }
                savedSubtotals[section]?.toIntOrNull() ?: liveValue
            }
        }
        val actualTotal = if (record.dateKey == _uiState.value.selectedDateKey || savedEarnedMap != null) {
            sectionActuals.values.sum()
        } else {
            record.actualGrandTotal.takeIf { it > 0 } ?: sectionActuals.values.sum()
        }
        val checkedCount = if (savedEarnedMap != null) {
            tasks.count { (savedEarnedMap[it.id] ?: 0) > 0 }
        } else {
            tasks.count { it.id in checkedIds }
        }

        return DailyHistorySummary(
            dateKey = record.dateKey,
            userName = record.userName,
            checkedCount = checkedCount,
            actualTotal = actualTotal,
            sectionActuals = sectionActuals,
            isStreakDay = actualTotal >= STREAK_THRESHOLD,
            updatedAt = record.updatedAt
        )
    }

    private fun computeStreakDays(
        historyTotals: Map<String, Int>,
        activeDateKey: String,
        activeScore: Int
    ): Int {
        val totals = historyTotals.toMutableMap()
        totals[activeDateKey] = activeScore

        val todayKey = DateUtils.todayKey()
        val todayScore = totals[todayKey] ?: 0
        var cursor = if (todayScore >= STREAK_THRESHOLD) {
            todayKey
        } else {
            DateUtils.shiftDateKey(todayKey, -1)
        }

        var streak = 0
        while ((totals[cursor] ?: 0) >= STREAK_THRESHOLD) {
            streak++
            cursor = DateUtils.shiftDateKey(cursor, -1)
        }
        return streak
    }

    private suspend fun loadDateRecord(dateKey: String) {
        val record = repository.getRecord(dateKey)
        val checkedIds = record?.let { ScorecardRepository.parseCheckedIds(it.checkedTaskIdsJson) }
            ?: emptySet()
        val parsedEarned = record?.let { ScorecardRepository.parseTaskEarnedPoints(it.manualSubtotalsJson) }
        val name = record?.userName?.ifEmpty { savedGlobalUserName } ?: savedGlobalUserName

        _uiState.update { current ->
            val earnedMap = when {
                parsedEarned != null -> {
                    pendingLegacyCheckedIds = null
                    parsedEarned
                }
                checkedIds.isNotEmpty() && current.tasks.isEmpty() -> {
                    pendingLegacyCheckedIds = checkedIds
                    emptyMap()
                }
                checkedIds.isNotEmpty() -> {
                    pendingLegacyCheckedIds = null
                    buildMap {
                        current.tasks.forEach { task ->
                            if (task.id in checkedIds) put(task.id, task.points)
                        }
                    }
                }
                else -> {
                    pendingLegacyCheckedIds = null
                    emptyMap()
                }
            }
            val updated = current.recomputeDerived(
                newTasks = current.tasks,
                newCheckedIds = checkedIds,
                newEarnedPoints = earnedMap
            )
            updated.copy(
                selectedDateKey = dateKey,
                userName = name,
                streakDays = computeStreakDays(latestHistoryByDate, dateKey, updated.actualGrandTotal)
            )
        }
    }

    private fun persistCurrentRecord() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveRecord(
                dateKey = state.selectedDateKey,
                userName = state.userName,
                checkedIds = state.checkedTaskIds,
                sectionTotals = state.sectionScores,
                actualGrandTotal = state.actualGrandTotal,
                taskEarnedPoints = state.earnedPointsByTask
            )
        }
    }

    fun saveTodaysRecord() {
        if (_uiState.value.isSavingRecord) return
        val state = _uiState.value.recomputeDerived()
        _uiState.update { it.copy(isSavingRecord = true) }
        viewModelScope.launch {
            repository.saveRecord(
                dateKey = state.selectedDateKey,
                userName = state.userName,
                checkedIds = state.checkedTaskIds,
                sectionTotals = state.sectionScores,
                actualGrandTotal = state.actualGrandTotal,
                taskEarnedPoints = state.earnedPointsByTask
            )
            latestHistoryByDate = latestHistoryByDate.toMutableMap().apply {
                put(state.selectedDateKey, state.actualGrandTotal)
            }
            _uiState.update { current ->
                current.copy(
                    isSavingRecord = false,
                    streakDays = computeStreakDays(
                        latestHistoryByDate,
                        current.selectedDateKey,
                        current.actualGrandTotal
                    )
                )
            }
            val msg = if (state.language == AppLanguage.MR) {
                "आजचा स्कोर मागील रेकॉर्डमध्ये सेव्ह झाला आहे! ✅"
            } else {
                "Today's score has been saved to History! ✅"
            }
            _messages.emit(msg)
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectSectionFilter(section: SectionId?) {
        _uiState.update { it.copy(selectedSectionFilter = section) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.MR) AppLanguage.EN else AppLanguage.MR
        _uiState.update { it.copy(language = next) }
        viewModelScope.launch { repository.saveLanguage(next) }
    }

    fun shiftDate(days: Int) {
        val newKey = DateUtils.shiftDateKey(_uiState.value.selectedDateKey, days)
        viewModelScope.launch { loadDateRecord(newKey) }
    }

    fun openHistoryDate(dateKey: String) {
        viewModelScope.launch {
            loadDateRecord(dateKey)
            _uiState.update { it.copy(activeTab = AppTab.TODAY) }
        }
    }

    fun deleteHistoryRecord(dateKey: String) {
        viewModelScope.launch {
            repository.deleteRecord(dateKey)
            if (dateKey == _uiState.value.selectedDateKey) {
                loadDateRecord(dateKey)
            }
            val msg = if (_uiState.value.language == AppLanguage.MR) "रेकॉर्ड हटवले." else "Record deleted."
            _messages.emit(msg)
        }
    }

    // --- Compact Greeting / Edit Name Dialog ---

    fun openNameDialog() {
        _uiState.update { it.copy(showNameDialog = true) }
    }

    fun dismissNameDialog() {
        _uiState.update { it.copy(showNameDialog = false) }
    }

    fun saveUserName(rawName: String) {
        val clean = rawName.trim()
        savedGlobalUserName = clean
        _uiState.update { it.copy(userName = clean, showNameDialog = false) }
        viewModelScope.launch { repository.saveUserName(clean) }
        persistCurrentRecord()
    }

    // --- Automatic Score Calculation on Task Toggle & Inline Point Adjustment ---

    fun toggleTask(taskId: Long) {
        _uiState.update { current ->
            val task = current.tasks.firstOrNull { it.id == taskId } ?: return@update current
            val currentEarned = current.earnedPointsByTask[taskId] ?: 0
            val nextEarnedMap = current.earnedPointsByTask.toMutableMap().apply {
                if (currentEarned > 0) {
                    remove(taskId)
                } else {
                    put(taskId, task.points)
                }
            }
            val updated = current.recomputeDerived(
                newTasks = current.tasks,
                newCheckedIds = nextEarnedMap.keys,
                newEarnedPoints = nextEarnedMap
            )
            updated.copy(
                streakDays = computeStreakDays(
                    latestHistoryByDate,
                    updated.selectedDateKey,
                    updated.actualGrandTotal
                )
            )
        }
        persistCurrentRecord()
    }

    fun adjustTaskPoints(taskId: Long, delta: Int) {
        var changed = false
        _uiState.update { current ->
            val task = current.tasks.firstOrNull { it.id == taskId } ?: return@update current
            val currentEarned = current.earnedPointsByTask[taskId] ?: 0
            val newEarned = (currentEarned + delta).coerceIn(0, task.points)
            if (newEarned == currentEarned) return@update current
            changed = true
            val nextEarnedMap = current.earnedPointsByTask.toMutableMap().apply {
                if (newEarned > 0) {
                    put(taskId, newEarned)
                } else {
                    remove(taskId)
                }
            }
            val updated = current.recomputeDerived(
                newTasks = current.tasks,
                newCheckedIds = nextEarnedMap.keys,
                newEarnedPoints = nextEarnedMap
            )
            updated.copy(
                streakDays = computeStreakDays(
                    latestHistoryByDate,
                    updated.selectedDateKey,
                    updated.actualGrandTotal
                )
            )
        }
        if (changed) {
            persistCurrentRecord()
        }
    }

    // --- Custom Category Titles ---

    fun openEditSectionTitleDialog(section: SectionId) {
        _uiState.update {
            it.copy(
                editingSectionTitle = section,
                showSectionTitleEditor = true
            )
        }
    }

    fun dismissSectionTitleEditor() {
        _uiState.update {
            it.copy(
                showSectionTitleEditor = false,
                editingSectionTitle = null
            )
        }
    }

    fun saveSectionTitle(section: SectionId, rawTitle: String) {
        val clean = rawTitle.trim()
        val lang = _uiState.value.language
        _uiState.update { current ->
            val updatedTitles = current.customSectionTitles.toMutableMap().apply {
                put(section, clean)
            }
            current.copy(
                customSectionTitles = updatedTitles,
                showSectionTitleEditor = false,
                editingSectionTitle = null
            )
        }
        viewModelScope.launch {
            repository.saveSectionTitle(section, clean)
            _messages.emit(
                if (lang == AppLanguage.MR) "विभागाचे नाव जतन केले!" else "Category title saved!"
            )
        }
    }

    // --- Custom Tasks CRUD ---

    fun openAddTaskDialog(section: SectionId) {
        _uiState.update {
            it.copy(
                editingTask = null,
                addingTaskSection = section,
                showTaskEditor = true
            )
        }
    }

    fun openEditTaskDialog(task: TaskEntity) {
        _uiState.update {
            it.copy(
                editingTask = task,
                addingTaskSection = SectionId.fromCode(task.sectionCode),
                showTaskEditor = true
            )
        }
    }

    fun dismissTaskEditor() {
        _uiState.update {
            it.copy(
                showTaskEditor = false,
                editingTask = null,
                addingTaskSection = null
            )
        }
    }

    fun saveTask(section: SectionId, title: String, points: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val clampedPoints = points.coerceIn(1, 99)
        val existing = _uiState.value.editingTask
        val lang = _uiState.value.language
        viewModelScope.launch {
            if (existing == null) {
                repository.addCustomTask(section, cleanTitle, clampedPoints)
                _messages.emit(if (lang == AppLanguage.MR) "नवीन कार्य जोडले!" else "Task added!")
            } else {
                repository.updateTask(existing, section, cleanTitle, clampedPoints)
                _uiState.update { current ->
                    val replacedTasks = current.tasks.map { task ->
                        if (task.id == existing.id) {
                            task.copy(
                                sectionCode = section.code,
                                title = cleanTitle,
                                points = clampedPoints
                            )
                        } else {
                            task
                        }
                    }
                    val updatedEarned = current.earnedPointsByTask.toMutableMap().apply {
                        val existingEarned = get(existing.id)
                        if (existingEarned != null) {
                            val clamped = existingEarned.coerceIn(0, clampedPoints)
                            if (clamped > 0) put(existing.id, clamped) else remove(existing.id)
                        }
                    }
                    val updated = current.recomputeDerived(
                        newTasks = replacedTasks,
                        newCheckedIds = updatedEarned.keys,
                        newEarnedPoints = updatedEarned
                    )
                    updated.copy(
                        streakDays = computeStreakDays(
                            latestHistoryByDate,
                            updated.selectedDateKey,
                            updated.actualGrandTotal
                        )
                    )
                }
                persistCurrentRecord()
                _messages.emit(if (lang == AppLanguage.MR) "कार्य अद्यतनित केले!" else "Task updated!")
            }
            dismissTaskEditor()
        }
    }

    fun deleteTask(task: TaskEntity) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            repository.deleteTask(task.id)
            _uiState.update { current ->
                val remainingEarned = current.earnedPointsByTask - task.id
                val remainingTasks = current.tasks.filterNot { it.id == task.id }
                val updated = current.recomputeDerived(
                    newTasks = remainingTasks,
                    newCheckedIds = remainingEarned.keys,
                    newEarnedPoints = remainingEarned
                )
                updated.copy(
                    streakDays = computeStreakDays(
                        latestHistoryByDate,
                        updated.selectedDateKey,
                        updated.actualGrandTotal
                    ),
                    showTaskEditor = false,
                    editingTask = null
                )
            }
            persistCurrentRecord()
            _messages.emit(if (lang == AppLanguage.MR) "कार्य हटवले." else "Task deleted.")
        }
    }

    // --- Reset Today ---

    fun showResetConfirmation() {
        _uiState.update { it.copy(showResetDialog = true) }
    }

    fun dismissResetConfirmation() {
        _uiState.update { it.copy(showResetDialog = false) }
    }

    fun confirmResetToday() {
        val dateKey = _uiState.value.selectedDateKey
        val lang = _uiState.value.language
        viewModelScope.launch {
            repository.deleteRecord(dateKey)
            _uiState.update { current ->
                val updated = current.recomputeDerived(
                    newTasks = current.tasks,
                    newCheckedIds = emptySet(),
                    newEarnedPoints = emptyMap()
                )
                updated.copy(
                    streakDays = computeStreakDays(latestHistoryByDate - dateKey, dateKey, 0),
                    showResetDialog = false
                )
            }
            _messages.emit(
                if (lang == AppLanguage.MR) "आजचे स्कोअरकार्ड रीसेट केले."
                else "Today's scorecard reset."
            )
        }
    }

    // --- Reminders ---

    fun openReminderDialog() {
        _uiState.update { it.copy(showReminderDialog = true) }
    }

    fun dismissReminderDialog() {
        _uiState.update { it.copy(showReminderDialog = false) }
    }

    fun saveReminderSettings(settings: ReminderSettings) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            repository.saveReminderSettings(settings)
            ReminderScheduler.scheduleOrCancel(getApplication(), settings)
            _uiState.update { it.copy(showReminderDialog = false) }
            val msg = when {
                settings.enabled && lang == AppLanguage.MR ->
                    "दैनंदिन स्मरणपत्र ${settings.formattedTime()} साठी सेट केले!"
                settings.enabled ->
                    "Daily reminder set for ${settings.formattedTime()}!"
                lang == AppLanguage.MR ->
                    "दैनंदिन स्मरणपत्र बंद केले."
                else -> "Daily reminder turned off."
            }
            _messages.emit(msg)
        }
    }

    fun triggerTestReminder() {
        val lang = _uiState.value.language
        val posted = DailyReminderReceiver.showDailyReminderNotification(getApplication())
        _uiState.update { it.copy(showInAppReminderBanner = true, showReminderDialog = false) }
        viewModelScope.launch {
            val msg = when {
                posted && lang == AppLanguage.MR -> "चाचणी सूचना पाठवली आहे!"
                posted -> "Test notification sent!"
                lang == AppLanguage.MR -> "सूचना परवानगी नसल्याने अ‍ॅपमधील अलर्ट दाखवला आहे."
                else -> "Showing in-app reminder alert."
            }
            _messages.emit(msg)
        }
    }

    fun dismissInAppReminderBanner() {
        _uiState.update { it.copy(showInAppReminderBanner = false) }
    }

    // --- Copy / Share / Summary Card Image Export ---

    fun shareTodaysCardFromHeader() {
        if (_uiState.value.isSharingCard) return
        val state = _uiState.value
        val report = ScorecardExporter.buildReportText(
            userName = state.userName,
            dateKey = state.selectedDateKey,
            sectionScores = state.sectionScoresMap(),
            sectionMaxes = state.sectionMaxesMap(),
            grandTotal = state.actualGrandTotal,
            maxPossible = state.maxPossibleTotal,
            streakDays = state.streakDays,
            language = state.language,
            customSectionTitles = state.customSectionTitles
        )
        _uiState.update { it.copy(isSharingCard = true) }
        viewModelScope.launch {
            val res = ScorecardExporter.shareSummaryCardImage(
                context = getApplication(),
                userName = state.userName,
                dateKey = state.selectedDateKey,
                sectionScores = state.sectionScoresMap(),
                sectionMaxes = state.sectionMaxesMap(),
                grandScore = state.actualGrandTotal,
                maxPossible = state.maxPossibleTotal,
                streakDays = state.streakDays,
                language = state.language,
                captionText = report,
                customSectionTitles = state.customSectionTitles
            )
            _uiState.update { it.copy(isSharingCard = false) }
            if (res == ScorecardExporter.ImageExportResult.Failed) {
                _messages.emit(
                    if (state.language == AppLanguage.MR) "कार्ड शेअर करताना अडचण आली."
                    else "Could not share card."
                )
            }
        }
    }

    fun requestCopyScoreWithAd() {
        _uiState.update { it.copy(pendingInterstitialAction = InterstitialAction.CopyScore) }
    }

    fun requestShareWhatsAppWithAd() {
        _uiState.update { it.copy(pendingInterstitialAction = InterstitialAction.ShareWhatsApp) }
    }

    fun completeInterstitialAction() {
        val action = _uiState.value.pendingInterstitialAction
        _uiState.update { it.copy(pendingInterstitialAction = null) }
        val state = _uiState.value
        val report = ScorecardExporter.buildReportText(
            userName = state.userName,
            dateKey = state.selectedDateKey,
            sectionScores = state.sectionScoresMap(),
            sectionMaxes = state.sectionMaxesMap(),
            grandTotal = state.actualGrandTotal,
            maxPossible = state.maxPossibleTotal,
            streakDays = state.streakDays,
            language = state.language,
            customSectionTitles = state.customSectionTitles
        )

        when (action) {
            InterstitialAction.CopyScore -> {
                ScorecardExporter.copyToClipboard(getApplication(), report)
                viewModelScope.launch {
                    _messages.emit(
                        if (state.language == AppLanguage.MR) "कॉपी केले! (Copied!)" else "Copied to clipboard!"
                    )
                }
            }
            InterstitialAction.ShareWhatsApp -> {
                ScorecardExporter.shareOnWhatsApp(getApplication(), report)
            }
            null -> Unit
        }
    }

    fun downloadScorecardImage() {
        if (_uiState.value.isExportingImage) return
        val state = _uiState.value
        _uiState.update { it.copy(isExportingImage = true) }

        viewModelScope.launch {
            val result = ScorecardExporter.exportSummaryImage(
                context = getApplication(),
                userName = state.userName,
                dateKey = state.selectedDateKey,
                sectionScores = state.sectionScoresMap(),
                sectionMaxes = state.sectionMaxesMap(),
                grandScore = state.actualGrandTotal,
                maxPossible = state.maxPossibleTotal,
                streakDays = state.streakDays,
                language = state.language,
                customSectionTitles = state.customSectionTitles
            )
            _uiState.update { it.copy(isExportingImage = false) }
            val msg = when (result) {
                ScorecardExporter.ImageExportResult.SavedToGallery ->
                    if (state.language == AppLanguage.MR) "स्कोअरकार्ड इमेज गॅलरीत जतन केली!"
                    else "Scorecard image saved to Gallery!"
                ScorecardExporter.ImageExportResult.OpenedShareSheet ->
                    if (state.language == AppLanguage.MR) "स्कोअरकार्ड इमेज शेअर करण्यासाठी तयार आहे."
                    else "Scorecard image ready to share."
                ScorecardExporter.ImageExportResult.Failed ->
                    if (state.language == AppLanguage.MR) "इमेज जतन करताना अडचण आली."
                    else "Failed to save image."
            }
            _messages.emit(msg)
        }
    }

    companion object {
        const val STREAK_THRESHOLD = 50
    }
}
