package com.example.e_learning_platform.quiz

import com.example.e_learning_platform.auth.api.MockAuthApiService
import com.example.e_learning_platform.auth.model.UserRole
import com.example.e_learning_platform.quiz.api.MockQuizApiService
import com.example.e_learning_platform.quiz.model.ProgressStats
import com.example.e_learning_platform.quiz.model.QuizSubmissionRequest
import com.example.e_learning_platform.quiz.model.SubmissionDateFormatter
import com.example.e_learning_platform.quiz.model.SubmissionHistoryItem
import com.example.e_learning_platform.quiz.viewmodel.ProgressViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

private fun item(id: String, quizId: String, percentage: Double, passed: Boolean, at: String) =
    SubmissionHistoryItem(
        submissionId = id,
        quizId = quizId,
        quizTitle = "Quiz $quizId",
        score = percentage.toInt(),
        maxScore = 100,
        percentage = percentage,
        passed = passed,
        submittedAt = at
    )

class ProgressStatsTest {

    @Test
    fun emptyHistory_givesEmptyStats() {
        assertEquals(ProgressStats.EMPTY, ProgressStats.from(emptyList()))
        assertEquals(0.0, ProgressStats.EMPTY.passRate, 0.0)
    }

    @Test
    fun computesTotalsAndPerQuizBest() {
        val stats = ProgressStats.from(
            listOf(
                item("1", "a", 40.0, false, "2026-12-01T10:00:00"),
                item("2", "a", 80.0, true, "2026-12-02T10:00:00"),
                item("3", "b", 30.0, false, "2026-12-03T10:00:00")
            )
        )

        assertEquals(3, stats.totalAttempts)
        assertEquals(1, stats.passedAttempts)
        assertEquals(50.0, stats.averagePercentage, 0.001)
        assertEquals(80.0, stats.bestPercentage, 0.001)
        assertEquals(2, stats.quizzesAttempted)
        assertEquals(1, stats.quizzesPassed)

        // Najnowszy quiz na górze
        assertEquals(listOf("b", "a"), stats.perQuiz.map { it.quizId })
        val quizA = stats.perQuiz.single { it.quizId == "a" }
        assertEquals(2, quizA.attempts)
        assertEquals(80.0, quizA.bestPercentage, 0.001)
        assertTrue(quizA.everPassed)
    }
}

class SubmissionDateFormatterTest {

    @Test
    fun naiveBackendTimestamp_isTreatedAsUtc() {
        assertEquals(
            "03.12.2026 19:37",
            SubmissionDateFormatter.format("2026-12-03T18:37:56.837215", ZoneOffset.ofHours(1))
        )
    }

    @Test
    fun timestampWithZone_isParsed() {
        assertEquals("03.12.2026 18:37", SubmissionDateFormatter.format("2026-12-03T18:37:00Z", ZoneOffset.UTC))
    }

    @Test
    fun invalidTimestamp_isReturnedAsIs() {
        assertEquals("wczoraj", SubmissionDateFormatter.format("wczoraj"))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun load_showsSubmittedQuizResults() = runTest {
        val api = MockQuizApiService()
        api.submitQuiz(QuizSubmissionRequest(quizId = "sample-quiz-1", answers = emptyList())).getOrThrow()

        val viewModel = ProgressViewModel(api)
        viewModel.load()
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.hasLoadedOnce)
        assertEquals(1, state.history.size)
        assertEquals(1, state.stats.totalAttempts)
        assertFalse(state.history.single().passed)
    }
}

class MockAuthTokenTest {

    @Test
    fun login_returnsTokenAndAdminRole() = runTest {
        val user = MockAuthApiService(networkDelayMs = 0).login("admin@admin.com", "admin").getOrThrow()
        assertTrue(!user.token.isNullOrBlank())
        assertEquals(UserRole.ADMIN, user.role)
        assertTrue(user.canManageCourses)
    }

    @Test
    fun register_createsStudentWithToken() = runTest {
        val user = MockAuthApiService(networkDelayMs = 0)
            .register("Jan Kowalski", "jan@example.com", "haslo123").getOrThrow()
        assertTrue(!user.token.isNullOrBlank())
        assertEquals(UserRole.STUDENT, user.role)
        assertFalse(user.canManageCourses)
    }
}
