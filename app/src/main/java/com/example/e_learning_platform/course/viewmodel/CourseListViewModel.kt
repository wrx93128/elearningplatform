package com.example.e_learning_platform.course.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.e_learning_platform.course.api.MockCourseApiService
import com.example.e_learning_platform.course.data.CourseRepository
import com.example.e_learning_platform.course.model.CourseSection
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseSyncResult
import com.example.e_learning_platform.course.notifications.NewMaterialsScheduler
import com.example.e_learning_platform.network.ApiConfig
import com.example.e_learning_platform.network.ApiProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseListUiState(
    val courses: List<CourseSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isSyncingAll: Boolean = false,
    val isSimulatedOffline: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class CourseListViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = CourseRepository(application)
    private val _uiState = MutableStateFlow(CourseListUiState())
    val uiState: StateFlow<CourseListUiState> = _uiState.asStateFlow()

    init {
        loadCourses()
    }

    fun loadCourses() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getCourses()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        courses = result.getOrDefault(emptyList()),
                        isLoading = false
                    )
                }
            } else {
                val error = result.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error?.localizedMessage ?: "Nie udało się załadować listy kursów"
                    )
                }
            }
        }
    }

    fun downloadCourse(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Pobieranie kursu do pamięci lokalnej...") }
            val result = repository.downloadCourseForOffline(courseId)
            handleSyncResult(result)
            loadCourses()
        }
    }

    fun syncCourse(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Sprawdzanie aktualizacji kursu...") }
            val result = repository.syncCourse(courseId)
            handleSyncResult(result)
            loadCourses()
        }
    }

    fun syncAllCourses() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingAll = true, statusMessage = "Synchronizacja wszystkich pobranych kursów...") }
            val results = repository.syncAllDownloadedCourses()
            val updatedCount = results.count { it is CourseSyncResult.Success && it.isUpdated }
            val msg = if (results.isEmpty()) {
                "Brak zapisanych kursów lokalnych do synchronizacji."
            } else {
                "Synchronizacja zakończona. Zaktualizowano kursów: $updatedCount/${results.size}."
            }
            _uiState.update { it.copy(isSyncingAll = false, statusMessage = msg) }
            loadCourses()
        }
    }

    fun deleteOfflineCourse(courseId: String) {
        viewModelScope.launch {
            repository.deleteOfflineCourse(courseId)
            _uiState.update { it.copy(statusMessage = "Usunięto lokalną kopię kursu z urządzenia.") }
            loadCourses()
        }
    }

    fun toggleSimulatedOffline() {
        val nextOffline = !_uiState.value.isSimulatedOffline
        _uiState.update { it.copy(isSimulatedOffline = nextOffline) }

        if (ApiConfig.useMockApi) {
            (ApiProvider.courseApiService as? MockCourseApiService)?.setSimulatedOffline(nextOffline)
        }
        loadCourses()
    }

    fun simulateServerUpdate(courseId: String) {
        viewModelScope.launch {
            if (ApiConfig.useMockApi) {
                val mockApi = ApiProvider.courseApiService as? MockCourseApiService
                if (mockApi != null) {
                    val updateResult = mockApi.updateCourseContentOnServer(
                        courseId = courseId,
                        newTitle = null,
                        addedSections = listOf(
                            CourseSection(
                                id = "sec-update-${System.currentTimeMillis()}",
                                title = "Nowy rozdział w wersji serwerowej",
                                order = 99,
                                textContent = "Ta sekcja została dodana po stronie serwera API. Synchronizacja lokalnej kopii pobierze te zmiany i zaktualizuje lokalne pliki.",
                                imageUrl = null,
                                imageCaption = "Nowa treść z serwera API"
                            )
                        )
                    )
                    if (updateResult.isSuccess) {
                        _uiState.update {
                            it.copy(statusMessage = "Zasymulowano zmianę treści kursu na serwerze API (zwiększono wersję). Wykonaj synchronizację!")
                        }
                        // Natychmiastowe sprawdzenie nowych materiałów -> powiadomienie o aktualizacji
                        NewMaterialsScheduler.checkNow(getApplication())
                        loadCourses()
                    }
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun handleSyncResult(result: CourseSyncResult) {
        when (result) {
            is CourseSyncResult.Success -> {
                _uiState.update { it.copy(statusMessage = result.message) }
            }
            is CourseSyncResult.Error -> {
                _uiState.update { it.copy(errorMessage = result.errorMessage) }
            }
        }
    }
}
