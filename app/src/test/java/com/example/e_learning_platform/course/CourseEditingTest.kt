package com.example.e_learning_platform.course

import com.example.e_learning_platform.course.api.MockCourseApiService
import com.example.e_learning_platform.course.model.CourseSectionInput
import com.example.e_learning_platform.course.model.CourseUpsertRequest
import com.example.e_learning_platform.course.model.CourseValidation
import com.example.e_learning_platform.course.model.toUpsertRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val validRequest = CourseUpsertRequest(
    title = "Nowy kurs",
    description = "Opis",
    category = "Testy",
    coverImageUrl = "https://example.com/cover.png",
    sections = listOf(
        CourseSectionInput(title = "Rozdział 1", textContent = "Treść 1", imageUrl = "https://example.com/1.png"),
        CourseSectionInput(title = "Rozdział 2", textContent = "Treść 2")
    )
)

class CourseValidationTest {

    @Test
    fun validRequest_hasNoErrors() {
        assertFalse(CourseValidation.validate(validRequest).hasErrors)
    }

    @Test
    fun blankTitle_isRejected() {
        val errors = CourseValidation.validate(validRequest.copy(title = "   "))
        assertNotNull(errors.title)
        assertTrue(errors.hasErrors)
    }

    @Test
    fun noSections_isRejected() {
        assertNotNull(CourseValidation.validate(validRequest.copy(sections = emptyList())).sections)
    }

    @Test
    fun invalidUrls_areRejected() {
        val errors = CourseValidation.validate(
            validRequest.copy(
                coverImageUrl = "ftp://x",
                sections = listOf(CourseSectionInput(title = "A", textContent = "B", imageUrl = "obrazek.png"))
            )
        )
        assertNotNull(errors.coverImageUrl)
        assertNotNull(errors.sectionErrors[0]?.imageUrl)
    }

    @Test
    fun blankSectionFields_reportErrorForCorrectIndex() {
        val errors = CourseValidation.validate(
            validRequest.copy(
                sections = listOf(
                    CourseSectionInput(title = "OK", textContent = "OK"),
                    CourseSectionInput(title = " ", textContent = "")
                )
            )
        )
        assertNull(errors.sectionErrors[0])
        assertNotNull(errors.sectionErrors[1]?.title)
        assertNotNull(errors.sectionErrors[1]?.textContent)
    }

    @Test
    fun normalize_trimsAndNullsEmptyOptionalFields() {
        val normalized = CourseValidation.normalize(
            validRequest.copy(
                title = "  Kurs  ",
                category = "   ",
                coverImageUrl = "  ",
                sections = listOf(CourseSectionInput(title = " A ", textContent = " B ", imageUrl = "", imageCaption = " "))
            )
        )
        assertEquals("Kurs", normalized.title)
        assertEquals("Ogólne", normalized.category)
        assertNull(normalized.coverImageUrl)
        assertEquals(CourseSectionInput(title = "A", textContent = "B"), normalized.sections.single())
    }
}

class MockCourseCrudTest {

    @Test
    fun create_update_delete_roundTrip() = runTest {
        val api = MockCourseApiService()

        val created = api.createCourse(validRequest).getOrThrow()
        assertEquals(1L, created.version)
        assertEquals(listOf(1, 2), created.sections.map { it.order })
        assertTrue(api.getCourses().getOrThrow().any { it.id == created.id })

        // Ta sama treść -> wersja bez zmian
        val unchanged = api.updateCourse(created.id, created.toUpsertRequest()).getOrThrow()
        assertEquals(1L, unchanged.version)

        // Zmieniona treść -> nowa wersja
        val updated = api.updateCourse(created.id, validRequest.copy(title = "Zmieniony")).getOrThrow()
        assertEquals(2L, updated.version)
        assertEquals("Zmieniony", updated.title)

        assertTrue(api.deleteCourse(created.id).isSuccess)
        assertTrue(api.getCourseDetails(created.id).isFailure)
        assertTrue(api.deleteCourse(created.id).isFailure)
    }
}
