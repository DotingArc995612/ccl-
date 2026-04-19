package com.example.spamcalldetector.assistant.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun TranscriptCard(
    transcript: String,
    isLoading: Boolean,
    onTranscriptChanged: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Caller purpose transcript",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Type the caller's stated purpose, request, or opening lines.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (transcript.isBlank()) {
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        modifier = Modifier.padding(14.dp),
                        text = "Start with the caller's first ask. Include words like OTP, payment, delivery, appointment, or account if they came up.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4B5E72),
                    )
                }
            }
            OutlinedTextField(
                value = transcript,
                onValueChange = onTranscriptChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 176.dp),
                minLines = 7,
                enabled = !isLoading,
                label = { Text("Transcript") },
                placeholder = { Text("I am calling from courier support about your delivery...") },
                supportingText = { Text("${transcript.length}/5000 characters") },
            )
            Button(
                onClick = onAnalyzeClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                enabled = !isLoading && transcript.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF10243E),
                    contentColor = Color.White,
                ),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Row {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze Transcript")
                    }
                }
            }
        }
    }
}
