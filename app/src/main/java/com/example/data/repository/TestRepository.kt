package com.example.data.repository

import com.example.data.database.AppDatabase
import com.example.data.database.DatabaseSeeder
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class TestRepository(private val db: AppDatabase) {

    private val candidateDao = db.candidateDao()
    private val questionDao = db.questionDao()
    private val responseDao = db.responseDao()
    private val adminDao = db.adminDao()
    private val settingsDao = db.settingsDao()

    suspend fun seedDatabase() {
        DatabaseSeeder.seedDatabaseIfNeeded(db)
    }

    // --- Candidates ---
    fun getCandidateFlow(id: String): Flow<Candidate?> = candidateDao.getCandidateFlow(id)
    suspend fun getCandidateById(id: String): Candidate? = candidateDao.getCandidateById(id)
    suspend fun getCandidateByEmailOrRegNo(email: String, regNo: String): Candidate? = candidateDao.getCandidateByEmailOrRegNo(email, regNo)
    suspend fun getCandidateByRegNo(regNo: String): Candidate? = candidateDao.getCandidateByRegNo(regNo)
    fun getAllCandidatesFlow(): Flow<List<Candidate>> = candidateDao.getAllCandidatesFlow()
    suspend fun insertCandidate(candidate: Candidate) = candidateDao.insertCandidate(candidate)
    suspend fun updateCandidate(candidate: Candidate) = candidateDao.updateCandidate(candidate)
    suspend fun deleteCandidate(candidate: Candidate) = candidateDao.deleteCandidate(candidate)
    suspend fun resetCandidate(candidateId: String) {
        candidateDao.resetCandidate(candidateId)
        responseDao.deleteResponsesForCandidate(candidateId)
    }

    // --- Questions ---
    fun getAllQuestionsFlow(): Flow<List<Question>> = questionDao.getAllQuestionsFlow()
    suspend fun getAllQuestions(): List<Question> = questionDao.getAllQuestions()
    suspend fun insertQuestion(question: Question) = questionDao.insertQuestion(question)
    suspend fun insertQuestions(questions: List<Question>) = questionDao.insertQuestions(questions)
    suspend fun deleteQuestion(id: Int) = questionDao.deleteQuestion(id)
    suspend fun deleteAllQuestions() = questionDao.deleteAllQuestions()

    // --- Responses ---
    fun getResponsesFlow(candidateId: String): Flow<List<Response>> = responseDao.getResponsesFlow(candidateId)
    suspend fun getResponses(candidateId: String): List<Response> = responseDao.getResponses(candidateId)
    suspend fun getResponse(candidateId: String, questionId: Int): Response? = responseDao.getResponse(candidateId, questionId)
    suspend fun insertResponse(response: Response) = responseDao.insertResponse(response)
    suspend fun deleteResponsesForCandidate(candidateId: String) = responseDao.deleteResponsesForCandidate(candidateId)

    // --- Admins ---
    suspend fun getAdminByEmail(email: String): Admin? = adminDao.getAdminByEmail(email)
    suspend fun insertAdmin(admin: Admin) = adminDao.insertAdmin(admin)

    // --- Settings ---
    fun getSettingsFlow(): Flow<ExamSettings?> = settingsDao.getSettingsFlow()
    suspend fun getSettings(): ExamSettings? = settingsDao.getSettings()
    suspend fun insertSettings(settings: ExamSettings) = settingsDao.insertSettings(settings)
}
