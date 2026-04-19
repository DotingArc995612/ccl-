package com.example.spamcalldetector.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.spamcalldetector.assistant.ui.AssistantScreen

class AssistantScreeningActivity : ComponentActivity() {
    private val viewModel: AssistantScreeningViewModel by viewModels {
        AssistantScreeningViewModel.Factory(
            repository = TranscriptRepository(this),
            phoneNumber = intent.getStringExtra(AssistantScreeningViewModel.EXTRA_PHONE_NUMBER).orEmpty(),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AssistantScreen(
                        uiState = uiState,
                        onTranscriptChanged = viewModel::onTranscriptChanged,
                        onAnalyzeClick = viewModel::analyzeTranscript,
                        onAcceptClick = { viewModel.takeAction(TranscriptRepository.ACTION_ACCEPT) },
                        onRejectClick = { viewModel.takeAction(TranscriptRepository.ACTION_REJECT) },
                        onBlockClick = { viewModel.takeAction(TranscriptRepository.ACTION_BLOCK) },
                        onReportSpamClick = { viewModel.takeAction(TranscriptRepository.ACTION_REPORT_SPAM) },
                    )
                }
            }
        }
    }
}
