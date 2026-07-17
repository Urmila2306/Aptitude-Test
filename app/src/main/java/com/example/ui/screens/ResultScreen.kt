package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.TestViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(viewModel: TestViewModel) {
    val candidate by viewModel.currentCandidate.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val examQuestions by viewModel.examQuestions.collectAsState()
    val responses by viewModel.candidateResponses.collectAsState()

    val scrollState = rememberScrollState()

    // Calculate details
    val totalQuestions = examQuestions.size
    var correctCount = 0
    var wrongCount = 0
    var unansweredCount = 0

    examQuestions.forEach { uiQ ->
        val selected = responses[uiQ.question.id]
        if (selected == null || selected.isBlank()) {
            unansweredCount++
        } else if (selected == uiQ.question.correctAnswer) {
            correctCount++
        } else {
            wrongCount++
        }
    }

    val percentage = if (totalQuestions > 0) {
        ((correctCount.toFloat() / totalQuestions) * 100).roundToInt()
    } else 0

    val timeTakenSec = 1800 - (candidate?.remainingSeconds ?: 1800)
    val timeTakenFormatted = String.format("%02d:%02d", timeTakenSec / 60, timeTakenSec % 60)

    val bgGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF8FAFC),
            Color(0xFFF1F5F9),
            Color(0xFFE2E8F0)
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Performance Review", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White),
                actions = {
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Exit", tint = Color(0xFFEF4444))
                    }
                }
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgGradient)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Success Badge
                Icon(
                    Icons.Default.Stars,
                    contentDescription = "Completed",
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Assessment Completed!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Candidate: ${candidate?.name ?: "Assessee"}",
                    fontSize = 14.sp,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Score Overview Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "TOTAL METRIC SCORE",
                            fontSize = 11.sp,
                            color = Color(0xFF4F46E5),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format("%.2f", candidate?.score ?: 0.0),
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = " / $totalQuestions",
                                fontSize = 20.sp,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        // Penalty notice if negative marking
                        if (settings.negativeMarking) {
                            Text(
                                text = "(Negative Marking Applied: -${settings.negativeScore} per wrong answer)",
                                fontSize = 11.sp,
                                color = Color(0xFFEF4444).copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Custom Donut Analytics Chart inside Canvas
                        Box(
                            modifier = Modifier
                                .size(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 32f
                                val diameter = size.minDimension - strokeWidth
                                val rectSize = Size(diameter, diameter)
                                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

                                val correctAngle = (correctCount.toFloat() / totalQuestions) * 360f
                                val wrongAngle = (wrongCount.toFloat() / totalQuestions) * 360f
                                val unansAngle = (unansweredCount.toFloat() / totalQuestions) * 360f

                                // Draw Correct segment (Green)
                                drawArc(
                                    color = Color(0xFF10B981),
                                    startAngle = -90f,
                                    sweepAngle = correctAngle,
                                    useCenter = false,
                                    style = Stroke(strokeWidth, cap = StrokeCap.Round),
                                    topLeft = topLeft,
                                    size = rectSize
                                )

                                // Draw Wrong segment (Red)
                                drawArc(
                                    color = Color(0xFFEF4444),
                                    startAngle = -90f + correctAngle,
                                    sweepAngle = wrongAngle,
                                    useCenter = false,
                                    style = Stroke(strokeWidth, cap = StrokeCap.Round),
                                    topLeft = topLeft,
                                    size = rectSize
                                )

                                // Draw Unanswered segment (Slate-Light Gray)
                                drawArc(
                                    color = Color(0xFFCBD5E1),
                                    startAngle = -90f + correctAngle + wrongAngle,
                                    sweepAngle = unansAngle,
                                    useCenter = false,
                                    style = Stroke(strokeWidth, cap = StrokeCap.Round),
                                    topLeft = topLeft,
                                    size = rectSize
                                )
                            }
                            // Donut Center Text
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$percentage%",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Accuracy",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Score metrics row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricBlock(label = "Correct", value = "$correctCount", Color(0xFF10B981))
                            MetricBlock(label = "Wrong", value = "$wrongCount", Color(0xFFEF4444))
                            MetricBlock(label = "Unanswered", value = "$unansweredCount", Color(0xFF64748B))
                            MetricBlock(label = "Time Taken", value = timeTakenFormatted, Color(0xFFF59E0B))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Detail review section (only if enabled by admin settings)
                if (settings.questionsVisibleAfterSubmit) {
                    Text(
                        text = "Question-wise Answer Verification",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        textAlign = TextAlign.Start
                    )

                    examQuestions.forEachIndexed { index, uiQ ->
                        val question = uiQ.question
                        val selected = responses[question.id] ?: ""
                        val isCorrect = selected == question.correctAnswer
                        val cardBorderColor = when {
                            selected.isBlank() -> Color(0xFFCBD5E1)
                            isCorrect -> Color(0xFF10B981).copy(alpha = 0.5f)
                            else -> Color(0xFFEF4444).copy(alpha = 0.5f)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .border(1.dp, cardBorderColor, RoundedCornerShape(12.dp)),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Question ${index + 1}",
                                        fontSize = 12.sp,
                                        color = Color(0xFF4F46E5),
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        text = when {
                                            selected.isBlank() -> "Unanswered"
                                            isCorrect -> "Correct (+1.0)"
                                            else -> "Wrong (-${settings.negativeScore})"
                                        },
                                        fontSize = 12.sp,
                                        color = when {
                                            selected.isBlank() -> Color(0xFF64748B)
                                            isCorrect -> Color(0xFF10B981)
                                            else -> Color(0xFFEF4444)
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = question.question,
                                    fontSize = 14.sp,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.Medium
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Options indicators
                                val optionsList = listOf(
                                    "A" to question.optionA,
                                    "B" to question.optionB,
                                    "C" to question.optionC,
                                    "D" to question.optionD
                                )

                                optionsList.forEach { (letter, optText) ->
                                    val isCurrentSelected = selected == letter
                                    val isCurrentCorrect = question.correctAnswer == letter

                                    val optionBg = when {
                                        isCurrentCorrect -> Color(0xFF10B981).copy(alpha = 0.15f)
                                        isCurrentSelected -> Color(0xFFEF4444).copy(alpha = 0.15f)
                                        else -> Color.Transparent
                                    }

                                    val optionBorder = when {
                                        isCurrentCorrect -> Color(0xFF10B981)
                                        isCurrentSelected -> Color(0xFFEF4444)
                                        else -> Color(0xFFE2E8F0)
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(optionBg)
                                            .border(1.dp, optionBorder, RoundedCornerShape(8.dp))
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$letter. $optText",
                                            fontSize = 13.sp,
                                            color = if (isCurrentCorrect) Color(0xFF10B981) else if (isCurrentSelected) Color(0xFFEF4444) else Color(0xFF64748B),
                                            fontWeight = if (isCurrentCorrect || isCurrentSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        if (isCurrentCorrect) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                                        } else if (isCurrentSelected) {
                                            Icon(Icons.Default.Cancel, contentDescription = "Wrong Choice", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Friendly message that answers are hidden
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF4F46E5))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Correct answers and detailed results have been hidden by the assessment administrator. Results will be enabled post-assessment cycle.",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                modifier = Modifier.weight(1f),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Exit Exam button
                Button(
                    onClick = { viewModel.logout() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("exit_exam_button")
                ) {
                    Text("Exit Exam Environment", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun MetricBlock(label: String, value: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(4.dp)
    ) {
        Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, fontSize = 11.sp, color = Color(0xFF94A3B8))
    }
}
