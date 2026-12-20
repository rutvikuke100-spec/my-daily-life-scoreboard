package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.SectionId
import com.example.data.TaskEntity
import com.example.ui.theme.InterFontFamily

@Composable
fun TaskEditorDialog(
    initialTask: TaskEntity?,
    defaultSection: SectionId,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (section: SectionId, title: String, points: Int) -> Unit,
    onDelete: (TaskEntity) -> Unit
) {
    var title by remember(initialTask) { mutableStateOf(initialTask?.title.orEmpty()) }
    var section by remember(initialTask, defaultSection) {
        mutableStateOf(initialTask?.let { SectionId.fromCode(it.sectionCode) } ?: defaultSection)
    }
    var points by remember(initialTask) { mutableIntStateOf(initialTask?.points ?: 5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("task_editor_dialog"),
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = when {
                    initialTask == null && language == AppLanguage.MR -> "नवीन कार्य जोडा"
                    initialTask == null -> "Add New Task"
                    language == AppLanguage.MR -> "कार्य बदला"
                    else -> "Edit Task"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                    label = {
                        Text(if (language == AppLanguage.MR) "कार्याचे नाव" else "Task title")
                    },
                    placeholder = {
                        Text(
                            if (language == AppLanguage.MR) "उदा. सकाळी १५ मिनिटे वाचन"
                            else "e.g., 15 min morning reading"
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == AppLanguage.MR) "विभाग निवडा" else "Section",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionId.entries.forEach { sec ->
                            val selected = section == sec
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { section = sec }
                                    .testTag("section_chip_${sec.code.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = sec.localizedShort(language),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Points stepper with 48dp touch targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (language == AppLanguage.MR) "गुण" else "Points",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { if (points > 1) points-- },
                            modifier = Modifier.testTag("task_points_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = if (language == AppLanguage.MR) "गुण कमी करा" else "Decrease points",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = points.toString(),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FilledTonalIconButton(
                            onClick = { if (points < 25) points++ },
                            modifier = Modifier.testTag("task_points_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = if (language == AppLanguage.MR) "गुण वाढवा" else "Increase points",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (initialTask != null) {
                    OutlinedButton(
                        onClick = { onDelete(initialTask) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_task_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.MR) "हे कार्य हटवा" else "Delete Task",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(section, title, points) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_task_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = if (language == AppLanguage.MR) "जतन करा" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_task_button")
            ) {
                Text(text = if (language == AppLanguage.MR) "रद्द करा" else "Cancel")
            }
        }
    )
}
