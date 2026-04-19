package com.example.spamcalldetector.assistant.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ListeningIndicator(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isLoading) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xFFE8F1FA),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(color = Color(0xFF10243E))
            Text(
                text = "Analyzing caller purpose...",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF10243E),
            )
        }
    }
}
