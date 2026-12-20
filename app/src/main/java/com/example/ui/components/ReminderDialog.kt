package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReminderSettings
import com.example.reminder.DailyReminderReceiver
import com.example.ui.theme.InterFontFamily

@Composable
fun ReminderDialog(
    initialSettings: ReminderSettings,
    onDismiss: () -> Unit,
    onSave: (ReminderSettings) -> Unit,
    onTestReminder: () -> Unit
) {
    val context = LocalContext.current
    var enabled by remember(initialSettings) { mutableStateOf(initialSettings.enabled) }
    var hour by remember(initialSettings) { mutableIntStateOf(initialSettings.hour) }
    var minute by remember(initialSettings) { mutableIntStateOf(initialSettings.minute) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            enabled = true
        } else {
            permissionDeniedNote = true
            enabled = true // In-app fallback remains available
        }
    }

    val currentPreview = ReminderSettings(enabled = enabled, hour = hour, minute = minute)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("reminder_dialog"),
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.reminder_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.reminder_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.reminder_enable),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = enabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !DailyReminderReceiver.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                } else {
                                    enabled = wantEnable
                                }
                            },
                            modifier = Modifier.testTag("reminder_enable_switch")
                        )
                    }
                }

                // Clean touch-friendly time picker controls
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = currentPreview.formattedTime(),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "तास",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { hour = (hour + 23) % 24 },
                                        modifier = Modifier.testTag("reminder_hour_minus")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "तास कमी करा")
                                    }
                                    FilledTonalIconButton(
                                        onClick = { hour = (hour + 1) % 24 },
                                        modifier = Modifier.testTag("reminder_hour_plus")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "तास वाढवा")
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "मिनिटे",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { minute = (minute + 55) % 60 },
                                        modifier = Modifier.testTag("reminder_min_minus")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "मिनिटे कमी करा")
                                    }
                                    FilledTonalIconButton(
                                        onClick = { minute = (minute + 5) % 60 },
                                        modifier = Modifier.testTag("reminder_min_plus")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "मिनिटे वाढवा")
                                    }
                                }
                            }
                        }
                    }
                }

                if (permissionDeniedNote) {
                    Text(
                        text = "सिस्टम सूचना बंद असल्यास अ‍ॅपमधील व्हिज्युअल अलर्ट दाखवला जाईल.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedButton(
                    onClick = onTestReminder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_test_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.reminder_test))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(currentPreview) },
                modifier = Modifier.testTag("save_reminder_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = stringResource(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_reminder_button")
            ) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}
