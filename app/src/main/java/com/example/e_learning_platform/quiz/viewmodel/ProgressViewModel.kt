package com.example.e_learning_platform.quiz.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.e_learning_platform.network.ApiException
import com.example.e_learning_platform.quiz.api.QuizApiService
import com.example.e_learning_platform.quiz.model.ProgressStats
import com.example.e_learning_platform.quiz.model.SubmissionHistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProgressUiState(
    val isLoading: Boolean = false,
    val history: List<SubmissionHistoryItem> = emptyList(),
    val stats: ProgressStats = ProgressStats.EMPTY,
    val errorMessage: String? = null,
    /** Token wygasł / brak sesji — trzeba zalogować się ponownie. */
    val requiresReLogin: Boolean = false,
    val hasLoadedOnce: Boolean = false
)

class ProgressViewModel(
    private val apiService: QuizApiService = QuizApiService.default
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    fun load() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, requiresReLogin = false) }
            val result = apiService.getMySubmissions()
            result.fold(
                onSuccess = { history ->
                    val sorted = history.sortedByDescending { it.submittedAt }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasLoadedOnce = true,
                            history = sorted,
                            stats = ProgressStats.from(sorted)
                        )
                    }
                },
                onFailure = { error ->
                    val unauthorized = error is ApiException && error.code == 401
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasLoadedOnce = true,
                            requiresReLogin = unauthorized,
                            errorMessage = if (unauthorized) {
                                "Sesja wygasła. Zaloguj się ponownie, aby zobaczyć swoje wyniki."
                            } else {
                                error.localizedMessage ?: "Nie udało się pobrać wyników."
                            }
                        )
                    }
                }
            )
        }
    }
}
