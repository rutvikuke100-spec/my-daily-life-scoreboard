package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.SectionId
import com.example.data.TaskEntity
import com.example.ui.theme.InterFontFamily

@Composable
fun SectionCard(
    section: SectionId,
    language: AppLanguage,
    tasks: List<TaskEntity>,
    checkedTaskIds: Set<Long>,
    earnedPointsByTask: Map<Long, Int> = emptyMap(),
    sectionScore: Int,
    sectionMax: Int,
    onToggleTask: (Long) -> Unit,
    onAdjustTaskPoints: (Long, Int) -> Unit = { _, _ -> },
    onAddTaskClick: () -> Unit,
    onEditTaskClick: (TaskEntity) -> Unit,
    sectionTitles: Map<SectionId, String> = emptyMap(),
    onEditSectionTitleClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeMax = sectionMax.coerceAtLeast(1)
    val fraction by animateFloatAsState(
        targetValue = (sectionScore.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360),
        label = "section_progress_${section.code}"
    )
    val isComplete = sectionMax > 0 && sectionScore >= sectionMax
    val borderColor by animateColorAsState(
        targetValue = if (isComplete) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(260),
        label = "section_card_border"
    )
    val pointsLabel = if (language == AppLanguage.MR) "गुण" else "pts"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_card_${section.code.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isComplete) 1.4.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Section header with live score + thin horizontal progress bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onEditSectionTitleClick)
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isComplete) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = section.localizedShort(language),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = section.localizedTitle(language, sectionTitles),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$sectionScore/$sectionMax $pointsLabel",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isComplete) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditSectionTitleClick,
                            modifier = Modifier.testTag("edit_section_title_${section.code.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = if (language == AppLanguage.MR) "विभागाचे नाव बदला" else "Edit category title",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        TextButton(
                            onClick = onAddTaskClick,
                            modifier = Modifier.testTag("add_task_section_${section.code.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = if (language == AppLanguage.MR) "कार्य जोडा" else "Add task",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (language == AppLanguage.MR) "जोडा" else "Add",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Thin animated horizontal progress bar directly under section header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = fraction)
                            .background(
                                if (isComplete) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                    )
                }
            }

            // Checklist rows
            Column(modifier = Modifier.fillMaxWidth()) {
                if (tasks.isEmpty()) {
                    Text(
                        text = if (language == AppLanguage.MR) {
                            "या विभागात कार्य नाही. 'जोडा' वर क्लिक करून नवीन कार्य जोडा."
                        } else {
                            "No tasks yet. Tap 'Add' to create a custom task."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    tasks.forEachIndexed { index, task ->
                        val earned = (earnedPointsByTask[task.id] ?: if (task.id in checkedTaskIds) task.points else 0)
                            .coerceIn(0, task.points)
                        TaskCheckRow(
                            task = task,
                            language = language,
                            earnedPoints = earned,
                            onToggle = { onToggleTask(task.id) },
                            onDecrement = { onAdjustTaskPoints(task.id, -1) },
                            onIncrement = { onAdjustTaskPoints(task.id, 1) },
                            onEdit = { onEditTaskClick(task) }
                        )
                        if (index < tasks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskCheckRow(
    task: TaskEntity,
    language: AppLanguage,
    earnedPoints: Int,
    onToggle: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEdit: () -> Unit
) {
    val isChecked = earnedPoints > 0
    val isFull = task.points > 0 && earnedPoints >= task.points

    val rowBg by animateColorAsState(
        targetValue = if (isChecked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isFull) 0.18f else 0.10f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(220),
        label = "task_row_bg"
    )
    val checkBg by animateColorAsState(
        targetValue = if (isChecked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(200),
        label = "task_check_bg"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (isFull) 0.65f else 1f,
        animationSpec = tween(220),
        label = "task_text_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onToggle)
            .padding(start = 14.dp, top = 6.dp, bottom = 4.dp, end = 4.dp)
            .testTag("task_row_${task.id}")
    ) {
        // Top row: checkbox, task title, and edit pencil
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(26.dp),
                shape = RoundedCornerShape(8.dp),
                color = checkBg,
                border = BorderStroke(
                    width = 1.8.dp,
                    color = if (isChecked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                if (isChecked) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = if (language == AppLanguage.MR) "पूर्ण" else "Completed",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(contentAlpha)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isFull) FontWeight.Normal else FontWeight.Medium,
                        textDecoration = if (isFull) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isFull) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (task.isCustom) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (language == AppLanguage.MR) "स्वतः जोडलेले" else "Custom",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_task_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = if (language == AppLanguage.MR) "कार्य बदला" else "Edit task",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Bottom inline control bar: max limit caption + compact [-] X गु. [+] counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 38.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val maxCaption = if (language == AppLanguage.MR) {
                "कमाल: ${task.points} गु."
            } else {
                "Max: ${task.points} pts"
            }
            Text(
                text = maxCaption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )

            InlinePointsCounter(
                taskId = task.id,
                earnedPoints = earnedPoints,
                maxPoints = task.points,
                language = language,
                onDecrement = onDecrement,
                onIncrement = onIncrement
            )
        }
    }
}

@Composable
private fun InlinePointsCounter(
    taskId: Long,
    earnedPoints: Int,
    maxPoints: Int,
    language: AppLanguage,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val canDecrement = earnedPoints > 0
    val canIncrement = earnedPoints < maxPoints
    val ptsLabel = if (language == AppLanguage.MR) "$earnedPoints गु." else "${earnedPoints}p"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (earnedPoints > 0) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (earnedPoints > 0) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            }
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                modifier = Modifier.testTag("task_points_minus_$taskId")
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = if (canDecrement) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (canDecrement) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = if (language == AppLanguage.MR) "गुण कमी करा" else "Decrease points",
                            tint = if (canDecrement) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = ptsLabel,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = if (earnedPoints > 0) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .testTag("task_points_value_$taskId")
            )

            IconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                modifier = Modifier.testTag("task_points_plus_$taskId")
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = if (canIncrement) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (language == AppLanguage.MR) "गुण वाढवा" else "Increase points",
                            tint = if (canIncrement) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
