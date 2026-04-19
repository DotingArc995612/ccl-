package com.example.spamcalldetector.assistant.ui.components

import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun ActionButtonsRow(
    enabled: Boolean,
    onAcceptClick: () -> Unit,
    onRejectClick: () -> Unit,
    onBlockClick: () -> Unit,
    onReportSpamClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Choose what to do",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "These actions are saved locally for future review.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = rememberDebouncedHapticClick("assistant_accept", onClick = onAcceptClick),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF146C3B),
                        contentColor = Color.White,
                    ),
                ) {
                    ButtonLabel(icon = Icons.Filled.Check, text = "Accept")
                }
                OutlinedButton(
                    onClick = rememberDebouncedHapticClick("assistant_reject", onClick = onRejectClick),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    enabled = enabled,
                ) {
                    ButtonLabel(icon = Icons.Filled.Close, text = "Reject")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = rememberDebouncedHapticClick("assistant_block", onClick = onBlockClick),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF9F2D25),
                        contentColor = Color.White,
                    ),
                ) {
                    ButtonLabel(icon = Icons.Filled.Block, text = "Block")
                }
                OutlinedButton(
                    onClick = rememberDebouncedHapticClick("assistant_report_spam", onClick = onReportSpamClick),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    enabled = enabled,
                ) {
                    ButtonLabel(icon = Icons.Filled.Flag, text = "Report Spam")
                }
            }
        }
    }
}

@Composable
private fun ButtonLabel(icon: ImageVector, text: String) {
    Row {
        Icon(
            imageVector = icon,
            contentDescription = null,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
private fun rememberDebouncedHapticClick(
    analyticsName: String,
    debounceMillis: Long = 700L,
    onClick: () -> Unit,
): () -> Unit {
    val haptic = LocalHapticFeedback.current
    var lastClickAt by remember { mutableLongStateOf(0L) }
    return {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickAt >= debounceMillis) {
            lastClickAt = now
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            Log.d("ButtonAnalytics", "button_click=$analyticsName")
            onClick()
        }
    }
}
