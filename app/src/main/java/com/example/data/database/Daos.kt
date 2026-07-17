package com.example.data.database

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CandidateDao {
    @Query("SELECT * FROM candidates WHERE candidateId = :id")
    fun getCandidateFlow(id: String): Flow<Candidate?>

    @Query("SELECT * FROM candidates WHERE candidateId = :id")
    suspend fun getCandidateById(id: String): Candidate?

    @Query("SELECT * FROM candidates WHERE email = :email OR registrationNo = :regNo LIMIT 1")
    suspend fun getCandidateByEmailOrRegNo(email: String, regNo: String): Candidate?

    @Query("SELECT * FROM candidates WHERE registrationNo = :regNo LIMIT 1")
    suspend fun getCandidateByRegNo(regNo: String): Candidate?

    @Query("SELECT * FROM candidates ORDER BY name ASC")
    fun getAllCandidatesFlow(): Flow<List<Candidate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCandidate(candidate: Candidate)

    @Update
    suspend fun updateCandidate(candidate: Candidate)

    @Delete
    suspend fun deleteCandidate(candidate: Candidate)

    @Query("UPDATE candidates SET examStarted = 0, examSubmitted = 0, score = 0.0, warnings = 0, startTime = 0, endTime = 0, remainingSeconds = 1800 WHERE candidateId = :candidateId")
    suspend fun resetCandidate(candidateId: String)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions")
    fun getAllQuestionsFlow(): Flow<List<Question>>

    @Query("SELECT * FROM questions")
    suspend fun getAllQuestions(): List<Question>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: Question)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<Question>)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestion(id: Int)

    @Query("DELETE FROM questions")
    suspend fun deleteAllQuestions()
}

@Dao
interface ResponseDao {
    @Query("SELECT * FROM responses WHERE candidateId = :candidateId")
    fun getResponsesFlow(candidateId: String): Flow<List<Response>>

    @Query("SELECT * FROM responses WHERE candidateId = :candidateId")
    suspend fun getResponses(candidateId: String): List<Response>

    @Query("SELECT * FROM responses WHERE candidateId = :candidateId AND questionId = :questionId LIMIT 1")
    suspend fun getResponse(candidateId: String, questionId: Int): Response?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResponse(response: Response)

    @Query("DELETE FROM responses WHERE candidateId = :candidateId")
    suspend fun deleteResponsesForCandidate(candidateId: String)
}

@Dao
interface AdminDao {
    @Query("SELECT * FROM admins WHERE email = :email LIMIT 1")
    suspend fun getAdminByEmail(email: String): Admin?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmin(admin: Admin)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 'global_settings' LIMIT 1")
    fun getSettingsFlow(): Flow<ExamSettings?>

    @Query("SELECT * FROM settings WHERE id = 'global_settings' LIMIT 1")
    suspend fun getSettings(): ExamSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: ExamSettings)
}
