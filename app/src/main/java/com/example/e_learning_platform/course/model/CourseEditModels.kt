package com.example.e_learning_platform.course.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Rozdział w żądaniu POST/PUT /api/courses. */
@Serializable
data class CourseSectionInput(
    @SerialName("title") val title: String,
    @SerialName("textContent") val textContent: String,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("imageCaption") val imageCaption: String? = null
)

/** Treść żądania POST /api/courses (tworzenie) i PUT /api/courses/{id} (pełna podmiana). */
@Serializable
data class CourseUpsertRequest(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("category") val category: String = "Ogólne",
    @SerialName("coverImageUrl") val coverImageUrl: String? = null,
    @SerialName("sections") val sections: List<CourseSectionInput>
)

fun Course.toUpsertRequest(): CourseUpsertRequest = CourseUpsertRequest(
    title = title,
    description = description,
    category = category,
    coverImageUrl = coverImageUrl,
    sections = sections.sortedBy { it.order }.map {
        CourseSectionInput(
            title = it.title,
            textContent = it.textContent,
            imageUrl = it.imageUrl,
            imageCaption = it.imageCaption
        )
    }
)

/** Błędy walidacji formularza kursu (null = pole poprawne). */
data class CourseFormErrors(
    val title: String? = null,
    val coverImageUrl: String? = null,
    val sections: String? = null,
    val sectionErrors: Map<Int, SectionFormErrors> = emptyMap()
) {
    val hasErrors: Boolean
        get() = title != null || coverImageUrl != null || sections != null ||
            sectionErrors.values.any { it.hasErrors }
}

data class SectionFormErrors(
    val title: String? = null,
    val textContent: String? = null,
    val imageUrl: String? = null
) {
    val hasErrors: Boolean get() = title != null || textContent != null || imageUrl != null
}

/** Walidacja formularza kursu — te same reguły co w backendzie (app/courses/schemas.py). */
object CourseValidation {

    const val MAX_TITLE_LENGTH = 255

    fun validate(request: CourseUpsertRequest): CourseFormErrors {
        val sectionErrors = request.sections.mapIndexedNotNull { index, section ->
            val errors = SectionFormErrors(
                title = when {
                    section.title.isBlank() -> "Tytuł rozdziału nie może być pusty."
                    section.title.trim().length > MAX_TITLE_LENGTH -> "Tytuł może mieć maks. $MAX_TITLE_LENGTH znaków."
                    else -> null
                },
                textContent = if (section.textContent.isBlank()) "Treść rozdziału nie może być pusta." else null,
                imageUrl = urlError(section.imageUrl, "Adres obrazka")
            )
            if (errors.hasErrors) index to errors else null
        }.toMap()

        return CourseFormErrors(
            title = when {
                request.title.isBlank() -> "Tytuł kursu nie może być pusty."
                request.title.trim().length > MAX_TITLE_LENGTH -> "Tytuł może mieć maks. $MAX_TITLE_LENGTH znaków."
                else -> null
            },
            coverImageUrl = urlError(request.coverImageUrl, "Adres okładki"),
            sections = if (request.sections.isEmpty()) "Kurs musi mieć co najmniej 1 rozdział." else null,
            sectionErrors = sectionErrors
        )
    }

    /** Przycina białe znaki i zamienia puste pola opcjonalne na null — tak jak backend. */
    fun normalize(request: CourseUpsertRequest): CourseUpsertRequest = request.copy(
        title = request.title.trim(),
        description = request.description.trim(),
        category = request.category.trim().ifEmpty { "Ogólne" },
        coverImageUrl = request.coverImageUrl?.trim()?.ifEmpty { null },
        sections = request.sections.map {
            it.copy(
                title = it.title.trim(),
                textContent = it.textContent.trim(),
                imageUrl = it.imageUrl?.trim()?.ifEmpty { null },
                imageCaption = it.imageCaption?.trim()?.ifEmpty { null }
            )
        }
    )

    private fun urlError(url: String?, label: String): String? {
        val cleaned = url?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        return if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            null
        } else {
            "$label musi zaczynać się od http:// lub https://."
        }
    }
}
