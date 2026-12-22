package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.SectionId
import com.example.data.TaskEntity
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.HeroScoreSummaryCard
import com.example.ui.components.InlineBannerAdSlot
import com.example.ui.components.LifePledgeCard
import com.example.ui.components.ScoreSummaryAndShareCard
import com.example.ui.components.SectionCard
import com.example.ui.viewmodel.ScorecardUiState

@Composable
fun TodayScorecardScreen(
    uiState: ScorecardUiState,
    onGreetingClick: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectFilter: (SectionId?) -> Unit,
    onToggleTask: (Long) -> Unit,
    onAdjustTaskPoints: (Long, Int) -> Unit,
    onAddTaskClick: (SectionId) -> Unit,
    onEditTaskClick: (TaskEntity) -> Unit,
    onEditSectionTitleClick: (SectionId) -> Unit,
    onSaveRecordClick: () -> Unit,
    onCopyScoreClick: () -> Unit,
    onShareWhatsAppClick: () -> Unit,
    onDownloadImageClick: () -> Unit,
    onResetTodayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeFilter = uiState.selectedSectionFilter
    val sectionsToShow = if (activeFilter == null) {
        SectionId.entries
    } else {
        listOf(activeFilter)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Standout Hero Score Summary Card
            item(key = "hero_summary") {
                HeroScoreSummaryCard(
                    userName = uiState.userName,
                    dateKey = uiState.selectedDateKey,
                    language = uiState.language,
                    currentScore = uiState.actualGrandTotal,
                    maxPossible = uiState.maxPossibleTotal,
                    completedTasks = uiState.completedTasksCount,
                    totalTasks = uiState.totalTasksCount,
                    streakDays = uiState.streakDays,
                    onGreetingClick = onGreetingClick,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }

            // Category Overview Pills / Quick Filter
            item(key = "category_filters") {
                CategoryFilterRow(
                    selectedFilter = activeFilter,
                    language = uiState.language,
                    sectionScores = uiState.sectionScores,
                    sectionMaxes = uiState.sectionMaxes,
                    onSelectFilter = onSelectFilter,
                    sectionTitles = uiState.customSectionTitles
                )
            }

            // Filtered or Full Section Cards
            sectionsToShow.forEach { section ->
                item(key = "section_${section.code}") {
                    SectionCard(
                        section = section,
                        language = uiState.language,
                        tasks = uiState.tasksForSection(section),
                        checkedTaskIds = uiState.checkedTaskIds,
                        earnedPointsByTask = uiState.earnedPointsByTask,
                        sectionScore = uiState.sectionActualScore(section),
                        sectionMax = uiState.sectionMaxScore(section),
                        onToggleTask = onToggleTask,
                        onAdjustTaskPoints = onAdjustTaskPoints,
                        onAddTaskClick = { onAddTaskClick(section) },
                        onEditTaskClick = onEditTaskClick,
                        sectionTitles = uiState.customSectionTitles,
                        onEditSectionTitleClick = { onEditSectionTitleClick(section) },
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }

                // Keep subtle inline banner ad between Section C and Section D in All view
                if (activeFilter == null && section == SectionId.C) {
                    item(key = "inline_ad_c_d") {
                        InlineBannerAdSlot(
                            language = uiState.language,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            // Live Score Summary & Share Actions
            item(key = "score_summary") {
                ScoreSummaryAndShareCard(
                    language = uiState.language,
                    currentScore = uiState.actualGrandTotal,
                    maxPossibleTotal = uiState.maxPossibleTotal,
                    streakDays = uiState.streakDays,
                    sectionScores = uiState.sectionScores,
                    sectionMaxes = uiState.sectionMaxes,
                    isSavingRecord = uiState.isSavingRecord,
                    isExportingImage = uiState.isExportingImage,
                    onSaveRecordClick = onSaveRecordClick,
                    onCopyScoreClick = onCopyScoreClick,
                    onShareWhatsAppClick = onShareWhatsAppClick,
                    onDownloadImageClick = onDownloadImageClick,
                    onResetTodayClick = onResetTodayClick,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }

            // Inspirational My Life Pledge Card
            item(key = "life_pledge") {
                LifePledgeCard(
                    language = uiState.language,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
    }
}
