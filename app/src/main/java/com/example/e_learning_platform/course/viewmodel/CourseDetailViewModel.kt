package com.example.e_learning_platform.course.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.e_learning_platform.course.data.CourseRepository
import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSyncResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseDetailUiState(
    val course: Course? = null,
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val isLoadedFromLocalCopy: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class CourseDetailViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = CourseRepository(application)
    private val _uiState = MutableStateFlow(CourseDetailUiState())
    val uiState: StateFlow<CourseDetailUiState> = _uiState.asStateFlow()

    fun loadCourseDetails(courseId: String, preferOffline: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getCourseDetails(courseId, preferOffline = preferOffline)
            if (result.isSuccess) {
                val course = result.getOrThrow()
                _uiState.update {
                    it.copy(
                        course = course,
                        isLoading = false,
                        isLoadedFromLocalCopy = course.isDownloadedLocally
                    )
                }
            } else {
                val error = result.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error?.localizedMessage ?: "Nie udało się pobrać treści kursu"
                    )
                }
            }
        }
    }

    fun downloadOrSync(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, statusMessage = "Pobieranie/synchronizacja kursu...") }
            val result = repository.syncCourse(courseId)
            when (result) {
                is CourseSyncResult.Success -> {
                    _uiState.update { it.copy(isSyncing = false, statusMessage = result.message) }
                    loadCourseDetails(courseId, preferOffline = true)
                }
                is CourseSyncResult.Error -> {
                    _uiState.update { it.copy(isSyncing = false, errorMessage = result.errorMessage) }
                }
            }
        }
    }

    fun deleteCourse(courseId: String) {
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, errorMessage = null) }
            val result = repository.deleteCourse(courseId)
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(isDeleting = false, isDeleted = true)
                } else {
                    it.copy(
                        isDeleting = false,
                        errorMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Nie udało się usunąć kursu."
                    )
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
