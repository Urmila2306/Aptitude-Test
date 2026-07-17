package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingDown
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Candidate
import com.example.viewmodel.AppScreen
import com.example.viewmodel.TestViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(viewModel: TestViewModel) {
    val context = LocalContext.current

    val candidates by viewModel.allCandidates.collectAsState()
    val questions by viewModel.allQuestions.collectAsState()
    val settings by viewModel.settings.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(0) } // 0 = Candidates list, 1 = Config / Settings, 2 = Questions DB

    // Create single question state
    var newQuestionText by remember { mutableStateOf("") }
    var newOptA by remember { mutableStateOf("") }
    var newOptB by remember { mutableStateOf("") }
    var newOptC by remember { mutableStateOf("") }
    var newOptD by remember { mutableStateOf("") }
    var newCorrectAnswer by remember { mutableStateOf("A") } // A, B, C, D

    // CSV text state
    var csvPasteInput by remember { mutableStateOf("") }

    // Settings local edit states
    var maxWarningsState by remember { mutableStateOf(settings.maxWarnings.toString()) }
    var negativeScoreState by remember { mutableStateOf(settings.negativeScore.toString()) }
    var negativeMarkingState by remember { mutableStateOf(settings.negativeMarking) }
    var immediateSubmitState by remember { mutableStateOf(settings.immediateSubmitOnViolation) }
    var visibleAfterSubmitState by remember { mutableStateOf(settings.questionsVisibleAfterSubmit) }

    // Sync settings local states when settings change
    LaunchedEffect(settings) {
        maxWarningsState = settings.maxWarnings.toString()
        negativeScoreState = settings.negativeScore.toString()
        negativeMarkingState = settings.negativeMarking
        immediateSubmitState = settings.immediateSubmitOnViolation
        visibleAfterSubmitState = settings.questionsVisibleAfterSubmit
    }

    // Calculations for Analytics KPIs
    val totalRegistered = candidates.size
    val activeExams = candidates.count { it.examStarted && !it.examSubmitted }
    val completedExams = candidates.count { it.examSubmitted }
    val averageScore = if (completedExams > 0) {
        candidates.filter { it.examSubmitted }.map { it.score }.average()
    } else 0.0
    val highestScore = if (completedExams > 0) {
        candidates.filter { it.examSubmitted }.maxOf { it.score }
    } else 0.0
    val lowestScore = if (completedExams > 0) {
        candidates.filter { it.examSubmitted }.minOf { it.score }
    } else 0.0

    val totalWarningsIssued = candidates.sumOf { it.warnings }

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
                title = { Text("Assessment Admin Portal", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White),
                actions = {
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log out", tint = Color(0xFFEF4444))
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
            Column(modifier = Modifier.fillMaxSize()) {

                // 1. KPI Stats Metrics (Horizontal Scrollable Grid)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(title = "Assessees", count = "$totalRegistered", icon = Icons.Default.People, color = Color(0xFF6366F1))
                    KpiCard(title = "Live Active", count = "$activeExams", icon = Icons.Default.Circle, color = Color(0xFF10B981))
                    KpiCard(title = "Completed", count = "$completedExams", icon = Icons.Default.Task, color = Color(0xFF8B5CF6))
                    KpiCard(title = "Avg Score", count = String.format("%.2f", averageScore), icon = Icons.Default.Percent, color = Color(0xFFF59E0B))
                    KpiCard(title = "High Score", count = String.format("%.1f", highestScore), icon = Icons.Default.Leaderboard, color = Color(0xFFEC4899))
                    KpiCard(title = "Low Score", count = String.format("%.1f", lowestScore), icon = Icons.AutoMirrored.Filled.TrendingDown, color = Color(0xFFEF4444))
                    KpiCard(title = "Violations", count = "$totalWarningsIssued", icon = Icons.Default.PrivacyTip, color = Color(0xFFFF9494))
                }

                // 2. Tab Select Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE2E8F0))
                        .padding(4.dp)
                ) {
                    TabItem(title = "Assessees", isSelected = activeTab == 0) { activeTab = 0 }
                    TabItem(title = "Proctor Config", isSelected = activeTab == 1) { activeTab = 1 }
                    TabItem(title = "Questions DB (${questions.size})", isSelected = activeTab == 2) { activeTab = 2 }
                }

                // 3. Tab Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    when (activeTab) {
                        0 -> { // Candidates Tab
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Search bar & Export
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Search by name / reg...", color = Color(0xFF64748B), fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF64748B)) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF0F172A),
                                            unfocusedTextColor = Color(0xFF0F172A),
                                            focusedBorderColor = Color(0xFF4F46E5),
                                            unfocusedBorderColor = Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // Simulated CSV Export Button
                                    Button(
                                        onClick = {
                                            if (candidates.isEmpty()) {
                                                Toast.makeText(context, "No candidates to export!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val csvString = buildString {
                                                    append("CandidateID,Name,Email,Mobile,RegistrationNo,ExamStarted,ExamSubmitted,Score,Warnings,RemainingTimeSec\n")
                                                    candidates.forEach { c ->
                                                        append("${c.candidateId},\"${c.name}\",${c.email},${c.mobile},${c.registrationNo},${c.examStarted},${c.examSubmitted},${c.score},${c.warnings},${c.remainingSeconds}\n")
                                                    }
                                                }
                                                // Copy CSV to clipboard
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("Candidates Data", csvString)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "Candidates CSV copied to Clipboard!", Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "Export")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // List of candidates
                                val filtered = candidates.filter {
                                    it.name.contains(searchQuery, ignoreCase = true) ||
                                            it.registrationNo.contains(searchQuery, ignoreCase = true)
                                }

                                if (filtered.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("No matching candidates found", color = Color(0xFF94A3B8))
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(filtered) { candidate ->
                                            CandidateRow(
                                                candidate = candidate,
                                                onReset = { viewModel.resetCandidateData(candidate.candidateId) },
                                                onDelete = { viewModel.deleteCandidateData(candidate) }
                                            )
                                        }
                                        item { Spacer(modifier = Modifier.height(24.dp)) }
                                    }
                                }
                            }
                        }

                        1 -> { // Settings Tab
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 12.dp)
                            ) {
                                Text(
                                    text = "Automated Proctor Controls",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )

                                // Max Warnings field
                                OutlinedTextField(
                                    value = maxWarningsState,
                                    onValueChange = { maxWarningsState = it },
                                    label = { Text("Maximum Warnings Allowed", color = Color(0xFF64748B)) },
                                    leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFF59E0B)) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color(0xFF0F172A),
                                        unfocusedTextColor = Color(0xFF0F172A),
                                        focusedBorderColor = Color(0xFF4F46E5),
                                        unfocusedBorderColor = Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // Immediate Submit toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Force Instant Terminate", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Force immediate exam submission on very first proctor violation.", color = Color(0xFF64748B), fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = immediateSubmitState,
                                        onCheckedChange = { immediateSubmitState = it }
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Text(
                                    text = "Grading & Scoring Metric Settings",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )

                                // Negative marking toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Negative Marking Enabled", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Apply score penalties for incorrect answers.", color = Color(0xFF64748B), fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = negativeMarkingState,
                                        onCheckedChange = { negativeMarkingState = it }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Negative Score penalty field
                                AnimatedVisibility(visible = negativeMarkingState) {
                                    OutlinedTextField(
                                        value = negativeScoreState,
                                        onValueChange = { negativeScoreState = it },
                                        label = { Text("Negative Score Penalty (e.g. 0.25)", color = Color(0xFF64748B)) },
                                        leadingIcon = { Icon(Icons.Default.RemoveCircle, contentDescription = null, tint = Color(0xFFEF4444)) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF0F172A),
                                            unfocusedTextColor = Color(0xFF0F172A),
                                            focusedBorderColor = Color(0xFF4F46E5),
                                            unfocusedBorderColor = Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Text(
                                    text = "Candidate Access Controls",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(bottom = 16.dp)
                                )

                                // Visible after submit toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Reveal Verified Answers", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Reveal correct answers & detailed questions review on the result screen.", color = Color(0xFF64748B), fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = visibleAfterSubmitState,
                                        onCheckedChange = { visibleAfterSubmitState = it }
                                    )
                                }

                                Spacer(modifier = Modifier.height(28.dp))

                                // Save Settings Button
                                Button(
                                    onClick = {
                                        val warningsVal = maxWarningsState.toIntOrNull() ?: settings.maxWarnings
                                        val penaltyVal = negativeScoreState.toDoubleOrNull() ?: settings.negativeScore
                                        viewModel.updateSettings(
                                            maxWarnings = warningsVal,
                                            immediateSubmit = immediateSubmitState,
                                            negativeMarking = negativeMarkingState,
                                            negativeScore = penaltyVal,
                                            visibleAfterSubmit = visibleAfterSubmitState
                                        )
                                        Toast.makeText(context, "Proctoring settings successfully updated!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = "Save")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Apply & Commit Settings", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(30.dp))
                            }
                        }

                        2 -> { // Questions Tab
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 12.dp)
                            ) {
                                // Add Single Question form
                                Text(
                                    text = "Add Single Custom Question",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .padding(bottom = 24.dp)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        OutlinedTextField(
                                            value = newQuestionText,
                                            onValueChange = { newQuestionText = it },
                                            placeholder = { Text("Question text...", color = Color(0xFF64748B)) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color(0xFF0F172A),
                                                unfocusedTextColor = Color(0xFF0F172A),
                                                focusedBorderColor = Color(0xFF4F46E5),
                                                unfocusedBorderColor = Color(0xFFCBD5E1)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        OutlinedTextField(
                                            value = newOptA,
                                            onValueChange = { newOptA = it },
                                            placeholder = { Text("Option A...", color = Color(0xFF64748B)) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A), focusedBorderColor = Color(0xFF4F46E5), unfocusedBorderColor = Color(0xFFCBD5E1)),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = newOptB,
                                            onValueChange = { newOptB = it },
                                            placeholder = { Text("Option B...", color = Color(0xFF64748B)) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A), focusedBorderColor = Color(0xFF4F46E5), unfocusedBorderColor = Color(0xFFCBD5E1)),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = newOptC,
                                            onValueChange = { newOptC = it },
                                            placeholder = { Text("Option C...", color = Color(0xFF64748B)) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A), focusedBorderColor = Color(0xFF4F46E5), unfocusedBorderColor = Color(0xFFCBD5E1)),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = newOptD,
                                            onValueChange = { newOptD = it },
                                            placeholder = { Text("Option D...", color = Color(0xFF64748B)) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF0F172A), unfocusedTextColor = Color(0xFF0F172A), focusedBorderColor = Color(0xFF4F46E5), unfocusedBorderColor = Color(0xFFCBD5E1)),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Correct Option selector
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Correct Answer: ", color = Color(0xFF64748B), fontSize = 14.sp)
                                            listOf("A", "B", "C", "D").forEach { ans ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .clickable { newCorrectAnswer = ans }
                                                        .padding(horizontal = 8.dp)
                                                ) {
                                                    RadioButton(
                                                        selected = newCorrectAnswer == ans,
                                                        onClick = { newCorrectAnswer = ans }
                                                    )
                                                    Text(ans, color = Color(0xFF0F172A), fontSize = 14.sp)
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Button(
                                            onClick = {
                                                if (newQuestionText.isBlank() || newOptA.isBlank() || newOptB.isBlank() || newOptC.isBlank() || newOptD.isBlank()) {
                                                    Toast.makeText(context, "Please fill out all option texts!", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    viewModel.addSingleQuestion(
                                                        question = newQuestionText.trim(),
                                                        optionA = newOptA.trim(),
                                                        optionB = newOptB.trim(),
                                                        optionC = newOptC.trim(),
                                                        optionD = newOptD.trim(),
                                                        correctAnswer = newCorrectAnswer
                                                    )
                                                    // clear
                                                    newQuestionText = ""
                                                    newOptA = ""
                                                    newOptB = ""
                                                    newOptC = ""
                                                    newOptD = ""
                                                    Toast.makeText(context, "Question added successfully!", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                                        ) {
                                            Text("Add Question to DB", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))

                                // CSV Question Import
                                Text(
                                    text = "Batch Import Questions via CSV",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Text(
                                    text = "Format: Question,OptionA,OptionB,OptionC,OptionD,CorrectOption (A/B/C/D)",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .padding(bottom = 24.dp)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        OutlinedTextField(
                                            value = csvPasteInput,
                                            onValueChange = { csvPasteInput = it },
                                            placeholder = { Text("Paste CSV lines here...\nExample: \"What is 2+2?\",\"3\",\"4\",\"5\",\"6\",\"B\"", color = Color(0xFF64748B)) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color(0xFF0F172A),
                                                unfocusedTextColor = Color(0xFF0F172A),
                                                focusedBorderColor = Color(0xFF4F46E5),
                                                unfocusedBorderColor = Color(0xFFCBD5E1)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(100.dp)
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row {
                                            Button(
                                                onClick = {
                                                    viewModel.importQuestionsFromCsv(csvPasteInput) { success, msg ->
                                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                        if (success) csvPasteInput = ""
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                            ) {
                                                Icon(Icons.Default.CloudUpload, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Parse & Import", fontWeight = FontWeight.Bold)
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Button(
                                                onClick = {
                                                    viewModel.deleteAllQuestions()
                                                    Toast.makeText(context, "All questions cleared!", Toast.LENGTH_SHORT).show()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                                            ) {
                                                Text("Clear All")
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, count: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .width(110.dp)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(count, fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
        }
    }
}

@Composable
private fun RowScope.TabItem(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Color(0xFF4F46E5) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) Color.White else Color(0xFF64748B),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun CandidateRow(
    candidate: Candidate,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .clickable { isExpanded = !isExpanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(candidate.name, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontSize = 15.sp)
                    Text("Reg: ${candidate.registrationNo} | Token: ${candidate.candidateId}", color = Color(0xFF64748B), fontSize = 12.sp)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                candidate.examSubmitted -> Color(0xFF10B981).copy(alpha = 0.15f)
                                candidate.examStarted -> Color(0xFF3B82F6).copy(alpha = 0.15f)
                                else -> Color(0xFF64748B).copy(alpha = 0.15f)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            candidate.examSubmitted -> "Submitted"
                            candidate.examStarted -> "Active"
                            else -> "Unstarted"
                        },
                        color = when {
                            candidate.examSubmitted -> Color(0xFF10B981)
                            candidate.examStarted -> Color(0xFF3B82F6)
                            else -> Color(0xFF64748B)
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Expanded stats / action panel
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp, modifier = Modifier.padding(bottom = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Email: ${candidate.email}", color = Color(0xFF64748B), fontSize = 12.sp)
                            Text("Mobile: ${candidate.mobile}", color = Color(0xFF64748B), fontSize = 12.sp)
                            Text("Warnings triggered: ${candidate.warnings}", color = if (candidate.warnings > 0) Color(0xFFEF4444) else Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (candidate.examSubmitted) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Final Score", color = Color(0xFF4F46E5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(String.format("%.2f", candidate.score), color = Color(0xFF0F172A), fontSize = 20.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        // Reset Candidate Button
                        Button(
                            onClick = {
                                onReset()
                                isExpanded = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(36.dp).testTag("reset_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset Exam", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Delete Candidate Button
                        Button(
                            onClick = {
                                onDelete()
                                isExpanded = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(36.dp).testTag("delete_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete Profile", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
