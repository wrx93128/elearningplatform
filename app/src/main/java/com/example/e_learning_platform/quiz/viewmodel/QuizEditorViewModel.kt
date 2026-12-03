package com.example.e_learning_platform.quiz.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.e_learning_platform.quiz.api.QuizApiService
import com.example.e_learning_platform.quiz.model.Quiz
import com.example.e_learning_platform.quiz.model.QuizValidationResult
import com.example.e_learning_platform.quiz.state.QuizCreationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizEditorUiState(
    val form: QuizCreationState = QuizCreationState(),
    /** null = tworzenie nowego quizu, w przeciwnym razie edycja istniejącego. */
    val editingQuizId: String? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val loadError: String? = null,
    val validationErrors: List<String>? = null,
    val submitError: String? = null,
    val savedQuiz: Quiz? = null
) {
    val isEditMode: Boolean get() = editingQuizId != null
}

/**
 * Stan kreatora quizu trzymany w ViewModelu — przetrwa obrót ekranu.
 * Obsługuje tworzenie (POST) i edycję (GET /edit + PUT).
 */
class QuizEditorViewModel(
    private val apiService: QuizApiService = QuizApiService.default
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizEditorUiState())
    val uiState: StateFlow<QuizEditorUiState> = _uiState.asStateFlow()

    private var initialized = false

    fun init(quizId: String?) {
        if (initialized) return
        initialized = true
        if (quizId == null) return
        _uiState.update { it.copy(editingQuizId = quizId) }
        loadForEditing()
    }

    fun loadForEditing() {
        val quizId = _uiState.value.editingQuizId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            apiService.getQuizForEditing(quizId).fold(
                onSuccess = { quiz ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            form = QuizCreationState(
                                title = quiz.title,
                                description = quiz.description,
                                timeLimitMinutes = quiz.timeLimitMinutes,
                                passingPercentage = quiz.passingPercentage,
                                questions = quiz.questions
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = error.localizedMessage ?: "Nie udało się wczytać quizu do edycji."
                        )
                    }
                }
            )
        }
    }

    fun updateForm(transform: (QuizCreationState) -> QuizCreationState) {
        _uiState.update { it.copy(form = transform(it.form)) }
    }

    fun dismissValidationErrors() = _uiState.update { it.copy(validationErrors = null) }

    fun clearSubmitError() = _uiState.update { it.copy(submitError = null) }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting || state.isLoading) return

        when (val validation = state.form.validate()) {
            is QuizValidationResult.Invalid -> {
                _uiState.update { it.copy(validationErrors = validation.errors) }
                return
            }
            is QuizValidationResult.Valid -> {}
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submitError = null) }
            val request = state.form.toCreateQuizRequest()
            val result = if (state.editingQuizId == null) {
                apiService.createQuiz(request)
            } else {
                apiService.updateQuiz(state.editingQuizId, request)
            }
            result.fold(
                onSuccess = { quiz -> _uiState.update { it.copy(isSubmitting = false, savedQuiz = quiz) } },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = error.localizedMessage ?: "Nie udało się zapisać quizu."
                        )
                    }
                }
            )
        }
    }
}
