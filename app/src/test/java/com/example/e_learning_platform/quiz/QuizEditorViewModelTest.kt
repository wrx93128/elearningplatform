package com.example.e_learning_platform.quiz

import com.example.e_learning_platform.auth.model.User
import com.example.e_learning_platform.auth.ui.initials
import com.example.e_learning_platform.auth.viewmodel.ProfileViewModel
import com.example.e_learning_platform.quiz.api.MockQuizApiService
import com.example.e_learning_platform.quiz.model.QuizSubmissionRequest
import com.example.e_learning_platform.quiz.viewmodel.QuizEditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizEditorViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var api: MockQuizApiService

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        api = MockQuizApiService()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun editMode_loadsQuizWithCorrectAnswers() = runTest {
        val viewModel = QuizEditorViewModel(api)
        viewModel.init("sample-quiz-1")
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditMode)
        assertFalse(state.isLoading)
        assertEquals("Kotlin & Android Basics", state.form.title)
        assertEquals(2, state.form.questions.size)
        assertTrue(state.form.questions.first().options.any { it.isCorrect })
    }

    @Test
    fun editMode_savesChangesWithUpdate() = runTest {
        val viewModel = QuizEditorViewModel(api)
        viewModel.init("sample-quiz-1")
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.updateForm { it.updateTitle("Zmieniony tytuł") }
        viewModel.submit()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals("Zmieniony tytuł", viewModel.uiState.value.savedQuiz?.title)
        assertEquals("Zmieniony tytuł", api.getQuizById("sample-quiz-1").getOrThrow().title)
        assertEquals(1, api.getQuizzes().getOrThrow().size)
    }

    @Test
    fun invalidForm_showsValidationErrorsWithoutSaving() = runTest {
        val viewModel = QuizEditorViewModel(api)
        viewModel.init(null)

        viewModel.submit() // pusty tytuł i treść pytania
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.validationErrors)
        assertNull(state.savedQuiz)
        viewModel.dismissValidationErrors()
        assertNull(viewModel.uiState.value.validationErrors)
    }

    @Test
    fun unknownQuiz_showsLoadError() = runTest {
        val viewModel = QuizEditorViewModel(api)
        viewModel.init("missing")
        dispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.loadError)
    }
}

class MockQuizManagementTest {

    @Test
    fun deleteQuiz_removesQuizAndItsHistory() = runTest {
        val api = MockQuizApiService()
        api.submitQuiz(QuizSubmissionRequest(quizId = "sample-quiz-1", answers = emptyList()))

        assertTrue(api.deleteQuiz("sample-quiz-1").isSuccess)
        assertTrue(api.getQuizzes().getOrThrow().isEmpty())
        assertTrue(api.getMySubmissions().getOrThrow().isEmpty())
        assertTrue(api.deleteQuiz("sample-quiz-1").isFailure)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun mockMode_showsSessionUserWithoutNetwork() = runTest {
        val user = User(id = "1", name = "Jan Kowalski", email = "jan@example.com", token = "t")
        val viewModel = ProfileViewModel(isMockMode = { true })

        viewModel.refresh(user)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(user, viewModel.uiState.value.user)
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun initials_areBuiltFromName() {
        assertEquals("JK", initials("Jan Kowalski"))
        assertEquals("A", initials("admin"))
        assertEquals("AM", initials("  anna  maria  bąk "))
        assertEquals("?", initials("   "))
    }
}
