package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyHistorySummary
import com.example.data.DailyRecordEntity
import com.example.data.DateUtils
import com.example.data.PreferencesManager
import com.example.data.ReminderSettings
import com.example.data.ScorecardDatabase
import com.example.data.ScorecardRepository
import com.example.data.SectionDiscrepancy
import com.example.data.SectionId
import com.example.data.TaskEntity
import com.example.data.VerificationResult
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
    val selectedDateKey: String = DateUtils.todayKey(),
    val userName: String = "",
    val tasks: List<TaskEntity> = emptyList(),
    val checkedTaskIds: Set<Long> = emptySet(),
    val manualSubtotals: Map<SectionId, String> = SectionId.entries.associateWith { "" },
    val manualGrandTotal: String = "",
    val verificationResult: VerificationResult = VerificationResult.Idle,
    val history: List<DailyHistorySummary> = emptyList(),
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val showReminderDialog: Boolean = false,
    val showInAppReminderBanner: Boolean = false,
    val showResetDialog: Boolean = false,
    val editingTask: TaskEntity? = null,
    val addingTaskSection: SectionId? = null,
    val showTaskEditor: Boolean = false,
    val pendingInterstitialAction: InterstitialAction? = null,
    val isExportingImage: Boolean = false,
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

/**
 * Native integration hook analogous to `window.showInterstitialAd()` for Android WebView / AdMob drop-in.
 */
interface InterstitialAdHook {
    fun showInterstitialAd(onCompleted: () -> Unit)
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
                repository.reminderSettingsFlow
            ) { tasks, records, globalName, reminder ->
                savedGlobalUserName = globalName
                val historyItems = records.map { record ->
                    buildHistorySummary(record, tasks)
                }
                Triple(tasks, historyItems, Pair(globalName, reminder))
            }.collect { (tasks, history, nameAndReminder) ->
                val (globalName, reminder) = nameAndReminder
                _uiState.update { current ->
                    current.copy(
                        tasks = tasks,
                        history = history,
                        reminderSettings = reminder,
                        userName = current.userName.ifEmpty { globalName },
                        isLoaded = true
                    )
                }
            }
        }
    }

    private fun buildHistorySummary(
        record: DailyRecordEntity,
        tasks: List<TaskEntity>
    ): DailyHistorySummary {
        val checkedIds = ScorecardRepository.parseCheckedIds(record.checkedTaskIdsJson)
        val subtotals = ScorecardRepository.parseManualSubtotals(record.manualSubtotalsJson)
        val sectionActuals = SectionId.entries.associateWith { section ->
            tasks.filter { it.sectionCode == section.code && it.id in checkedIds }
                .sumOf { it.points }
        }
        val actualTotal = sectionActuals.values.sum()
        val allSubtotalsMatch = SectionId.entries.all { sec ->
            subtotals[sec]?.trim()?.toIntOrNull() == sectionActuals[sec]
        }
        val manualGrand = record.manualGrandTotal.trim().toIntOrNull()
        val verifiedCorrect = (actualTotal > 0 || manualGrand != null) &&
            allSubtotalsMatch &&
            manualGrand == actualTotal

        return DailyHistorySummary(
            dateKey = record.dateKey,
            userName = record.userName,
            checkedCount = tasks.count { it.id in checkedIds },
            actualTotal = actualTotal,
            manualGrandTotal = manualGrand,
            sectionActuals = sectionActuals,
            isVerifiedCorrect = verifiedCorrect,
            updatedAt = record.updatedAt
        )
    }

    private suspend fun loadDateRecord(dateKey: String) {
        val record = repository.getRecord(dateKey)
        if (record != null) {
            val checkedIds = ScorecardRepository.parseCheckedIds(record.checkedTaskIdsJson)
            val subtotals = ScorecardRepository.parseManualSubtotals(record.manualSubtotalsJson)
            _uiState.update {
                it.copy(
                    selectedDateKey = dateKey,
                    userName = record.userName.ifEmpty { savedGlobalUserName },
                    checkedTaskIds = checkedIds,
                    manualSubtotals = subtotals,
                    manualGrandTotal = record.manualGrandTotal,
                    verificationResult = VerificationResult.Idle
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    selectedDateKey = dateKey,
                    userName = savedGlobalUserName,
                    checkedTaskIds = emptySet(),
                    manualSubtotals = SectionId.entries.associateWith { "" },
                    manualGrandTotal = "",
                    verificationResult = VerificationResult.Idle
                )
            }
        }
    }

    private fun persistCurrentRecord() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveRecord(
                dateKey = state.selectedDateKey,
                userName = state.userName,
                checkedIds = state.checkedTaskIds,
                manualSubtotals = state.manualSubtotals,
                manualGrandTotal = state.manualGrandTotal,
                actualGrandTotal = state.actualGrandTotal
            )
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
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
            _messages.emit("रेकॉर्ड हटवले.")
        }
    }

    fun onUserNameChanged(name: String) {
        savedGlobalUserName = name
        _uiState.update { it.copy(userName = name) }
        viewModelScope.launch { repository.saveUserName(name) }
        persistCurrentRecord()
    }

    fun toggleTask(taskId: Long) {
        _uiState.update { current ->
            val next = if (taskId in current.checkedTaskIds) {
                current.checkedTaskIds - taskId
            } else {
                current.checkedTaskIds + taskId
            }
            current.copy(
                checkedTaskIds = next,
                verificationResult = VerificationResult.Idle
            )
        }
        persistCurrentRecord()
    }

    fun onManualSubtotalChanged(section: SectionId, rawInput: String) {
        val sanitized = rawInput.filter { it.isDigit() }.take(3)
        _uiState.update { current ->
            current.copy(
                manualSubtotals = current.manualSubtotals.toMutableMap().apply {
                    put(section, sanitized)
                },
                verificationResult = VerificationResult.Idle
            )
        }
        persistCurrentRecord()
    }

    fun onManualGrandTotalChanged(rawInput: String) {
        val sanitized = rawInput.filter { it.isDigit() }.take(3)
        _uiState.update { current ->
            current.copy(
                manualGrandTotal = sanitized,
                verificationResult = VerificationResult.Idle
            )
        }
        persistCurrentRecord()
    }

    fun verifyTotal() {
        val state = _uiState.value
        val sectionIssues = SectionId.entries.mapNotNull { section ->
            val actual = state.sectionActualScore(section)
            val enteredText = state.manualSubtotals[section].orEmpty().trim()
            val enteredVal = enteredText.toIntOrNull()
            if (enteredVal == actual) {
                null
            } else {
                SectionDiscrepancy(
                    section = section,
                    enteredText = enteredText,
                    enteredValue = enteredVal,
                    actualValue = actual
                )
            }
        }

        val grandActual = state.actualGrandTotal
        val grandText = state.manualGrandTotal.trim()
        val grandEntered = grandText.toIntOrNull()
        val grandMatches = grandEntered == grandActual

        val result = if (sectionIssues.isEmpty() && grandMatches) {
            VerificationResult.ExactMatch(
                grandTotal = grandActual,
                maxPossible = state.maxPossibleTotal
            )
        } else {
            VerificationResult.Mismatch(
                sectionIssues = sectionIssues,
                grandEnteredText = grandText,
                grandEnteredValue = grandEntered,
                grandActualValue = grandActual,
                grandMatches = grandMatches
            )
        }
        _uiState.update { it.copy(verificationResult = result) }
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
        viewModelScope.launch {
            if (existing == null) {
                repository.addCustomTask(section, cleanTitle, points)
                _messages.emit("नवीन कार्य जोडले!")
            } else {
                repository.updateTask(existing, section, cleanTitle, points)
                _messages.emit("कार्य अद्यतनित केले!")
            }
            dismissTaskEditor()
            _uiState.update { it.copy(verificationResult = VerificationResult.Idle) }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
            _uiState.update { current ->
                current.copy(
                    checkedTaskIds = current.checkedTaskIds - task.id,
                    verificationResult = VerificationResult.Idle,
                    showTaskEditor = false,
                    editingTask = null
                )
            }
            persistCurrentRecord()
            _messages.emit("कार्य हटवले.")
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
        viewModelScope.launch {
            repository.deleteRecord(dateKey)
            _uiState.update {
                it.copy(
                    checkedTaskIds = emptySet(),
                    manualSubtotals = SectionId.entries.associateWith { "" },
                    manualGrandTotal = "",
                    verificationResult = VerificationResult.Idle,
                    showResetDialog = false
                )
            }
            _messages.emit("आजचे स्कोअरकार्ड रीसेट केले.")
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
        viewModelScope.launch {
            repository.saveReminderSettings(settings)
            ReminderScheduler.scheduleOrCancel(getApplication(), settings)
            _uiState.update { it.copy(showReminderDialog = false) }
            val msg = if (settings.enabled) {
                "दैनंदिन स्मरणपत्र ${settings.formattedTime()} साठी सेट केले!"
            } else {
                "दैनंदिन स्मरणपत्र बंद केले."
            }
            _messages.emit(msg)
        }
    }

    fun triggerTestReminder() {
        val posted = DailyReminderReceiver.showDailyReminderNotification(getApplication())
        // Always show in-app visual alert fallback so user immediately sees feedback even if OS muted notifications.
        _uiState.update { it.copy(showInAppReminderBanner = true, showReminderDialog = false) }
        viewModelScope.launch {
            if (posted) {
                _messages.emit("चाचणी सूचना पाठवली आहे!")
            } else {
                _messages.emit("सूचना परवानगी नसल्याने अ‍ॅपमधील अलर्ट दाखवला आहे.")
            }
        }
    }

    fun dismissInAppReminderBanner() {
        _uiState.update { it.copy(showInAppReminderBanner = false) }
    }

    // --- Copy / Share / Image Export & Simulated Interstitial Ad Hook ---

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
            manualGrandTotal = state.manualGrandTotal,
            actualGrandTotal = state.actualGrandTotal,
            maxPossible = state.maxPossibleTotal
        )

        when (action) {
            InterstitialAction.CopyScore -> {
                ScorecardExporter.copyToClipboard(getApplication(), report)
                viewModelScope.launch { _messages.emit("कॉपी केले! (Copied!)") }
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
        val grandScore = state.manualGrandTotal.trim().toIntOrNull() ?: state.actualGrandTotal
        _uiState.update { it.copy(isExportingImage = true) }

        viewModelScope.launch {
            val result = ScorecardExporter.exportSummaryImage(
                context = getApplication(),
                userName = state.userName,
                dateKey = state.selectedDateKey,
                sectionScores = state.sectionScoresMap(),
                sectionMaxes = state.sectionMaxesMap(),
                grandScore = grandScore,
                maxPossible = state.maxPossibleTotal
            )
            _uiState.update { it.copy(isExportingImage = false) }
            val msg = when (result) {
                ScorecardExporter.ImageExportResult.SavedToGallery ->
                    "स्कोअरकार्ड इमेज गॅलरीत जतन केली!"
                ScorecardExporter.ImageExportResult.OpenedShareSheet ->
                    "स्कोअरकार्ड इमेज शेअर करण्यासाठी तयार आहे."
                ScorecardExporter.ImageExportResult.Failed ->
                    "इमेज जतन करताना अडचण आली."
            }
            _messages.emit(msg)
        }
    }
}
