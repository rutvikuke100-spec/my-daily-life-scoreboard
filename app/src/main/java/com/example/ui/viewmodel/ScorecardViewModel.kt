package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DailyHistorySummary
import com.example.data.DailyRecordEntity
import com.example.data.DateUtils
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
    val pendingInterstitialAction: InterstitialAction? = null,
    val isExportingImage: Boolean = false,
    val isSharingCard: Boolean = false,
    val isLoaded: Boolean = false
) {
    fun tasksForSection(section: SectionId): List<TaskEntity> =
        tasks.filter { it.sectionCode == section.code }

    fun sectionActualScore(section: SectionId): Int =
        tasksForSection(section)
            .filter { it.id in checkedTaskIds }
            .sumOf { it.points }

    fun sectionMaxScore(section: SectionId): Int =
        tasksForSection(section).sumOf { it.points }

    val actualGrandTotal: Int
        get() = tasks.filter { it.id in checkedTaskIds }.sumOf { it.points }

    val maxPossibleTotal: Int
        get() = tasks.sumOf { it.points }.let { if (it == 0) 75 else it }

    val completedTasksCount: Int
        get() = tasks.count { it.id in checkedTaskIds }

    val totalTasksCount: Int
        get() = tasks.size

    fun sectionScoresMap(): Map<SectionId, Int> =
        SectionId.entries.associateWith { sectionActualScore(it) }

    fun sectionMaxesMap(): Map<SectionId, Int> =
        SectionId.entries.associateWith { sectionMaxScore(it) }
}

class ScorecardViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ScorecardDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = ScorecardRepository(database.scorecardDao(), prefs)

    private val _uiState = MutableStateFlow(ScorecardUiState())
    val uiState: StateFlow<ScorecardUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var savedGlobalUserName: String = ""
    private var latestHistoryByDate: Map<String, Int> = emptyMap()

    init {
        viewModelScope.launch {
            repository.ensureDefaultTasksSeeded()
            observeData()
            loadDateRecord(DateUtils.todayKey())
        }
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                repository.allTasks,
                repository.allRecords,
                repository.userNameFlow,
                repository.reminderSettingsFlow,
                repository.languageFlow
            ) { tasks, records, globalName, reminder, language ->
                savedGlobalUserName = globalName
                val historyItems = records.map { record ->
                    buildHistorySummary(record, tasks)
                }
                latestHistoryByDate = historyItems.associate { it.dateKey to it.actualTotal }
                val streak = computeStreakDays(
                    historyTotals = latestHistoryByDate,
                    activeDateKey = _uiState.value.selectedDateKey,
                    activeScore = tasks.filter { it.id in _uiState.value.checkedTaskIds }.sumOf { it.points }
                )
                Quad(tasks, historyItems, streak, Triple(globalName, reminder, language))
            }.collect { (tasks, history, streak, prefsTuple) ->
                val (globalName, reminder, language) = prefsTuple
                _uiState.update { current ->
                    current.copy(
                        tasks = tasks,
                        history = history,
                        streakDays = streak,
                        reminderSettings = reminder,
                        language = language,
                        userName = current.userName.ifEmpty { globalName },
                        isLoaded = true
                    )
                }
            }
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private fun buildHistorySummary(
        record: DailyRecordEntity,
        tasks: List<TaskEntity>
    ): DailyHistorySummary {
        val checkedIds = ScorecardRepository.parseCheckedIds(record.checkedTaskIdsJson)
        val sectionActuals = SectionId.entries.associateWith { section ->
            tasks.filter { it.sectionCode == section.code && it.id in checkedIds }
                .sumOf { it.points }
        }
        val actualTotal = sectionActuals.values.sum()

        return DailyHistorySummary(
            dateKey = record.dateKey,
            userName = record.userName,
            checkedCount = tasks.count { it.id in checkedIds },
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
        val name = record?.userName?.ifEmpty { savedGlobalUserName } ?: savedGlobalUserName

        _uiState.update { current ->
            val score = current.tasks.filter { it.id in checkedIds }.sumOf { it.points }
            current.copy(
                selectedDateKey = dateKey,
                userName = name,
                checkedTaskIds = checkedIds,
                streakDays = computeStreakDays(latestHistoryByDate, dateKey, score)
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
                sectionTotals = state.sectionScoresMap(),
                actualGrandTotal = state.actualGrandTotal
            )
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

    // --- Automatic Score Calculation on Task Toggle ---

    fun toggleTask(taskId: Long) {
        _uiState.update { current ->
            val next = if (taskId in current.checkedTaskIds) {
                current.checkedTaskIds - taskId
            } else {
                current.checkedTaskIds + taskId
            }
            val newScore = current.tasks.filter { it.id in next }.sumOf { it.points }
            current.copy(
                checkedTaskIds = next,
                streakDays = computeStreakDays(latestHistoryByDate, current.selectedDateKey, newScore)
            )
        }
        persistCurrentRecord()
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
        val existing = _uiState.value.editingTask
        val lang = _uiState.value.language
        viewModelScope.launch {
            if (existing == null) {
                repository.addCustomTask(section, cleanTitle, points)
                _messages.emit(if (lang == AppLanguage.MR) "नवीन कार्य जोडले!" else "Task added!")
            } else {
                repository.updateTask(existing, section, cleanTitle, points)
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
                val remainingChecked = current.checkedTaskIds - task.id
                val remainingTasks = current.tasks.filterNot { it.id == task.id }
                val newScore = remainingTasks.filter { it.id in remainingChecked }.sumOf { it.points }
                current.copy(
                    checkedTaskIds = remainingChecked,
                    streakDays = computeStreakDays(latestHistoryByDate, current.selectedDateKey, newScore),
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
            _uiState.update {
                it.copy(
                    checkedTaskIds = emptySet(),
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
            language = state.language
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
                captionText = report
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
            language = state.language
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
                language = state.language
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
