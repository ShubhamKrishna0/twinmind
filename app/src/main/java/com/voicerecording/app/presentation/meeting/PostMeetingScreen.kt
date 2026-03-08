package com.voicerecording.app.presentation.meeting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.voicerecording.app.presentation.model.RecordingStatus
import androidx.compose.foundation.layout.statusBarsPadding

private val AccentBlue = Color(0xFF0E5C88)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostMeetingScreen(
    viewModel: PostMeetingViewModel = hiltViewModel(),
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var tabIndex by remember { mutableIntStateOf(1) }

    Scaffold(containerColor = Color(0xFFF7F8FA)) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F5A82))
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Go to the home page to continue",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onBackClick,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = AccentBlue
                            )
                        ) { Text("Take me home") }
                        Button(
                            onClick = {},
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            )
                        ) { Text("Later") }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = AccentBlue)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Back", color = AccentBlue, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 2.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(uiState.timer, style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.MoreVert, contentDescription = null, tint = AccentBlue)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F2F4))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (uiState.meetingId.isBlank()) "New Voice Note" else "Voice Note",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = AccentBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "${uiState.timer}  -  ${getStatusText(uiState.status)}", color = Color(0xFF59636E))
                    }
                }
            }

            item {
                ScrollableTabRow(selectedTabIndex = tabIndex, modifier = Modifier.fillMaxWidth()) {
                    listOf("Questions", "Notes", "Transcript").forEachIndexed { index, title ->
                        Tab(
                            selected = tabIndex == index,
                            onClick = { tabIndex = index },
                            text = {
                                Text(
                                    title,
                                    color = if (tabIndex == index) AccentBlue else Color.Gray,
                                    fontWeight = if (tabIndex == index) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFEAF1F5))
                        .padding(10.dp)
                ) {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) { Text("Share now") }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Summary",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF4D5661),
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { viewModel.onRetrySummaryClick() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry summary", tint = AccentBlue)
                    }
                }
            }

            if (uiState.summary == null && uiState.transcript.isNotEmpty() && !uiState.isSummarizing) {
                item {
                    Button(
                        onClick = { viewModel.onGenerateSummaryClick() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) { Text("Generate Summary") }
                }
            }

            if (uiState.summary != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Title", color = Color(0xFF6B7480), fontWeight = FontWeight.SemiBold)
                            Text(
                                uiState.summary?.title.orEmpty(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Text("Summary", color = Color(0xFF6B7480), fontWeight = FontWeight.SemiBold)
                            Text(
                                uiState.summary?.summary.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.Black
                            )

                            Text("Action Items", color = Color(0xFF6B7480), fontWeight = FontWeight.SemiBold)
                            uiState.summary?.actionItems?.forEach { Text("- $it", color = Color.Black) }

                            Text("Key Points", color = Color(0xFF6B7480), fontWeight = FontWeight.SemiBold)
                            uiState.summary?.keyPoints?.forEach { Text("- $it", color = Color.Black) }
                        }
                    }
                }
            }

            item {
                when (tabIndex) {
                    0 -> Text(
                        "Questions will appear here.",
                        modifier = Modifier.padding(16.dp),
                        color = Color(0xFF6A7380)
                    )
                    1 -> Text(
                        text = if (uiState.summary?.summary.isNullOrBlank()) {
                            "Notes will appear after summary generation."
                        } else {
                            uiState.summary?.summary.orEmpty()
                        },
                        modifier = Modifier.padding(16.dp),
                        color = Color(0xFF3E4750)
                    )
                    2 -> Text(
                        text = if (uiState.transcript.isBlank()) "Transcript is empty." else uiState.transcript,
                        modifier = Modifier.padding(16.dp),
                        color = Color(0xFF3E4750)
                    )
                }
            }

            if (uiState.isTranscribing) {
                item {
                    Text(
                        "Transcribing...",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = AccentBlue
                    )
                }
            }

            if (uiState.isSummarizing) {
                item {
                    Text(
                        "Generating summary...",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = AccentBlue
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(uiState.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (uiState.isTranscribing || uiState.transcript.isBlank()) {
                                    viewModel.onRetryTranscriptionClick()
                                } else {
                                    viewModel.onRetrySummaryClick()
                                }
                            }
                        ) { Text("Retry") }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        when (uiState.status) {
                            RecordingStatus.RECORDING -> viewModel.onStopClick()
                            RecordingStatus.PAUSED_AUDIO_FOCUS,
                            RecordingStatus.PAUSED_PHONE_CALL -> viewModel.onResumeClick()
                            else -> viewModel.onRecordClick()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                ) {
                    Text(
                        when (uiState.status) {
                            RecordingStatus.RECORDING -> "Stop Recording"
                            RecordingStatus.PAUSED_AUDIO_FOCUS, RecordingStatus.PAUSED_PHONE_CALL -> "Resume Recording"
                            else -> "Capture Notes"
                        }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun getStatusText(status: RecordingStatus): String {
    return when (status) {
        RecordingStatus.RECORDING -> "Recording"
        RecordingStatus.PAUSED_PHONE_CALL -> "Paused - Phone call"
        RecordingStatus.PAUSED_AUDIO_FOCUS -> "Paused - Audio focus lost"
        RecordingStatus.STOPPED -> "Stopped"
        RecordingStatus.ERROR -> "Error"
    }
}

