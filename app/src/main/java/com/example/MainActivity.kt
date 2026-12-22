package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.data.SectionId
import com.example.ui.components.EditCategoryTitleDialog
import com.example.ui.components.EditNameDialog
import com.example.ui.components.InAppReminderBanner
import com.example.ui.components.InterstitialAdDialog
import com.example.ui.components.ReminderDialog
import com.example.ui.components.ScorecardTopBar
import com.example.ui.components.SplashScreen
import com.example.ui.components.TaskEditorDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.TodayScorecardScreen
import com.example.ui.theme.ScorecardTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ScorecardViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScorecardTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }

                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 520),
                    label = "splash_to_dashboard"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onTimeout = { showSplash = false })
                    } else {
                        ScorecardApp()
                    }
                }
            }
        }
    }
}

@Composable
fun ScorecardApp(
    viewModel: ScorecardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lang = uiState.language

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = uiState.activeTab == AppTab.HISTORY) {
        viewModel.selectTab(AppTab.TODAY)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                ScorecardTopBar(
                    language = lang,
                    reminderSettings = uiState.reminderSettings,
                    isSharingCard = uiState.isSharingCard,
                    onLanguageToggle = viewModel::toggleLanguage,
                    onShareCardClick = viewModel::shareTodaysCardFromHeader,
                    onReminderClick = viewModel::openReminderDialog
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InAppReminderBanner(
                    visible = uiState.showInAppReminderBanner,
                    language = lang,
                    onDismiss = viewModel::dismissInAppReminderBanner
                )
            }
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0)
                    ) {
                        val todayLabel = if (lang == AppLanguage.MR) "डॅशबोर्ड" else "Dashboard"
                        val analyticsLabel = if (lang == AppLanguage.MR) "मागील रेकॉर्ड" else "Analytics"

                        NavigationBarItem(
                            selected = uiState.activeTab == AppTab.TODAY,
                            onClick = { viewModel.selectTab(AppTab.TODAY) },
                            modifier = Modifier.testTag("nav_tab_today"),
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == AppTab.TODAY) {
                                        Icons.Rounded.Dashboard
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = if (lang == AppLanguage.MR) "डॅशबोर्ड (आजचा दिवस)" else "Dashboard (Today)"
                                )
                            },
                            label = {
                                Text(
                                    text = todayLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )

                        NavigationBarItem(
                            selected = uiState.activeTab == AppTab.HISTORY,
                            onClick = { viewModel.selectTab(AppTab.HISTORY) },
                            modifier = Modifier.testTag("nav_tab_history"),
                            icon = {
                                Icon(
                                    imageVector = if (uiState.activeTab == AppTab.HISTORY) {
                                        Icons.Rounded.Analytics
                                    } else {
                                        Icons.Outlined.Analytics
                                    },
                                    contentDescription = if (lang == AppLanguage.MR) "मागील रेकॉर्ड (Analytics)" else "History (Analytics)"
                                )
                            },
                            label = {
                                Text(
                                    text = analyticsLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = uiState.activeTab,
            animationSpec = tween(220),
            label = "tab_crossfade"
        ) { tab ->
            when (tab) {
                AppTab.TODAY -> TodayScorecardScreen(
                    uiState = uiState,
                    onGreetingClick = viewModel::openNameDialog,
                    onPreviousDay = { viewModel.shiftDate(-1) },
                    onNextDay = { viewModel.shiftDate(1) },
                    onSelectFilter = viewModel::selectSectionFilter,
                    onToggleTask = viewModel::toggleTask,
                    onAdjustTaskPoints = viewModel::adjustTaskPoints,
                    onAddTaskClick = viewModel::openAddTaskDialog,
                    onEditTaskClick = viewModel::openEditTaskDialog,
                    onEditSectionTitleClick = viewModel::openEditSectionTitleDialog,
                    onSaveRecordClick = viewModel::saveTodaysRecord,
                    onCopyScoreClick = viewModel::requestCopyScoreWithAd,
                    onShareWhatsAppClick = viewModel::requestShareWhatsAppWithAd,
                    onDownloadImageClick = viewModel::downloadScorecardImage,
                    onResetTodayClick = viewModel::showResetConfirmation,
                    modifier = Modifier.padding(innerPadding)
                )

                AppTab.HISTORY -> HistoryScreen(
                    history = uiState.history,
                    streakDays = uiState.streakDays,
                    maxPossibleTotal = uiState.maxPossibleTotal,
                    language = lang,
                    onOpenDate = viewModel::openHistoryDate,
                    onDeleteDate = viewModel::deleteHistoryRecord,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    if (uiState.showNameDialog) {
        EditNameDialog(
            initialName = uiState.userName,
            language = lang,
            onDismiss = viewModel::dismissNameDialog,
            onSave = viewModel::saveUserName
        )
    }

    if (uiState.showTaskEditor) {
        TaskEditorDialog(
            initialTask = uiState.editingTask,
            defaultSection = uiState.addingTaskSection ?: SectionId.A,
            language = lang,
            onDismiss = viewModel::dismissTaskEditor,
            onSave = viewModel::saveTask,
            onDelete = viewModel::deleteTask
        )
    }

    val editingSection = uiState.editingSectionTitle
    if (uiState.showSectionTitleEditor && editingSection != null) {
        EditCategoryTitleDialog(
            section = editingSection,
            initialTitle = uiState.customSectionTitles[editingSection].orEmpty(),
            language = lang,
            onDismiss = viewModel::dismissSectionTitleEditor,
            onSave = { newTitle -> viewModel.saveSectionTitle(editingSection, newTitle) }
        )
    }

    if (uiState.showReminderDialog) {
        ReminderDialog(
            initialSettings = uiState.reminderSettings,
            language = lang,
            onDismiss = viewModel::dismissReminderDialog,
            onSave = viewModel::saveReminderSettings,
            onTestReminder = viewModel::triggerTestReminder
        )
    }

    if (uiState.showResetDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissResetConfirmation,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (lang == AppLanguage.MR) "आजचे स्कोअरकार्ड रीसेट करायचे?" else "Reset Today's Scorecard?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (lang == AppLanguage.MR) {
                        "निवडलेल्या तारखेचे सर्व टिक मार्क पुसले जातील."
                    } else {
                        "All checked tasks for the selected date will be cleared."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmResetToday,
                    modifier = Modifier.testTag("confirm_reset_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = if (lang == AppLanguage.MR) "आजचे रीसेट करा" else "Reset")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissResetConfirmation,
                    modifier = Modifier.testTag("cancel_reset_button")
                ) {
                    Text(text = if (lang == AppLanguage.MR) "रद्द करा" else "Cancel")
                }
            }
        )
    }

    if (uiState.pendingInterstitialAction != null) {
        InterstitialAdDialog(
            language = lang,
            onComplete = viewModel::completeInterstitialAction
        )
    }
}
