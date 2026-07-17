package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "candidates")
data class Candidate(
    @PrimaryKey val candidateId: String,
    val name: String,
    val email: String,
    val mobile: String,
    val registrationNo: String,
    val passwordHash: String,
    val examStarted: Boolean = false,
    val examSubmitted: Boolean = false,
    val score: Double = 0.0,
    val warnings: Int = 0,
    val startTime: Long = 0,
    val endTime: Long = 0,
    val remainingSeconds: Int = 1800 // 30 mins by default
)

@Entity(tableName = "questions")
data class Question(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String // "A", "B", "C", "D"
)

@Entity(tableName = "responses", primaryKeys = ["candidateId", "questionId"])
data class Response(
    val candidateId: String,
    val questionId: Int,
    val selectedOption: String, // "A", "B", "C", "D", or ""
    val timeAnswered: Long = System.currentTimeMillis()
)

@Entity(tableName = "admins")
data class Admin(
    @PrimaryKey val email: String,
    val passwordHash: String,
    val role: String = "ADMIN"
)

@Entity(tableName = "settings")
data class ExamSettings(
    @PrimaryKey val id: String = "global_settings",
    val maxWarnings: Int = 1,
    val immediateSubmitOnViolation: Boolean = false,
    val negativeMarking: Boolean = true,
    val negativeScore: Double = 0.25,
    val questionsVisibleAfterSubmit: Boolean = false // Hide correct answers until admin enables
)
