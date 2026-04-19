package com.example.spamcalldetector.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.spamcalldetector.assistant.model.AssistantUiState
import com.example.spamcalldetector.assistant.model.hasRecommendation
import com.example.spamcalldetector.assistant.model.hasSavedReview
import com.example.spamcalldetector.assistant.ui.components.ActionButtonsRow
import com.example.spamcalldetector.assistant.ui.components.ListeningIndicator
import com.example.spamcalldetector.assistant.ui.components.ReasonChipsRow
import com.example.spamcalldetector.assistant.ui.components.RecommendationCard
import com.example.spamcalldetector.assistant.ui.components.ScreeningHeader
import com.example.spamcalldetector.assistant.ui.components.TranscriptCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    uiState: AssistantUiState,
    onTranscriptChanged: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onAcceptClick: () -> Unit,
    onRejectClick: () -> Unit,
    onBlockClick: () -> Unit,
    onReportSpamClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Assistant Screening",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Purpose-first call review",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAFC),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F7FA))
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ScreeningHeader(
                phoneNumber = uiState.phoneNumber,
                inContacts = uiState.inContacts,
                reportCount = uiState.reportCount,
                recentCallCount = uiState.recentCallCount,
            )
            RecommendationCard(uiState = uiState)
            LatestReviewCard(uiState = uiState)
            if (!uiState.hasRecommendation && !uiState.isLoading) {
                EmptyStateText()
            }
            uiState.errorMessage?.let { message ->
                ErrorStateCard(message = message)
            }
            ListeningIndicator(
                isLoading = uiState.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
            TranscriptCard(
                transcript = uiState.transcript,
                isLoading = uiState.isLoading,
                onTranscriptChanged = onTranscriptChanged,
                onAnalyzeClick = onAnalyzeClick,
            )
            ReasonChipsRow(reasons = uiState.reasons)
            ActionButtonsRow(
                enabled = uiState.hasRecommendation && !uiState.isLoading,
                onAcceptClick = onAcceptClick,
                onRejectClick = onRejectClick,
                onBlockClick = onBlockClick,
                onReportSpamClick = onReportSpamClick,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LatestReviewCard(uiState: AssistantUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Latest saved review",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF111827),
            )
            if (!uiState.hasSavedReview) {
                Text(
                    text = "No saved assistant review for this caller yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "${uiState.savedVerdict?.uppercase()} ${(uiState.savedConfidence.orZero() * 100).toInt()}% confidence",
                    style = MaterialTheme.typography.titleLarge,
                    color = savedVerdictColor(uiState.savedVerdict),
                )
                Text(
                    text = "Action: ${formatAction(uiState.savedActionTaken ?: "Not chosen")}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF374151),
                )
                Text(
                    text = uiState.savedTranscript?.ifBlank { "No transcript saved." } ?: "No transcript saved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyStateText() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            text = "Type a short transcript to get an explainable recommendation before choosing an action.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF1E3A5F),
        )
    }
}

private fun Double?.orZero(): Double = this ?: 0.0

private fun savedVerdictColor(verdict: String?): Color {
    return when (verdict) {
        "spam" -> Color(0xFFC7362F)
        "review" -> Color(0xFFB86400)
        "safe" -> Color(0xFF16833A)
        else -> Color(0xFF374151)
    }
}

private fun formatAction(action: String): String {
    return action.replace("_", " ").replaceFirstChar { it.titlecase() }
}

@Composable
private fun ErrorStateCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEDEA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Backend unavailable",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF8C1D18),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF6F2F2B),
            )
        }
    }
}
