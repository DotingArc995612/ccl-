package com.example.spamcalldetector.assistant.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.spamcalldetector.assistant.model.AssistantUiState
import com.example.spamcalldetector.assistant.model.hasRecommendation

@Composable
fun RecommendationCard(
    uiState: AssistantUiState,
    modifier: Modifier = Modifier,
) {
    val label = recommendationLabel(uiState.label)
    val confidenceText = uiState.confidence?.let { "${(it * 100).toInt()}% confidence" }
        ?: "Awaiting caller purpose"
    val colors = recommendationColors(uiState.label)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.container),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = colors.accent,
                content = {},
            )
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Recommendation",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.secondaryText,
                )
                Text(
                    text = if (uiState.hasRecommendation) label else "Awaiting transcript",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primaryText,
                )
                Text(
                    text = confidenceText,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.secondaryText,
                )
                uiState.recommendedAction?.let {
                    Text(
                        text = "Suggested action: ${formatAction(it)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.primaryText,
                    )
                }
                uiState.actionTaken?.let {
                    Surface(
                        color = colors.accent.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            text = "Saved action: ${formatAction(it)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent,
                        )
                    }
                }
            }
        }
    }
}

private fun recommendationLabel(label: String?): String {
    return when (label) {
        "spam" -> "Likely spam"
        "review" -> "Suspicious"
        "safe" -> "Likely genuine"
        else -> "Awaiting transcript"
    }
}

private data class RecommendationColors(
    val container: Color,
    val accent: Color,
    val primaryText: Color,
    val secondaryText: Color,
)

private fun recommendationColors(label: String?): RecommendationColors {
    return when (label) {
        "spam" -> RecommendationColors(
            container = Color(0xFFFFF1EF),
            accent = Color(0xFFC7362F),
            primaryText = Color(0xFF3B0805),
            secondaryText = Color(0xFF7B312C),
        )
        "review" -> RecommendationColors(
            container = Color(0xFFFFF6E8),
            accent = Color(0xFFB86400),
            primaryText = Color(0xFF3A2100),
            secondaryText = Color(0xFF76501D),
        )
        "safe" -> RecommendationColors(
            container = Color(0xFFEDF9F0),
            accent = Color(0xFF16833A),
            primaryText = Color(0xFF062D16),
            secondaryText = Color(0xFF315B3D),
        )
        else -> RecommendationColors(
            container = Color.White,
            accent = Color(0xFF40617E),
            primaryText = Color(0xFF111827),
            secondaryText = Color(0xFF5E6B78),
        )
    }
}

private fun formatAction(action: String): String {
    return action.replace("_", " ").replaceFirstChar { it.titlecase() }
}
