package com.example.reater.models

import com.google.gson.annotations.SerializedName

data class QuizAnswer(
    @SerializedName("question_code")
    val questionCode: String,

    @SerializedName("option_code")
    val optionCode: String
)

data class QuizSubmitRequest(
    @SerializedName("answers")
    val answers: List<QuizAnswer>
)

data class QuizResult(
    @SerializedName("marks_obtained")
    val marksObtained: Int = 0,

    @SerializedName("max_marks")
    val maxMarks: Int = 0,

    @SerializedName("correct_count")
    val correctCount: Int = 0,

    @SerializedName("total_questions")
    val totalQuestions: Int = 0
)

data class ProctoringIncidentRequest(
    @SerializedName("incident_type")
    val incidentType: String,

    @SerializedName("question_number")
    val questionNumber: Int
)
