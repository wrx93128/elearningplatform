package com.example.e_learning_platform.course.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.e_learning_platform.course.data.CourseRepository
import com.example.e_learning_platform.course.model.CourseFormErrors
import com.example.e_learning_platform.course.model.CourseSectionInput
import com.example.e_learning_platform.course.model.CourseUpsertRequest
import com.example.e_learning_platform.course.model.CourseValidation
import com.example.e_learning_platform.course.model.SectionFormErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Edytowalny rozdział w formularzu; `key` zapewnia stabilne klucze listy w Compose. */
data class SectionDraft(
    val key: String = UUID.randomUUID().toString(),
    val title: String = "",
    val textContent: String = "",
    val imageUrl: String = "",
    val imageCaption: String = ""
)

data class CourseEditorUiState(
    val courseId: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val coverImageUrl: String = "",
    val sections: List<SectionDraft> = listOf(SectionDraft()),
    val errors: CourseFormErrors = CourseFormErrors(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val generalError: String? = null,
    /** Ustawiane po udanym zapisie — ekran się wtedy zamyka. */
    val savedCourseId: String? = null
) {
    val isEditMode: Boolean get() = courseId != null

    fun toRequest(): CourseUpsertRequest = CourseUpsertRequest(
        title = title,
        description = description,
        category = category,
        coverImageUrl = coverImageUrl,
        sections = sections.map {
            CourseSectionInput(
                title = it.title,
                textContent = it.textContent,
                imageUrl = it.imageUrl,
                imageCaption = it.imageCaption
            )
        }
    )
}

class CourseEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CourseRepository(application)
    private val _uiState = MutableStateFlow(CourseEditorUiState())
    val uiState: StateFlow<CourseEditorUiState> = _uiState.asStateFlow()

    private var initialized = false

    /** Wywoływane raz przy otwarciu ekranu; przy obrocie ekranu stan zostaje w ViewModelu. */
    fun init(courseId: String?) {
        if (initialized) return
        initialized = true
        if (courseId == null) return

        _uiState.update { it.copy(courseId = courseId, isLoading = true) }
        viewModelScope.launch {
            val result = repository.getCourseDetails(courseId, preferOffline = false)
            val course = result.getOrNull()
            if (course == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = result.exceptionOrNull()?.localizedMessage
                            ?: "Nie udało się wczytać kursu do edycji."
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = course.title,
                    description = course.description,
                    category = course.category,
                    coverImageUrl = course.coverImageUrl.orEmpty(),
                    sections = course.sections.sortedBy { s -> s.order }.map { s ->
                        SectionDraft(
                            title = s.title,
                            textContent = s.textContent,
                            imageUrl = s.imageUrl.orEmpty(),
                            imageCaption = s.imageCaption.orEmpty()
                        )
                    }.ifEmpty { listOf(SectionDraft()) }
                )
            }
        }
    }

    fun onTitleChange(value: String) =
        _uiState.update { it.copy(title = value, errors = it.errors.copy(title = null)) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }

    fun onCategoryChange(value: String) = _uiState.update { it.copy(category = value) }

    fun onCoverImageUrlChange(value: String) =
        _uiState.update { it.copy(coverImageUrl = value, errors = it.errors.copy(coverImageUrl = null)) }

    fun updateSection(index: Int, transform: (SectionDraft) -> SectionDraft) {
        _uiState.update { state ->
            if (index !in state.sections.indices) return@update state
            val sections = state.sections.toMutableList().also { it[index] = transform(it[index]) }
            state.copy(
                sections = sections,
                errors = state.errors.copy(sectionErrors = state.errors.sectionErrors - index)
            )
        }
    }

    fun addSection() {
        _uiState.update {
            it.copy(sections = it.sections + SectionDraft(), errors = it.errors.copy(sections = null))
        }
    }

    fun removeSection(index: Int) {
        _uiState.update { state ->
            if (state.sections.size <= 1 || index !in state.sections.indices) return@update state
            // Indeksy błędów przesuwają się po usunięciu — najprościej je wyczyścić.
            state.copy(
                sections = state.sections.filterIndexed { i, _ -> i != index },
                errors = state.errors.copy(sectionErrors = emptyMap<Int, SectionFormErrors>())
            )
        }
    }

    fun moveSection(index: Int, delta: Int) {
        _uiState.update { state ->
            val target = index + delta
            if (index !in state.sections.indices || target !in state.sections.indices) return@update state
            val sections = state.sections.toMutableList()
            val moved = sections.removeAt(index)
            sections.add(target, moved)
            state.copy(sections = sections, errors = state.errors.copy(sectionErrors = emptyMap()))
        }
    }

    fun clearGeneralError() = _uiState.update { it.copy(generalError = null) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        val request = CourseValidation.normalize(state.toRequest())
        val errors = CourseValidation.validate(request)
        if (errors.hasErrors) {
            _uiState.update {
                it.copy(errors = errors, generalError = "Popraw zaznaczone pola formularza.")
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, errors = CourseFormErrors(), generalError = null) }
        viewModelScope.launch {
            val result = if (state.courseId == null) {
                repository.createCourse(request)
            } else {
                repository.updateCourse(state.courseId, request)
            }
            result.fold(
                onSuccess = { course ->
                    _uiState.update { it.copy(isSaving = false, savedCourseId = course.id) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            generalError = error.localizedMessage
                                ?: "Nie udało się zapisać kursu. Sprawdź połączenie z serwerem."
                        )
                    }
                }
            )
        }
    }
}
