package com.example.e_learning_platform.quiz.api

import com.example.e_learning_platform.network.ApiProvider
import com.example.e_learning_platform.quiz.model.CreateQuizRequest
import com.example.e_learning_platform.quiz.model.QuizForEditing
import com.example.e_learning_platform.quiz.model.Quiz
import com.example.e_learning_platform.quiz.model.QuizResult
import com.example.e_learning_platform.quiz.model.QuizSubmissionRequest
import com.example.e_learning_platform.quiz.model.QuizSummary
import com.example.e_learning_platform.quiz.model.SubmissionHistoryItem

interface QuizApiService {

    suspend fun createQuiz(request: CreateQuizRequest): Result<Quiz>

    suspend fun getQuizzes(): Result<List<QuizSummary>>

    suspend fun getQuizById(id: String): Result<Quiz>

    suspend fun submitQuiz(submission: QuizSubmissionRequest): Result<QuizResult>

    /** Pełny quiz z poprawnymi odpowiedziami — tylko dla autora lub administratora. */
    suspend fun getQuizForEditing(id: String): Result<QuizForEditing>

    suspend fun updateQuiz(id: String, request: CreateQuizRequest): Result<Quiz>

    suspend fun deleteQuiz(id: String): Result<Unit>

    /** Historia podejść zalogowanego użytkownika (wymaga tokenu JWT). */
    suspend fun getMySubmissions(): Result<List<SubmissionHistoryItem>>

    companion object {
        val default: QuizApiService get() = ApiProvider.quizApiService
    }
}
