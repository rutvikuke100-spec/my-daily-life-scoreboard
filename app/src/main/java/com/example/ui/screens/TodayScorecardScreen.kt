package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.SectionId
import com.example.data.TaskEntity
import com.example.ui.components.IdentityAndDateCard
import com.example.ui.components.InlineBannerAdSlot
import com.example.ui.components.LifePledgeCard
import com.example.ui.components.SectionCard
import com.example.ui.components.VerificationAndShareCard
import com.example.ui.viewmodel.ScorecardUiState

@Composable
fun TodayScorecardScreen(
    uiState: ScorecardUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onNameChange: (String) -> Unit,
    onToggleTask: (Long) -> Unit,
    onManualSubtotalChange: (SectionId, String) -> Unit,
    onAddTaskClick: (SectionId) -> Unit,
    onEditTaskClick: (TaskEntity) -> Unit,
    onManualGrandTotalChange: (String) -> Unit,
    onVerifyClick: () -> Unit,
    onCopyScoreClick: () -> Unit,
    onShareWhatsAppClick: () -> Unit,
    onDownloadImageClick: () -> Unit,
    onResetTodayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "identity_date") {
                IdentityAndDateCard(
                    dateKey = uiState.selectedDateKey,
                    userName = uiState.userName,
                    completedTasks = uiState.completedTasksCount,
                    totalTasks = uiState.totalTasksCount,
                    maxPossible = uiState.maxPossibleTotal,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onNameChange = onNameChange
                )
            }

            // Section A, B, C
            listOf(SectionId.A, SectionId.B, SectionId.C).forEach { section ->
                item(key = "section_${section.code}") {
                    SectionCard(
                        section = section,
                        tasks = uiState.tasksForSection(section),
                        checkedTaskIds = uiState.checkedTaskIds,
                        manualSubtotal = uiState.manualSubtotals[section].orEmpty(),
                        sectionMax = uiState.sectionMaxScore(section),
                        verificationResult = uiState.verificationResult,
                        onToggleTask = onToggleTask,
                        onManualSubtotalChange = { onManualSubtotalChange(section, it) },
                        onAddTaskClick = { onAddTaskClick(section) },
                        onEditTaskClick = onEditTaskClick
                    )
                }
            }

            // Subtle Banner Ad Slot between Section C and Section D
            item(key = "inline_ad_c_d") {
                InlineBannerAdSlot()
            }

            // Section D
            item(key = "section_D") {
                SectionCard(
                    section = SectionId.D,
                    tasks = uiState.tasksForSection(SectionId.D),
                    checkedTaskIds = uiState.checkedTaskIds,
                    manualSubtotal = uiState.manualSubtotals[SectionId.D].orEmpty(),
                    sectionMax = uiState.sectionMaxScore(SectionId.D),
                    verificationResult = uiState.verificationResult,
                    onToggleTask = onToggleTask,
                    onManualSubtotalChange = { onManualSubtotalChange(SectionId.D, it) },
                    onAddTaskClick = { onAddTaskClick(SectionId.D) },
                    onEditTaskClick = onEditTaskClick
                )
            }

            // Grand Total, Verification Helper, Copy/Share/Download Image & Reset Today
            item(key = "verification_share") {
                VerificationAndShareCard(
                    manualGrandTotal = uiState.manualGrandTotal,
                    maxPossibleTotal = uiState.maxPossibleTotal,
                    verificationResult = uiState.verificationResult,
                    isExportingImage = uiState.isExportingImage,
                    onManualGrandTotalChange = onManualGrandTotalChange,
                    onVerifyClick = onVerifyClick,
                    onCopyScoreClick = onCopyScoreClick,
                    onShareWhatsAppClick = onShareWhatsAppClick,
                    onDownloadImageClick = onDownloadImageClick,
                    onResetTodayClick = onResetTodayClick
                )
            }

            // Inspirational My Life Pledge Card at the bottom
            item(key = "life_pledge") {
                LifePledgeCard()
            }
        }
    }
}
