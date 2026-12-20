package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SectionId
import com.example.ui.components.InAppReminderBanner
import com.example.ui.components.InterstitialAdDialog
import com.example.ui.components.ReminderDialog
import com.example.ui.components.ScorecardTopBar
import com.example.ui.components.StickyBottomBannerAd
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
                ScorecardApp()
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

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Handle system Back button when user is on the History tab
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
                    reminderSettings = uiState.reminderSettings,
                    onReminderClick = viewModel::openReminderDialog
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InAppReminderBanner(
                    visible = uiState.showInAppReminderBanner,
                    onDismiss = viewModel::dismissInAppReminderBanner
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    windowInsets = WindowInsets(0)
                ) {
                    NavigationBarItem(
                        selected = uiState.activeTab == AppTab.TODAY,
                        onClick = { viewModel.selectTab(AppTab.TODAY) },
                        modifier = Modifier.testTag("nav_tab_today"),
                        icon = {
                            Icon(
                                imageVector = if (uiState.activeTab == AppTab.TODAY) {
                                    Icons.Rounded.CheckBox
                                } else {
                                    Icons.Outlined.CheckBox
                                },
                                contentDescription = stringResource(R.string.tab_today)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.tab_today),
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
                                    Icons.Rounded.History
                                } else {
                                    Icons.Outlined.History
                                },
                                contentDescription = stringResource(R.string.tab_history)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.tab_history),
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

                // Sticky Bottom Banner Ad placeholder (320x50)
                StickyBottomBannerAd(
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        }
    ) { innerPadding ->
        when (uiState.activeTab) {
            AppTab.TODAY -> TodayScorecardScreen(
                uiState = uiState,
                onPreviousDay = { viewModel.shiftDate(-1) },
                onNextDay = { viewModel.shiftDate(1) },
                onNameChange = viewModel::onUserNameChanged,
                onToggleTask = viewModel::toggleTask,
                onManualSubtotalChange = viewModel::onManualSubtotalChanged,
                onAddTaskClick = viewModel::openAddTaskDialog,
                onEditTaskClick = viewModel::openEditTaskDialog,
                onManualGrandTotalChange = viewModel::onManualGrandTotalChanged,
                onVerifyClick = viewModel::verifyTotal,
                onCopyScoreClick = viewModel::requestCopyScoreWithAd,
                onShareWhatsAppClick = viewModel::requestShareWhatsAppWithAd,
                onDownloadImageClick = viewModel::downloadScorecardImage,
                onResetTodayClick = viewModel::showResetConfirmation,
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.HISTORY -> HistoryScreen(
                history = uiState.history,
                maxPossibleTotal = uiState.maxPossibleTotal,
                onOpenDate = viewModel::openHistoryDate,
                onDeleteDate = viewModel::deleteHistoryRecord,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    // Add / Edit Custom Task Dialog
    if (uiState.showTaskEditor) {
        TaskEditorDialog(
            initialTask = uiState.editingTask,
            defaultSection = uiState.addingTaskSection ?: SectionId.A,
            onDismiss = viewModel::dismissTaskEditor,
            onSave = viewModel::saveTask,
            onDelete = viewModel::deleteTask
        )
    }

    // Daily Reminder Dialog
    if (uiState.showReminderDialog) {
        ReminderDialog(
            initialSettings = uiState.reminderSettings,
            onDismiss = viewModel::dismissReminderDialog,
            onSave = viewModel::saveReminderSettings,
            onTestReminder = viewModel::triggerTestReminder
        )
    }

    // Reset Today Confirmation Dialog
    if (uiState.showResetDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissResetConfirmation,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.reset_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_dialog_body),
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
                    Text(text = stringResource(R.string.btn_reset_today))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissResetConfirmation,
                    modifier = Modifier.testTag("cancel_reset_button")
                ) {
                    Text(text = stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    // Simulated Interstitial Ad Modal before Copy / WhatsApp Share
    if (uiState.pendingInterstitialAction != null) {
        InterstitialAdDialog(onComplete = viewModel::completeInterstitialAction)
    }
}
