package com.example.data.database

import com.example.data.model.*

object DatabaseSeeder {
    suspend fun seedDatabaseIfNeeded(db: AppDatabase) {
        val adminDao = db.adminDao()
        val settingsDao = db.settingsDao()
        val questionDao = db.questionDao()

        // 1. Seed Admin
        if (adminDao.getAdminByEmail("admin@test.com") == null) {
            adminDao.insertAdmin(
                Admin(
                    email = "admin@test.com",
                    passwordHash = "admin123",
                    role = "ADMIN"
                )
            )
        }

        // 2. Seed Settings
        if (settingsDao.getSettings() == null) {
            settingsDao.insertSettings(
                ExamSettings(
                    id = "global_settings",
                    maxWarnings = 1,
                    immediateSubmitOnViolation = false,
                    negativeMarking = true,
                    negativeScore = 0.25,
                    questionsVisibleAfterSubmit = false
                )
            )
        }

        // 3. Seed 30 Questions if empty
        val existingQuestions = questionDao.getAllQuestions()
        if (existingQuestions.isEmpty()) {
            val questions = listOf(
                // --- Quantitative Aptitude ---
                Question(
                    question = "A car travels at a speed of 60 km/h. How much distance does it travel in 45 minutes?",
                    optionA = "30 km",
                    optionB = "45 km",
                    optionC = "50 km",
                    optionD = "40 km",
                    correctAnswer = "B"
                ),
                Question(
                    question = "If 15 men can complete a work in 20 days, how many days will 10 men take to complete the same work?",
                    optionA = "25 days",
                    optionB = "30 days",
                    optionC = "35 days",
                    optionD = "15 days",
                    correctAnswer = "B"
                ),
                Question(
                    question = "The average of five consecutive odd numbers is 61. What is the difference between the highest and lowest numbers?",
                    optionA = "4",
                    optionB = "8",
                    optionC = "6",
                    optionD = "10",
                    correctAnswer = "B"
                ),
                Question(
                    question = "What is 15% of 34% of 1200?",
                    optionA = "61.2",
                    optionB = "72.4",
                    optionC = "58.6",
                    optionD = "64.8",
                    correctAnswer = "A"
                ),
                Question(
                    question = "A person sold an article at a loss of 15%. If he had sold it for $200 more, he would have gained 10%. What is the cost price?",
                    optionA = "$800",
                    optionB = "$1000",
                    optionC = "$750",
                    optionD = "$900",
                    correctAnswer = "A"
                ),
                Question(
                    question = "The ratio of the ages of A and B is 4:5. After 6 years, the ratio becomes 5:6. What is the present age of A?",
                    optionA = "24 years",
                    optionB = "20 years",
                    optionC = "30 years",
                    optionD = "18 years",
                    correctAnswer = "A"
                ),
                Question(
                    question = "A sum of money doubles itself in 8 years at simple interest. What is the rate of interest per annum?",
                    optionA = "10.5%",
                    optionB = "12.5%",
                    optionC = "15%",
                    optionD = "8%",
                    correctAnswer = "B"
                ),
                Question(
                    question = "A train 120 meters long passes a telegraph post in 6 seconds. Find the speed of the train in km/h.",
                    optionA = "72 km/h",
                    optionB = "60 km/h",
                    optionC = "80 km/h",
                    optionD = "54 km/h",
                    correctAnswer = "A"
                ),
                Question(
                    question = "A container holds 40 liters of milk. 4 liters are removed and replaced with water. This process is repeated once more. How much milk is left?",
                    optionA = "32.4 liters",
                    optionB = "36 liters",
                    optionC = "34.2 liters",
                    optionD = "32 liters",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Find the greatest number that will divide 148, 246, and 623 leaving remainders of 4, 6, and 11 respectively.",
                    optionA = "12",
                    optionB = "16",
                    optionC = "18",
                    optionD = "24",
                    correctAnswer = "B"
                ),

                // --- Logical Reasoning ---
                Question(
                    question = "Find the next term in the series: 2, 6, 12, 20, 30, ?",
                    optionA = "38",
                    optionB = "42",
                    optionC = "46",
                    optionD = "40",
                    correctAnswer = "B"
                ),
                Question(
                    question = "In a certain code, 'TEMPLE' is written as 'VHQROH'. How is 'CHURCH' written in that code?",
                    optionA = "EKWTHE",
                    optionB = "FJVUID",
                    optionC = "EHWUFK",
                    optionD = "DKWUGK",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Point A is 10m to the South of Point B. Point C is 12m to the East of Point B. In which direction is Point C with respect to Point A?",
                    optionA = "North-East",
                    optionB = "South-West",
                    optionC = "North-West",
                    optionD = "South-East",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Introducing a man, a woman said, 'His wife is the only daughter of my father.' How is the man related to the woman?",
                    optionA = "Brother-in-law",
                    optionB = "Husband",
                    optionC = "Brother",
                    optionD = "Father",
                    correctAnswer = "B"
                ),
                Question(
                    question = "If '+' means 'x', '-' means '÷', 'x' means '-' and '÷' means '+', what is the value of: 8 + 4 - 2 x 5 ÷ 3?",
                    optionA = "12",
                    optionB = "14",
                    optionC = "10",
                    optionD = "16",
                    correctAnswer = "B"
                ),
                Question(
                    question = "Choose the odd one out from the given options.",
                    optionA = "Mercury",
                    optionB = "Venus",
                    optionC = "Earth",
                    optionD = "Moon",
                    correctAnswer = "D"
                ),
                Question(
                    question = "Statements: Some keys are locks. Some locks are drawers. All drawers are tables. Conclusions: I. Some tables are locks. II. Some drawers are keys.",
                    optionA = "Only conclusion I follows",
                    optionB = "Only conclusion II follows",
                    optionC = "Both I and II follow",
                    optionD = "Neither I nor II follows",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Find the missing number in the sequence: 3, 5, 9, 17, 33, ?",
                    optionA = "65",
                    optionB = "60",
                    optionC = "55",
                    optionD = "49",
                    correctAnswer = "A"
                ),
                Question(
                    question = "If all letters of the word 'PRIMITIVE' are arranged in alphabetical order from left to right, how many letters remain unchanged in their positions?",
                    optionA = "None",
                    optionB = "One",
                    optionC = "Two",
                    optionD = "Three",
                    correctAnswer = "B"
                ),
                Question(
                    question = "Six people P, Q, R, S, T, and U are sitting in a circle facing the center. P is opposite to Q, R is between P and T, and S is to the immediate left of Q. Who is opposite to S?",
                    optionA = "R",
                    optionB = "T",
                    optionC = "U",
                    optionD = "P",
                    correctAnswer = "A"
                ),

                // --- Verbal Ability ---
                Question(
                    question = "Choose the synonym of 'METICULOUS'.",
                    optionA = "Careless",
                    optionB = "Scrupulous",
                    optionC = "Sluggish",
                    optionD = "Hasty",
                    correctAnswer = "B"
                ),
                Question(
                    question = "Choose the antonym of 'AMBIGUOUS'.",
                    optionA = "Vague",
                    optionB = "Clear",
                    optionC = "Obscure",
                    optionD = "Doubtful",
                    correctAnswer = "B"
                ),
                Question(
                    question = "Select the pair that expresses a relationship similar to: LIGHT : BLIND.",
                    optionA = "Speech : Dumb",
                    optionB = "Language : Deaf",
                    optionC = "Water : Thirsty",
                    optionD = "Voice : Quiet",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Fill in the blank: The company's profits ________ dramatically after they introduced the new product line.",
                    optionA = "soared",
                    optionB = "plummeted",
                    optionC = "stagnated",
                    optionD = "dwindled",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Identify the grammatically correct sentence.",
                    optionA = "Neither of the two candidates are qualified.",
                    optionB = "Neither of the two candidates is qualified.",
                    optionC = "Neither of the two candidates have qualified.",
                    optionD = "Neither of the two candidates were qualified.",
                    correctAnswer = "B"
                ),
                Question(
                    question = "Choose the correct spelling.",
                    optionA = "Accommodation",
                    optionB = "Acomodation",
                    optionC = "Accomodation",
                    optionD = "Acommodation",
                    correctAnswer = "A"
                ),
                Question(
                    question = "Complete the idiom: 'To spill the ________' (meaning to reveal a secret).",
                    optionA = "milk",
                    optionB = "beans",
                    optionC = "soup",
                    optionD = "tea",
                    correctAnswer = "B"
                ),
                Question(
                    question = "What is the meaning of the word 'EPHEMERAL'?",
                    optionA = "Long-lasting",
                    optionB = "Short-lived",
                    optionC = "Spiritual",
                    optionD = "Mysterious",
                    correctAnswer = "B"
                ),
                Question(
                    question = "Find the error part: 'She has been working (A) in this company (B) since five years (C). No error (D)'",
                    optionA = "A",
                    optionB = "B",
                    optionC = "C",
                    optionD = "D",
                    correctAnswer = "C"
                ),
                Question(
                    question = "Select the word that means 'one who is unable to pay their debts'.",
                    optionA = "Solvent",
                    optionB = "Insolvent",
                    optionC = "Borrower",
                    optionD = "Lender",
                    correctAnswer = "B"
                )
            )
            questionDao.insertQuestions(questions)
        }
    }
}
