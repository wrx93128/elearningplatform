package com.example.e_learning_platform.course

import com.example.e_learning_platform.course.api.MockCourseApiService
import com.example.e_learning_platform.course.data.LocalCourseStorage
import com.example.e_learning_platform.course.model.CourseSection
import com.example.e_learning_platform.course.model.CourseSyncResult
import com.example.e_learning_platform.course.sync.CourseSyncManager
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class CourseSyncManagerTest {

    private lateinit var fakeDao: FakeCourseDao
    private lateinit var tempDir: File
    private lateinit var localStorage: LocalCourseStorage
    private lateinit var mockApi: MockCourseApiService
    private lateinit var syncManager: CourseSyncManager

    @Before
    fun setUp() {
        fakeDao = FakeCourseDao()
        tempDir = File(System.getProperty("java.io.tmpdir"), "sync_test_${System.currentTimeMillis()}")
        tempDir.mkdirs()

        localStorage = LocalCourseStorage(
            courseDao = fakeDao,
            imagesBaseDir = tempDir
        )
        mockApi = MockCourseApiService()
        syncManager = CourseSyncManager(apiService = mockApi, localStorage = localStorage)
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun syncCourse_downloadsNewCourseFirstTime() = runTest {
        val courseId = "course-android-101"
        assertFalse(localStorage.isCourseDownloaded(courseId))

        val result = syncManager.syncCourse(courseId)

        assertTrue(result is CourseSyncResult.Success)
        val success = result as CourseSyncResult.Success
        assertTrue(success.isUpdated)
        assertTrue(localStorage.isCourseDownloaded(courseId))

        val stored = localStorage.getLocalCourse(courseId)
        assertNotNull(stored)
        assertEquals("Nowoczesny Android z Jetpack Compose", stored?.title)
    }

    @Test
    fun syncCourse_upToDateCourse_skipsReDownloading() = runTest {
        val courseId = "course-android-101"
        // First sync
        syncManager.syncCourse(courseId)

        // Second sync without server changes
        val result2 = syncManager.syncCourse(courseId)

        assertTrue(result2 is CourseSyncResult.Success)
        val success2 = result2 as CourseSyncResult.Success
        assertFalse(success2.isUpdated)
        assertEquals("Treść kursu jest aktualna (wersja v1).", success2.message)
    }

    @Test
    fun syncCourse_remoteUpdated_updatesLocalVersionAndContent() = runTest {
        val courseId = "course-android-101"
        // Initial download (v1)
        syncManager.syncCourse(courseId)
        assertEquals(1L, localStorage.getLocalCourseVersion(courseId))

        // Simulate server update (v2)
        mockApi.updateCourseContentOnServer(
            courseId = courseId,
            newTitle = "Nowoczesny Android (Edycja 2026)",
            addedSections = listOf(
                CourseSection(
                    id = "s-new",
                    title = "Nowy rozdział w v2",
                    order = 4,
                    textContent = "Treść rozdziału v2"
                )
            )
        )

        assertTrue(syncManager.isUpdateAvailable(courseId))

        // Perform sync
        val syncResult = syncManager.syncCourse(courseId)
        assertTrue(syncResult is CourseSyncResult.Success)
        val success = syncResult as CourseSyncResult.Success
        assertTrue(success.isUpdated)

        // Verify updated version and sections in local storage
        val updatedLocal = localStorage.getLocalCourse(courseId)
        assertEquals(2L, updatedLocal?.version)
        assertEquals("Nowoczesny Android (Edycja 2026)", updatedLocal?.title)
        assertEquals(4, updatedLocal?.sections?.size)
    }

    @Test
    fun syncCourse_offlineNetworkError_preservesLocalCopy() = runTest {
        val courseId = "course-android-101"
        // Initial sync online
        syncManager.syncCourse(courseId)

        // Turn network offline
        mockApi.setSimulatedOffline(true)

        val syncResult = syncManager.syncCourse(courseId)
        assertTrue(syncResult is CourseSyncResult.Success)
        val success = syncResult as CourseSyncResult.Success
        assertFalse(success.isUpdated)
        assertTrue(success.message.contains("Załadowano zachowaną kopię lokalną"))

        // Local copy is still accessible!
        val localCourse = localStorage.getLocalCourse(courseId)
        assertNotNull(localCourse)
    }
}
