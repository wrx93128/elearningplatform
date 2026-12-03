package com.example.e_learning_platform.quiz.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Element odpowiedzi GET /api/quizzes/submissions/me. */
@Serializable
data class SubmissionHistoryItem(
    @SerialName("submissionId") val submissionId: String,
    @SerialName("quizId") val quizId: String,
    @SerialName("quizTitle") val quizTitle: String,
    @SerialName("score") val score: Int,
    @SerialName("maxScore") val maxScore: Int,
    @SerialName("percentage") val percentage: Double,
    @SerialName("passed") val passed: Boolean,
    @SerialName("submittedAt") val submittedAt: String
)

/** Najlepszy wynik i liczba podejść dla jednego quizu. */
data class QuizProgress(
    val quizId: String,
    val quizTitle: String,
    val attempts: Int,
    val bestPercentage: Double,
    val everPassed: Boolean,
    val lastSubmittedAt: String
)

data class ProgressStats(
    val totalAttempts: Int,
    val passedAttempts: Int,
    val averagePercentage: Double,
    val bestPercentage: Double,
    val quizzesAttempted: Int,
    val quizzesPassed: Int,
    val perQuiz: List<QuizProgress>
) {
    val passRate: Double
        get() = if (totalAttempts == 0) 0.0 else passedAttempts * 100.0 / totalAttempts

    companion object {
        val EMPTY = ProgressStats(0, 0, 0.0, 0.0, 0, 0, emptyList())

        /** Liczy statystyki z historii podejść (kolejność wejściowa dowolna). */
        fun from(history: List<SubmissionHistoryItem>): ProgressStats {
            if (history.isEmpty()) return EMPTY

            val perQuiz = history
                .groupBy { it.quizId }
                .map { (quizId, items) ->
                    val latest = items.maxBy { it.submittedAt }
                    QuizProgress(
                        quizId = quizId,
                        quizTitle = latest.quizTitle,
                        attempts = items.size,
                        bestPercentage = items.maxOf { it.percentage },
                        everPassed = items.any { it.passed },
                        lastSubmittedAt = latest.submittedAt
                    )
                }
                .sortedByDescending { it.lastSubmittedAt }

            return ProgressStats(
                totalAttempts = history.size,
                passedAttempts = history.count { it.passed },
                averagePercentage = history.sumOf { it.percentage } / history.size,
                bestPercentage = history.maxOf { it.percentage },
                quizzesAttempted = perQuiz.size,
                quizzesPassed = perQuiz.count { it.everPassed },
                perQuiz = perQuiz
            )
        }
    }
}

object SubmissionDateFormatter {

    private val outputFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    /**
     * Backend (SQLite) zwraca czas UTC bez strefy, np. "2026-12-03T18:37:56.837215";
     * wersja ze strefą ("...Z" / "+01:00") też jest obsługiwana. Wynik w strefie urządzenia.
     */
    fun format(raw: String, zone: ZoneId = ZoneId.systemDefault()): String {
        val instant = runCatching { OffsetDateTime.parse(raw).toInstant() }
            .recoverCatching { LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC) }
            .getOrNull()
            ?: return raw
        return outputFormat.format(instant.atZone(zone))
    }
}
