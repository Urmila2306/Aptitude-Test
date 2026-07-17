package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.viewmodel.TestViewModel
import com.example.viewmodel.UiQuestion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(viewModel: TestViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val candidate by viewModel.currentCandidate.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()

    val examQuestions by viewModel.examQuestions.collectAsState()
    val currentIndex by viewModel.currentQuestionIndex.collectAsState()
    val responses by viewModel.candidateResponses.collectAsState()
    val markedReview by viewModel.markedForReview.collectAsState()

    val remainingSeconds by viewModel.remainingSeconds.collectAsState()
    val warningsCount by viewModel.warningsCount.collectAsState()

    var showSubmitConfirmation by remember { mutableStateOf(false) }
    var showBackExitConfirmation by remember { mutableStateOf(false) }
    var showViolationWarning by remember { mutableStateOf(false) }
    var lastViolationMsg by remember { mutableStateOf("") }

    // Intercept Back Press - Display warning to prevent exiting
    BackHandler {
        showBackExitConfirmation = true
    }

    // Proctor Focus-Loss Detection
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                // Assessment paused because user left app focus or minimized
                val msg = "System focus loss detected (App paused / switched / screen locked)."
                viewModel.handleProctorViolation(msg)
                lastViolationMsg = msg
                showViolationWarning = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Format Remaining Time (MM:SS)
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    val bgGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF8FAFC),
            Color(0xFFF1F5F9),
            Color(0xFFE2E8F0)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // 1. Connectivity Offline Warn Banner
            AnimatedVisibility(
                visible = !isOnline,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEF4444))
                        .padding(vertical = 10.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = "Offline", tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Internet connection lost. Local saving active.",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 2. Main Exam Header
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Candidate: ${candidate?.name ?: "Guest"}",
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Warnings: $warningsCount / ${settings.maxWarnings}",
                            color = if (warningsCount > 0) Color(0xFFEF4444) else Color(0xFF64748B),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    // Ticking Live Clock/Timer Widget
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (remainingSeconds < 180) Color(0xFFEF4444).copy(alpha = 0.1f) else Color(0xFFEEF2FF)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (remainingSeconds < 180) Color(0xFFEF4444) else Color(0xFFCBD5E1)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = "Timer",
                                tint = if (remainingSeconds < 180) Color(0xFFEF4444) else Color(0xFF4F46E5),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = timeFormatted,
                                color = if (remainingSeconds < 180) Color(0xFFEF4444) else Color(0xFF0F172A),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            // 3. Question Progress bar
            if (examQuestions.isNotEmpty()) {
                val progress = (currentIndex + 1).toFloat() / examQuestions.size
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color(0xFF4F46E5),
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
            }

            // 4. Main Body: Split into Question + Options & Navigation/Palette
            if (examQuestions.isNotEmpty() && currentIndex in examQuestions.indices) {
                val uiQuestion = examQuestions[currentIndex]
                val originalQuestion = uiQuestion.question
                val isAnswered = responses.containsKey(originalQuestion.id)
                val isMarked = markedReview.contains(originalQuestion.id)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                ) {
                    // Question Box
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question ${currentIndex + 1} of ${examQuestions.size}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF4F46E5),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )

                                // Tags
                                Row {
                                    if (isMarked) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFF59E0B).copy(alpha = 0.15f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Review", color = Color(0xFFF59E0B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    if (isAnswered) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Saved", color = Color(0xFF10B981), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Question Text (Strictly non-copyable standard Text)
                            Text(
                                text = originalQuestion.question,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F172A),
                                lineHeight = 22.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Options Container
                    Column(
                        modifier = Modifier
                            .weight(1f)
                    ) {
                        Text(
                            text = "Select one option:",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        uiQuestion.shuffledOptions.forEach { (optionId, optionText) ->
                            val isSelected = responses[originalQuestion.id] == optionId
                            val optionBorderColor = if (isSelected) Color(0xFF4F46E5) else Color(0xFFE2E8F0)
                            val optionBg = if (isSelected) Color(0xFFEEF2FF) else Color.White

                            Card(
                                colors = CardDefaults.cardColors(containerColor = optionBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .border(1.dp, optionBorderColor, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectOption(originalQuestion.id, optionId) }
                                    .testTag("option_${optionId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Circular selector
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color(0xFF4F46E5) else Color(0xFFF1F5F9))
                                            .border(1.dp, if (isSelected) Color.Transparent else Color(0xFFCBD5E1), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else {
                                            Text(
                                                text = optionId,
                                                color = Color(0xFF64748B),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    // Option Text
                                    Text(
                                        text = optionText,
                                        fontSize = 14.sp,
                                        color = Color(0xFF0F172A),
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }

                    // 5. Question Palette / Navigator Drawer Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.toggleReview(originalQuestion.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMarked) Color(0xFFF59E0B).copy(alpha = 0.15f) else Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isMarked) Color(0xFFF59E0B) else Color(0xFFE2E8F0)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = if (isMarked) Color(0xFFF59E0B) else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarked) "Remove Review" else "Review Later",
                                color = if (isMarked) Color(0xFFF59E0B) else Color(0xFF64748B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Submit Button
                        Button(
                            onClick = { showSubmitConfirmation = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("final_submit_button")
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Final Submit", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 6. Navigation Buttons Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.prevQuestion() },
                            enabled = currentIndex > 0,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp).testTag("prev_button")
                        ) {
                            Icon(Icons.Default.ArrowBackIos, contentDescription = "Prev", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Previous", fontWeight = FontWeight.Bold)
                        }

                        FilledTonalButton(
                            onClick = { viewModel.nextQuestion() },
                            enabled = currentIndex < examQuestions.size - 1,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).padding(start = 8.dp).testTag("next_button")
                        ) {
                            Text("Next", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Default.ArrowForwardIos, contentDescription = "Next", modifier = Modifier.size(14.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 7. Mini Grid Question Palette
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Question Navigator Palette",
                                fontSize = 11.sp,
                                color = Color(0xFF4F46E5),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.height(96.dp)
                            ) {
                                items(examQuestions.size) { idx ->
                                    val qId = examQuestions[idx].question.id
                                    val isQAnswered = responses.containsKey(qId)
                                    val isQMarked = markedReview.contains(qId)
                                    val isQCurrent = idx == currentIndex

                                    val itemBg = when {
                                        isQCurrent -> Color(0xFF4F46E5)
                                        isQMarked -> Color(0xFFF59E0B)
                                        isQAnswered -> Color(0xFF10B981)
                                        else -> Color(0xFFF1F5F9)
                                    }

                                    val itemText = if (isQCurrent || isQMarked || isQAnswered) Color.White else Color(0xFF64748B)
                                    val itemBorder = if (isQCurrent) Color(0xFF0F172A) else Color.Transparent

                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(itemBg)
                                            .border(1.dp, itemBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.jumpToQuestion(idx) }
                                            .testTag("palette_item_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = itemText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popups and Dialogs

        // A. Confirm Submit Popup
        if (showSubmitConfirmation) {
            AlertDialog(
                onDismissRequest = { showSubmitConfirmation = false },
                containerColor = Color.White,
                title = { Text("Confirm Exam Submission", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold) },
                text = {
                    val answeredCount = responses.keys.intersect(examQuestions.map { it.question.id }.toSet()).size
                    val totalCount = examQuestions.size
                    Text(
                        text = "Are you sure you want to finish and submit? You have answered $answeredCount out of $totalCount questions.\n\nOnce submitted, you cannot re-enter the test environment.",
                        color = Color(0xFF64748B)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSubmitConfirmation = false
                            viewModel.submitExam()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text("Yes, Finish & Submit", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSubmitConfirmation = false }) {
                        Text("Keep Solving", color = Color(0xFF64748B))
                    }
                }
            )
        }

        // B. Back Exit Warning Dialog (Preventing back press egress)
        if (showBackExitConfirmation) {
            AlertDialog(
                onDismissRequest = { showBackExitConfirmation = false },
                containerColor = Color.White,
                title = { Text("⚠️ PROCTOR SECURITY ALERT", color = Color(0xFFEF4444), fontWeight = FontWeight.ExtraBold) },
                text = {
                    Text(
                        text = "Attempting to exit the active test workspace is a critical security violation. Returning back will FORCE IMMEDIATE EXAM SUBMISSION.\n\nDo you want to proceed and forfeit your remaining assessment time?",
                        color = Color(0xFF64748B)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showBackExitConfirmation = false
                            viewModel.submitExam()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Yes, Forfeit & Submit", color = Color.White)
                    }
                },
                dismissButton = {
                    Button(
                        onClick = { showBackExitConfirmation = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                    ) {
                        Text("No, Resume Test", color = Color.White)
                    }
                }
            )
        }

        // C. Proctor Violation Dialog Overlay
        if (showViolationWarning) {
            AlertDialog(
                onDismissRequest = { showViolationWarning = false },
                containerColor = Color.White,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Proctor Violation Flagged", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Text(
                        text = "$lastViolationMsg\n\nYou have accumulated $warningsCount of ${settings.maxWarnings} allowable warnings. Exceeding the warning threshold will lock the terminal and automatically submit your responses.",
                        color = Color(0xFF64748B)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showViolationWarning = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                    ) {
                        Text("Acknowledge & Resume", color = Color.White)
                    }
                }
            )
        }
    }
}
