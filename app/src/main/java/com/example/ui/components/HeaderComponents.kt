package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DateUtils
import com.example.data.FIXED_MAX_TOTAL
import com.example.data.ReminderSettings
import com.example.data.SectionId
import com.example.ui.theme.InterFontFamily

@Composable
fun ScorecardTopBar(
    language: AppLanguage,
    reminderSettings: ReminderSettings,
    isSharingCard: Boolean,
    onLanguageToggle: () -> Unit,
    onShareCardClick: () -> Unit,
    onReminderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appTitle = if (language == AppLanguage.MR) "जीवनसंकल्प" else "JeevanSankalp"
    val subtitle = if (language == AppLanguage.MR) "दैनिक डॅशबोर्ड" else "Daily Dashboard"

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    Color(0xFF047857)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = appTitle,
                        tint = Color(0xFF022C22),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onLanguageToggle)
                        .testTag("language_toggle_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (language == AppLanguage.MR) "EN" else "म",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = onShareCardClick,
                    enabled = !isSharingCard,
                    modifier = Modifier.testTag("header_share_button")
                ) {
                    if (isSharingCard) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = if (language == AppLanguage.MR) "आजचे कार्ड शेअर करा" else "Share Today's Card",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onReminderClick,
                        modifier = Modifier.testTag("reminder_bell_button")
                    ) {
                        Icon(
                            imageVector = if (reminderSettings.enabled) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Outlined.Notifications
                            },
                            contentDescription = if (language == AppLanguage.MR) "स्मरणपत्र" else "Reminder",
                            tint = if (reminderSettings.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (reminderSettings.enabled) {
                        Box(
                            modifier = Modifier
                                .padding(top = 11.dp, end = 11.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standout Dashboard Hero Score Summary Card featuring:
 * - Compact user greeting ("नमस्कार, [Name] 👋") with quick-edit tap + Daily Streak badge
 * - Compact date selector
 * - Prominent circular progress ring ("45/75 गुण")
 * - Quick mini-stats: Completed Tasks, Remaining Points, and Daily Status badge
 */
@Composable
fun HeroScoreSummaryCard(
    userName: String,
    dateKey: String,
    language: AppLanguage,
    currentScore: Int,
    maxPossible: Int,
    completedTasks: Int,
    totalTasks: Int,
    streakDays: Int,
    onGreetingClick: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fixedMax = FIXED_MAX_TOTAL
    val remainingPoints = (fixedMax - currentScore).coerceAtLeast(0)
    val progress = (currentScore.toFloat() / fixedMax.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 480),
        label = "hero_live_score_ring"
    )

    val displayName = userName.trim().ifEmpty {
        if (language == AppLanguage.MR) "साधक" else "Friend"
    }
    val greeting = if (language == AppLanguage.MR) {
        "नमस्कार, $displayName 👋"
    } else {
        "Hello, $displayName 👋"
    }

    val statusInfo = remember(currentScore, fixedMax, language) {
        getDashboardStatusBadge(currentScore, fixedMax, language)
    }
    val ringColor by animateColorAsState(
        targetValue = when {
            currentScore >= 60 -> MaterialTheme.colorScheme.secondary
            currentScore >= 50 -> Color(0xFF34D399)
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(300),
        label = "hero_ring_color"
    )
    val trackColor = Color(0xFF1E362B)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_score_summary_card"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color(0xFF34D399).copy(alpha = 0.5f),
                    Color(0xFF1B3A2D)
                )
            )
        ),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF122E22),
                            Color(0xFF0E2119)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Row 1: Compact greeting with edit tap + Daily Streak Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onGreetingClick)
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("header_greeting_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFECFDF5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = if (language == AppLanguage.MR) "नाव बदला" else "Edit name",
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val hasStreak = streakDays > 0
                    Surface(
                        modifier = Modifier.testTag("streak_badge"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasStreak) {
                            Color(0xFF452A08)
                        } else {
                            Color(0xFF172B22)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (hasStreak) Color(0xFFF59E0B).copy(alpha = 0.7f) else Color(0xFF284638)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = if (language == AppLanguage.MR) "दैनिक स्ट्रीक" else "Daily Streak",
                                tint = if (hasStreak) Color(0xFFFBBF24) else Color(0xFF8AA89A),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (language == AppLanguage.MR) "$streakDays दिवस" else "${streakDays}d",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hasStreak) Color(0xFFFDE68A) else Color(0xFF9FB8AC),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Row 2: Prominent Circular Progress Ring + Quick Mini-Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Prominent circular ring
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .testTag("live_score_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(90.dp)) {
                            val strokeWidth = 9.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$currentScore/$fixedMax",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color(0xFFECFDF5)
                            )
                            Text(
                                text = if (language == AppLanguage.MR) "गुण" else "pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                    }

                    // Right column: Status badge + 2 mini stat tiles
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.testTag("motivational_banner"),
                            shape = RoundedCornerShape(12.dp),
                            color = statusInfo.bgColor,
                            border = BorderStroke(1.dp, statusInfo.borderColor)
                        ) {
                            Text(
                                text = statusInfo.badgeText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = statusInfo.textColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniStatTile(
                                icon = Icons.Rounded.CheckCircleOutline,
                                label = if (language == AppLanguage.MR) "पूर्ण कार्य" else "Tasks",
                                value = "$completedTasks/$totalTasks",
                                modifier = Modifier.weight(1f)
                            )
                            MiniStatTile(
                                icon = Icons.Rounded.TrackChanges,
                                label = if (language == AppLanguage.MR) "बाकी गुण" else "Left",
                                value = remainingPoints.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Row 3: Sleek compact date selector bar inside the hero card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A1711).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color(0xFF1E3A2D))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onPreviousDay,
                            modifier = Modifier.testTag("prev_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = if (language == AppLanguage.MR) "मागील दिवस" else "Previous day",
                                tint = Color(0xFFD1FAE5),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = buildString {
                                    append(DateUtils.formatDisplay(dateKey, language))
                                    append(" • ")
                                    append(DateUtils.formatDayOfWeek(dateKey, language))
                                    if (DateUtils.isToday(dateKey)) {
                                        append(if (language == AppLanguage.MR) " (आज)" else " (Today)")
                                    }
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                color = Color(0xFFECFDF5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onNextDay,
                            modifier = Modifier.testTag("next_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = if (language == AppLanguage.MR) "पुढचा दिवस" else "Next day",
                                tint = Color(0xFFD1FAE5),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A1711).copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Color(0xFF203D30))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF6EE7B7),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9FB8AC),
                    maxLines = 1
                )
            }
            Text(
                text = value,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color(0xFFECFDF5)
            )
        }
    }
}

/**
 * Horizontal scrollable quick-filter chips showing live scores per category.
 */
@Composable
fun CategoryFilterRow(
    selectedFilter: SectionId?,
    language: AppLanguage,
    sectionScores: Map<SectionId, Int>,
    sectionMaxes: Map<SectionId, Int>,
    onSelectFilter: (SectionId?) -> Unit,
    sectionTitles: Map<SectionId, String> = emptyMap(),
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_filter_row"),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "filter_all") {
            val selected = selectedFilter == null
            CategoryFilterPill(
                label = if (language == AppLanguage.MR) "सर्व विभाग" else "All Sections",
                scoreText = null,
                selected = selected,
                onClick = { onSelectFilter(null) },
                testTag = "filter_chip_all"
            )
        }

        SectionId.entries.forEach { sec ->
            item(key = "filter_${sec.code}") {
                val selected = selectedFilter == sec
                val sc = sectionScores[sec] ?: 0
                val max = sectionMaxes[sec] ?: sec.defaultMax
                val title = sec.localizedTitle(language, sectionTitles)
                CategoryFilterPill(
                    label = title,
                    scoreText = "$sc/$max",
                    selected = selected,
                    onClick = { onSelectFilter(sec) },
                    testTag = "filter_chip_${sec.code.lowercase()}"
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    scoreText: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(200),
        label = "chip_bg"
    )
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            if (scoreText != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) {
                        Color(0xFF022C22).copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = scoreText,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (selected) Color(0xFF022C22) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EditNameDialog(
    initialName: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draftName by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("edit_name_dialog"),
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (language == AppLanguage.MR) "तुमचे नाव बदला" else "Edit Your Name",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_name_input"),
                label = {
                    Text(if (language == AppLanguage.MR) "तुमचे नाव" else "Your Name")
                },
                placeholder = {
                    Text(if (language == AppLanguage.MR) "येथे नाव लिहा…" else "Enter your name…")
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(draftName) },
                modifier = Modifier.testTag("save_name_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (language == AppLanguage.MR) "जतन करा" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.MR) "रद्द करा" else "Cancel")
            }
        }
    )
}

@Composable
fun InAppReminderBanner(
    visible: Boolean,
    language: AppLanguage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == AppLanguage.MR) {
                            "आजचा जीवनसंकल्प स्कोअर भरा"
                        } else {
                            "Time for your daily scorecard"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = if (language == AppLanguage.MR) {
                            "तुमची आजची प्रगती नोंदवायची वेळ झाली आहे!"
                        } else {
                            "Check off your completed habits for today!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_reminder_banner_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (language == AppLanguage.MR) "बंद करा" else "Close",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class StatusBadgeStyle(
    val badgeText: String,
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color
)

private fun getDashboardStatusBadge(
    score: Int,
    maxScore: Int,
    language: AppLanguage
): StatusBadgeStyle {
    return if (language == AppLanguage.MR) {
        when {
            score >= maxScore && maxScore > 0 -> StatusBadgeStyle(
                "परिपूर्ण दिवस 🏆",
                Color(0xFF452A08),
                Color(0xFFF59E0B),
                Color(0xFFFDE68A)
            )
            score >= 60 -> StatusBadgeStyle(
                "अप्रतिम प्रगती 🎉",
                Color(0xFF452A08),
                Color(0xFFD97706),
                Color(0xFFFCD34D)
            )
            score >= 50 -> StatusBadgeStyle(
                "स्ट्रीक सुरक्षित 🔥",
                Color(0xFF064E3B),
                Color(0xFF34D399),
                Color(0xFFD1FAE5)
            )
            score >= 25 -> StatusBadgeStyle(
                "उत्तम प्रगती 🌟",
                Color(0xFF0D3D2E),
                Color(0xFF10B981),
                Color(0xFFA7F3D0)
            )
            score > 0 -> StatusBadgeStyle(
                "छान सुरुवात 💪",
                Color(0xFF123025),
                Color(0xFF285946),
                Color(0xFFD1FAE5)
            )
            else -> StatusBadgeStyle(
                "आजची सुरुवात ✨",
                Color(0xFF162A22),
                Color(0xFF2A4A3C),
                Color(0xFFB8D4C7)
            )
        }
    } else {
        when {
            score >= maxScore && maxScore > 0 -> StatusBadgeStyle(
                "Perfect Day 🏆",
                Color(0xFF452A08),
                Color(0xFFF59E0B),
                Color(0xFFFDE68A)
            )
            score >= 60 -> StatusBadgeStyle(
                "Outstanding 🎉",
                Color(0xFF452A08),
                Color(0xFFD97706),
                Color(0xFFFCD34D)
            )
            score >= 50 -> StatusBadgeStyle(
                "Streak Secured 🔥",
                Color(0xFF064E3B),
                Color(0xFF34D399),
                Color(0xFFD1FAE5)
            )
            score >= 25 -> StatusBadgeStyle(
                "Great Progress 🌟",
                Color(0xFF0D3D2E),
                Color(0xFF10B981),
                Color(0xFFA7F3D0)
            )
            score > 0 -> StatusBadgeStyle(
                "Strong Start 💪",
                Color(0xFF123025),
                Color(0xFF285946),
                Color(0xFFD1FAE5)
            )
            else -> StatusBadgeStyle(
                "Fresh Start ✨",
                Color(0xFF162A22),
                Color(0xFF2A4A3C),
                Color(0xFFB8D4C7)
            )
        }
    }
}
