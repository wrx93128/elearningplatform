package com.example.e_learning_platform.quiz.api

import com.example.e_learning_platform.quiz.model.CreateQuizRequest
import com.example.e_learning_platform.quiz.model.QuizForEditing
import com.example.e_learning_platform.quiz.model.Quiz
import com.example.e_learning_platform.quiz.model.QuizResult
import com.example.e_learning_platform.quiz.model.QuizSubmissionRequest
import com.example.e_learning_platform.quiz.model.QuizSummary
import com.example.e_learning_platform.quiz.model.SubmissionHistoryItem
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface QuizNetworkApi {

    @POST("api/quizzes")
    suspend fun createQuiz(@Body request: CreateQuizRequest): Response<Quiz>

    @GET("api/quizzes")
    suspend fun getQuizzes(): Response<List<QuizSummary>>

    @GET("api/quizzes/submissions/me")
    suspend fun getMySubmissions(): Response<List<SubmissionHistoryItem>>

    @GET("api/quizzes/{id}/edit")
    suspend fun getQuizForEditing(@Path("id") id: String): Response<QuizForEditing>

    @PUT("api/quizzes/{id}")
    suspend fun updateQuiz(@Path("id") id: String, @Body request: CreateQuizRequest): Response<Quiz>

    @DELETE("api/quizzes/{id}")
    suspend fun deleteQuiz(@Path("id") id: String): Response<Unit>

    @GET("api/quizzes/{id}")
    suspend fun getQuizById(@Path("id") id: String): Response<Quiz>

    @POST("api/quizzes/submit")
    suspend fun submitQuiz(@Body submission: QuizSubmissionRequest): Response<QuizResult>

    @POST("api/quizzes/{id}/submit")
    suspend fun submitQuizWithId(
        @Path("id") id: String,
        @Body submission: QuizSubmissionRequest
    ): Response<QuizResult>
}
