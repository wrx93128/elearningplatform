package com.example.e_learning_platform.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.e_learning_platform.auth.api.RemoteUserApiService
import com.example.e_learning_platform.auth.model.User
import com.example.e_learning_platform.network.ApiConfig
import com.example.e_learning_platform.network.ApiException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val isRefreshing: Boolean = false,
    val infoMessage: String? = null,
    val requiresReLogin: Boolean = false
)

class ProfileViewModel(
    private val userApi: RemoteUserApiService = RemoteUserApiService(),
    private val isMockMode: () -> Boolean = { ApiConfig.useMockApi }
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    /**
     * Pokazuje dane z sesji od razu, a potem odświeża je z serwera.
     * @param onUserUpdated wywoływane, gdy serwer zwróci zmienione dane (np. nową rolę).
     */
    fun refresh(sessionUser: User, onUserUpdated: (User) -> Unit = {}) {
        _uiState.update {
            it.copy(user = it.user ?: sessionUser, infoMessage = null, requiresReLogin = false)
        }
        if (isMockMode()) return
        if (_uiState.value.isRefreshing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            userApi.getMe().fold(
                onSuccess = { remote ->
                    // /users/me nie zwraca tokenu — zachowujemy ten z sesji
                    val merged = remote.copy(token = sessionUser.token)
                    _uiState.update { it.copy(isRefreshing = false, user = merged) }
                    if (merged != sessionUser) onUserUpdated(merged)
                },
                onFailure = { error ->
                    val unauthorized = error is ApiException && error.code == 401
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            requiresReLogin = unauthorized,
                            infoMessage = if (unauthorized) {
                                "Sesja wygasła. Zaloguj się ponownie."
                            } else {
                                error.localizedMessage
                            }
                        )
                    }
                }
            )
        }
    }
}
