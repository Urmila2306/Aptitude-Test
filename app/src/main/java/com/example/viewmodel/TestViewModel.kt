package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.*
import com.example.data.repository.TestRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppScreen {
    LOGIN,
    REGISTER,
    INSTRUCTIONS,
    EXAM_ACTIVE,
    RESULT_SUMMARY,
    ADMIN_LOGIN,
    ADMIN_DASHBOARD
}

data class UiQuestion(
    val question: Question,
    val shuffledOptions: List<Pair<String, String>> // Pair of original option identifier ("A", "B", "C", "D") and option text
)

class TestViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = TestRepository(db)

    // --- Navigation & Auth State ---
    private val _currentScreen = MutableStateFlow(AppScreen.LOGIN)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _currentCandidate = MutableStateFlow<Candidate?>(null)
    val currentCandidate: StateFlow<Candidate?> = _currentCandidate.asStateFlow()

    private val _isAdminLoggedIn = MutableStateFlow(false)
    val isAdminLoggedIn: StateFlow<Boolean> = _isAdminLoggedIn.asStateFlow()

    // --- Settings ---
    val settings: StateFlow<ExamSettings> = repository.getSettingsFlow()
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ExamSettings()
        )

    // --- Candidates List (Admin) ---
    val allCandidates: StateFlow<List<Candidate>> = repository.getAllCandidatesFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- All Questions ---
    val allQuestions: StateFlow<List<Question>> = repository.getAllQuestionsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Active Exam State ---
    private val _examQuestions = MutableStateFlow<List<UiQuestion>>(emptyList())
    val examQuestions: StateFlow<List<UiQuestion>> = _examQuestions.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _candidateResponses = MutableStateFlow<Map<Int, String>>(emptyMap()) // Maps questionId to selectedOption ("A", "B", "C", "D")
    val candidateResponses: StateFlow<Map<Int, String>> = _candidateResponses.asStateFlow()

    private val _markedForReview = MutableStateFlow<Set<Int>>(emptySet()) // Set of questionIds marked for review
    val markedForReview: StateFlow<Set<Int>> = _markedForReview.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(1800)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _warningsCount = MutableStateFlow(0)
    val warningsCount: StateFlow<Int> = _warningsCount.asStateFlow()

    // --- Network Connectivity Status ---
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            // Seed the database with questions, default admin, and default settings
            repository.seedDatabase()
        }
    }

    // --- Network State ---
    fun setOnlineStatus(online: Boolean) {
        _isOnline.value = online
    }

    // --- Navigation Flow ---
    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // --- Candidate Registration ---
    fun registerCandidate(
        name: String,
        email: String,
        mobile: String,
        registrationNo: String,
        passwordHash: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            if (name.isBlank() || email.isBlank() || mobile.isBlank() || registrationNo.isBlank() || passwordHash.isBlank()) {
                onResult(false, "All fields are required")
                return@launch
            }

            // Check if email or reg no already exists
            val existing = repository.getCandidateByEmailOrRegNo(email, registrationNo)
            if (existing != null) {
                onResult(false, "Registration number or Email already registered")
                return@launch
            }

            // Generate a unique token/link ID
            val candidateId = UUID.randomUUID().toString().substring(0, 8)
            val newCandidate = Candidate(
                candidateId = candidateId,
                name = name,
                email = email,
                mobile = mobile,
                registrationNo = registrationNo,
                passwordHash = passwordHash
            )

            repository.insertCandidate(newCandidate)
            _currentCandidate.value = newCandidate
            onResult(true, candidateId)
        }
    }

    // --- Candidate Login ---
    fun loginCandidate(emailOrRegNo: String, passwordHash: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            if (emailOrRegNo.isBlank() || passwordHash.isBlank()) {
                onResult(false, "Please enter all credentials")
                return@launch
            }

            val candidate = repository.getCandidateByEmailOrRegNo(emailOrRegNo, emailOrRegNo)
            if (candidate == null) {
                onResult(false, "Invalid Registration Number/Email or Password")
                return@launch
            }

            if (candidate.passwordHash != passwordHash) {
                onResult(false, "Invalid Registration Number/Email or Password")
                return@launch
            }

            if (candidate.examSubmitted) {
                onResult(false, "This candidate's exam has already been submitted. Re-entry is denied.")
                return@launch
            }

            _currentCandidate.value = candidate
            if (candidate.examStarted) {
                _currentScreen.value = AppScreen.EXAM_ACTIVE
                resumeExam(candidate)
            } else {
                _currentScreen.value = AppScreen.INSTRUCTIONS
            }
            onResult(true, "Welcome back, ${candidate.name}!")
        }
    }

    // --- Login with unique token/link ---
    fun loginWithToken(token: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            if (token.isBlank()) {
                onResult(false, "Please enter a valid Exam Token")
                return@launch
            }

            val candidate = repository.getCandidateById(token)
            if (candidate == null) {
                onResult(false, "Invalid unique exam link or token.")
                return@launch
            }

            if (candidate.examSubmitted) {
                onResult(false, "This unique exam link has already been used and submitted.")
                return@launch
            }

            _currentCandidate.value = candidate
            if (candidate.examStarted) {
                _currentScreen.value = AppScreen.EXAM_ACTIVE
                resumeExam(candidate)
            } else {
                _currentScreen.value = AppScreen.INSTRUCTIONS
            }
            onResult(true, "Exam Token Verified!")
        }
    }

    // --- Admin Authentication ---
    fun loginAdmin(email: String, passwordHash: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val admin = repository.getAdminByEmail(email)
            if (admin != null && admin.passwordHash == passwordHash) {
                _isAdminLoggedIn.value = true
                _currentScreen.value = AppScreen.ADMIN_DASHBOARD
                onResult(true, "Admin Logged In Successfully")
            } else {
                onResult(false, "Invalid Admin Credentials")
            }
        }
    }

    // --- Logout ---
    fun logout() {
        stopTimer()
        _currentCandidate.value = null
        _isAdminLoggedIn.value = false
        _currentScreen.value = AppScreen.LOGIN
    }

    // --- Start Exam ---
    fun startExam() {
        val candidate = _currentCandidate.value ?: return
        viewModelScope.launch {
            val dbQuestions = repository.getAllQuestions()
            if (dbQuestions.isEmpty()) {
                // If somehow empty, seed first
                repository.seedDatabase()
            }

            // Shuffle questions per candidate using a seed derived from candidateId
            val seed = candidate.candidateId.hashCode().toLong()
            val shuffledDbQuestions = dbQuestions.shuffled(java.util.Random(seed))

            // Create UiQuestions with shuffled options
            val uiQuestions = shuffledDbQuestions.map { q ->
                val options = listOf(
                    "A" to q.optionA,
                    "B" to q.optionB,
                    "C" to q.optionC,
                    "D" to q.optionD
                ).shuffled(java.util.Random(seed + q.id))
                UiQuestion(q, options)
            }

            _examQuestions.value = uiQuestions
            _currentQuestionIndex.value = 0
            _markedForReview.value = emptySet()

            // Fetch responses if any
            val savedResponses = repository.getResponses(candidate.candidateId)
            val responseMap = savedResponses.associate { it.questionId to it.selectedOption }
            _candidateResponses.value = responseMap

            val now = System.currentTimeMillis()
            val updatedCandidate = candidate.copy(
                examStarted = true,
                startTime = now,
                endTime = now + (1800 * 1000), // 30 minutes in future
                remainingSeconds = 1800,
                warnings = 0
            )

            repository.updateCandidate(updatedCandidate)
            _currentCandidate.value = updatedCandidate
            _remainingSeconds.value = 1800
            _warningsCount.value = 0

            _currentScreen.value = AppScreen.EXAM_ACTIVE
            startTimer()
        }
    }

    // --- Resume Exam ---
    private fun resumeExam(candidate: Candidate) {
        viewModelScope.launch {
            val dbQuestions = repository.getAllQuestions()
            val seed = candidate.candidateId.hashCode().toLong()
            val shuffledDbQuestions = dbQuestions.shuffled(java.util.Random(seed))

            val uiQuestions = shuffledDbQuestions.map { q ->
                val options = listOf(
                    "A" to q.optionA,
                    "B" to q.optionB,
                    "C" to q.optionC,
                    "D" to q.optionD
                ).shuffled(java.util.Random(seed + q.id))
                UiQuestion(q, options)
            }

            _examQuestions.value = uiQuestions
            _markedForReview.value = emptySet()

            // Fetch responses
            val savedResponses = repository.getResponses(candidate.candidateId)
            val responseMap = savedResponses.associate { it.questionId to it.selectedOption }
            _candidateResponses.value = responseMap

            // Recalculate remaining time
            val elapsedMs = System.currentTimeMillis() - candidate.startTime
            val remainingSec = 1800 - (elapsedMs / 1000).toInt()

            if (remainingSec <= 0) {
                // Time already expired! Auto-submit
                _remainingSeconds.value = 0
                submitExam()
            } else {
                _remainingSeconds.value = remainingSec
                _warningsCount.value = candidate.warnings
                startTimer()
            }
        }
    }

    // --- Timer Engine ---
    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_remainingSeconds.value > 0) {
                delay(1000)
                _remainingSeconds.value -= 1

                // Save remaining time to candidate record periodically (e.g. every second)
                _currentCandidate.value?.let { candidate ->
                    val updated = candidate.copy(
                        remainingSeconds = _remainingSeconds.value,
                        warnings = _warningsCount.value
                    )
                    repository.updateCandidate(updated)
                    _currentCandidate.value = updated
                }
            }
            // Timer expired!
            submitExam()
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // --- Question Navigation ---
    fun selectOption(questionId: Int, optionLetter: String) {
        viewModelScope.launch {
            val candidate = _currentCandidate.value ?: return@launch
            val updatedResponses = _candidateResponses.value.toMutableMap()
            updatedResponses[questionId] = optionLetter
            _candidateResponses.value = updatedResponses

            // Auto-save response instantly to Room Database
            val response = Response(
                candidateId = candidate.candidateId,
                questionId = questionId,
                selectedOption = optionLetter,
                timeAnswered = System.currentTimeMillis()
            )
            repository.insertResponse(response)
        }
    }

    fun toggleReview(questionId: Int) {
        val currentMarked = _markedForReview.value.toMutableSet()
        if (currentMarked.contains(questionId)) {
            currentMarked.remove(questionId)
        } else {
            currentMarked.add(questionId)
        }
        _markedForReview.value = currentMarked
    }

    fun nextQuestion() {
        if (_currentQuestionIndex.value < _examQuestions.value.size - 1) {
            _currentQuestionIndex.value += 1
        }
    }

    fun prevQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }

    fun jumpToQuestion(index: Int) {
        if (index in 0 until _examQuestions.value.size) {
            _currentQuestionIndex.value = index
        }
    }

    // --- Proctoring Violation Trigger ---
    fun handleProctorViolation(violationDescription: String) {
        val candidate = _currentCandidate.value ?: return
        if (candidate.examSubmitted) return

        viewModelScope.launch {
            val updatedWarnings = _warningsCount.value + 1
            _warningsCount.value = updatedWarnings

            val currentSettings = settings.value
            val shouldSubmitImmediately = currentSettings.immediateSubmitOnViolation ||
                    (updatedWarnings > currentSettings.maxWarnings)

            val updatedCandidate = candidate.copy(
                warnings = updatedWarnings,
                remainingSeconds = _remainingSeconds.value
            )
            repository.updateCandidate(updatedCandidate)
            _currentCandidate.value = updatedCandidate

            if (shouldSubmitImmediately) {
                // Over limit! Auto-submit
                submitExam()
            }
        }
    }

    // --- Submit Exam ---
    fun submitExam() {
        stopTimer()
        val candidate = _currentCandidate.value ?: return
        viewModelScope.launch {
            // Recalculate and score candidate responses
            val candidateId = candidate.candidateId
            val responses = repository.getResponses(candidateId)
            val dbQuestions = repository.getAllQuestions()

            var correctCount = 0
            var wrongCount = 0

            dbQuestions.forEach { q ->
                val response = responses.firstOrNull { it.questionId == q.id }
                if (response != null && response.selectedOption.isNotBlank()) {
                    if (response.selectedOption == q.correctAnswer) {
                        correctCount++
                    } else {
                        wrongCount++
                    }
                }
            }

            // Scoring with negative marking configuration
            val currentSettings = settings.value
            var finalScore = correctCount.toDouble()
            if (currentSettings.negativeMarking) {
                finalScore -= (wrongCount * currentSettings.negativeScore)
            }

            val updatedCandidate = candidate.copy(
                examSubmitted = true,
                score = finalScore,
                endTime = System.currentTimeMillis()
            )

            repository.updateCandidate(updatedCandidate)
            _currentCandidate.value = updatedCandidate
            _currentScreen.value = AppScreen.RESULT_SUMMARY
        }
    }

    // --- Admin Setting Updates ---
    fun updateSettings(
        maxWarnings: Int,
        immediateSubmit: Boolean,
        negativeMarking: Boolean,
        negativeScore: Double,
        visibleAfterSubmit: Boolean
    ) {
        viewModelScope.launch {
            val updatedSettings = ExamSettings(
                id = "global_settings",
                maxWarnings = maxWarnings,
                immediateSubmitOnViolation = immediateSubmit,
                negativeMarking = negativeMarking,
                negativeScore = negativeScore,
                questionsVisibleAfterSubmit = visibleAfterSubmit
            )
            repository.insertSettings(updatedSettings)
        }
    }

    // --- Reset Candidate ---
    fun resetCandidateData(candidateId: String) {
        viewModelScope.launch {
            repository.resetCandidate(candidateId)
        }
    }

    // --- Delete Candidate ---
    fun deleteCandidateData(candidate: Candidate) {
        viewModelScope.launch {
            repository.deleteCandidate(candidate)
            repository.deleteResponsesForCandidate(candidate.candidateId)
        }
    }

    // --- Add/Import Questions ---
    fun addSingleQuestion(
        question: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String
    ) {
        viewModelScope.launch {
            repository.insertQuestion(
                Question(
                    question = question,
                    optionA = optionA,
                    optionB = optionB,
                    optionC = optionC,
                    optionD = optionD,
                    correctAnswer = correctAnswer
                )
            )
        }
    }

    fun deleteAllQuestions() {
        viewModelScope.launch {
            repository.deleteAllQuestions()
        }
    }

    fun importQuestionsFromCsv(csvText: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val lines = csvText.lines()
                val parsedQuestions = mutableListOf<Question>()

                for (line in lines) {
                    if (line.isBlank()) continue
                    // Split handling simple quoted commas or simple split
                    val parts = line.split(",")
                    if (parts.size >= 6) {
                        parsedQuestions.add(
                            Question(
                                question = parts[0].trim().removeSurrounding("\""),
                                optionA = parts[1].trim().removeSurrounding("\""),
                                optionB = parts[2].trim().removeSurrounding("\""),
                                optionC = parts[3].trim().removeSurrounding("\""),
                                optionD = parts[4].trim().removeSurrounding("\""),
                                correctAnswer = parts[5].trim().removeSurrounding("\"").uppercase()
                            )
                        )
                    }
                }

                if (parsedQuestions.isNotEmpty()) {
                    repository.insertQuestions(parsedQuestions)
                    onResult(true, "Successfully imported ${parsedQuestions.size} questions!")
                } else {
                    onResult(false, "No valid questions found in CSV format. Format should be: Question,OptionA,OptionB,OptionC,OptionD,CorrectOption")
                }
            } catch (e: Exception) {
                onResult(false, "Error parsing CSV: ${e.localizedMessage}")
            }
        }
    }
}
