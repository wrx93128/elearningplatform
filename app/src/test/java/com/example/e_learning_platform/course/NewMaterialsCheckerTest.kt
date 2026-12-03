package com.example.e_learning_platform.course

import com.example.e_learning_platform.course.api.MockCourseApiService
import com.example.e_learning_platform.course.model.CourseSection
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.notifications.CourseSnapshotStore
import com.example.e_learning_platform.course.notifications.MaterialChange
import com.example.e_learning_platform.course.notifications.NewMaterialsChecker
import com.example.e_learning_platform.course.notifications.NewMaterialsDetector
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemorySnapshotStore(var snapshot: Map<String, Long>? = null) : CourseSnapshotStore {
    override fun load(): Map<String, Long>? = snapshot
    override fun save(snapshot: Map<String, Long>) {
        this.snapshot = snapshot
    }
}

class NewMaterialsDetectorTest {

    private fun summary(id: String, version: Long) = CourseSummary(id = id, title = "Kurs $id", version = version)

    @Test
    fun firstRun_returnsNoChanges() {
        val changes = NewMaterialsDetector.detect(null, listOf(summary("a", 1)))
        assertTrue(changes.isEmpty())
    }

    @Test
    fun detectsNewAndUpdatedCourses_ignoresUnchanged() {
        val previous = mapOf("a" to 1L, "b" to 2L)
        val current = listOf(summary("a", 1), summary("b", 3), summary("c", 1))

        val changes = NewMaterialsDetector.detect(previous, current)

        assertEquals(
            listOf(
                MaterialChange.UpdatedCourse("b", "Kurs b", previousVersion = 2, newVersion = 3),
                MaterialChange.NewCourse("c", "Kurs c")
            ),
            changes
        )
    }

    @Test
    fun removedCourse_isNotReported() {
        val changes = NewMaterialsDetector.detect(mapOf("a" to 1L, "gone" to 1L), listOf(summary("a", 1)))
        assertTrue(changes.isEmpty())
    }
}

class NewMaterialsCheckerTest {

    private lateinit var api: MockCourseApiService
    private lateinit var store: InMemorySnapshotStore
    private lateinit var checker: NewMaterialsChecker

    @Before
    fun setUp() {
        api = MockCourseApiService()
        store = InMemorySnapshotStore()
        checker = NewMaterialsChecker(api, store)
    }

    @Test
    fun firstCheck_savesBaselineWithoutChanges() = runTest {
        val changes = checker.check().getOrThrow()

        assertTrue(changes.isEmpty())
        assertEquals(
            mapOf("course-android-101" to 1L, "course-kotlin-coroutines" to 1L),
            store.snapshot
        )
    }

    @Test
    fun serverUpdate_isReportedOnce() = runTest {
        checker.check()
        api.updateCourseContentOnServer(
            courseId = "course-android-101",
            addedSections = listOf(CourseSection(id = "new", title = "Nowy", order = 4, textContent = "x"))
        )

        val changes = checker.check().getOrThrow()
        assertEquals(1, changes.size)
        val change = changes.single() as MaterialChange.UpdatedCourse
        assertEquals("course-android-101", change.courseId)
        assertEquals(2L, change.newVersion)

        // Kolejne sprawdzenie bez zmian na serwerze nie zgłasza ponownie tej samej aktualizacji
        assertTrue(checker.check().getOrThrow().isEmpty())
    }

    @Test
    fun networkFailure_keepsSnapshotUntouched() = runTest {
        api.setSimulatedOffline(true)

        val result = checker.check()

        assertTrue(result.isFailure)
        assertNull(store.snapshot)
    }
}
