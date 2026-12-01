package com.example.e_learning_platform.course

import com.example.e_learning_platform.course.data.LocalCourseStorage
import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSection
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class LocalCourseStorageTest {

    private lateinit var fakeDao: FakeCourseDao
    private lateinit var tempDir: File
    private lateinit var storage: LocalCourseStorage

    @Before
    fun setUp() {
        fakeDao = FakeCourseDao()
        tempDir = File(System.getProperty("java.io.tmpdir"), "course_test_${System.currentTimeMillis()}")
        tempDir.mkdirs()

        storage = LocalCourseStorage(
            courseDao = fakeDao,
            imagesBaseDir = tempDir
        )
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun saveCourseLocally_storesCourseInRoomAndImagesOnDisk() = runTest {
        val course = Course(
            id = "c1",
            title = "Test Course",
            version = 2L,
            coverImageUrl = "https://example.com/cover.jpg",
            sections = listOf(
                CourseSection(
                    id = "s1",
                    title = "Sec 1",
                    order = 1,
                    textContent = "Content 1",
                    imageUrl = "https://example.com/img1.jpg",
                    imageCaption = "Cap 1"
                )
            )
        )

        val saved = storage.saveCourseLocally(course) { url ->
            Result.success("fake_image_bytes_for_$url".toByteArray())
        }

        assertTrue(saved.isDownloadedLocally)
        assertNotNull(saved.localCoverImagePath)
        assertTrue(File(saved.localCoverImagePath!!).exists())

        val sec1 = saved.sections.first()
        assertNotNull(sec1.localImagePath)
        assertTrue(File(sec1.localImagePath!!).exists())

        // Verify retrieval from Room DAO
        val retrieved = storage.getLocalCourse("c1")
        assertNotNull(retrieved)
        assertEquals("Test Course", retrieved?.title)
        assertEquals(2L, retrieved?.version)
        assertTrue(retrieved?.isDownloadedLocally == true)
    }

    @Test
    fun deleteLocalCourse_removesFromRoomAndDisk() = runTest {
        val course = Course(
            id = "c2",
            title = "Delete Test",
            version = 1L
        )

        storage.saveCourseLocally(course) { Result.success(ByteArray(0)) }
        assertTrue(storage.isCourseDownloaded("c2"))

        val deleted = storage.deleteLocalCourse("c2")
        assertTrue(deleted)
        assertFalse(storage.isCourseDownloaded("c2"))
        assertNull(storage.getLocalCourse("c2"))
        assertTrue(storage.getAllLocalSummaries().isEmpty())
    }

    @Test
    fun getLocalCourseVersion_returnsCorrectVersion() = runTest {
        val course = Course(id = "c3", title = "Versioned", version = 5L)
        storage.saveCourseLocally(course) { Result.success(ByteArray(0)) }

        val version = storage.getLocalCourseVersion("c3")
        assertEquals(5L, version)
    }
}
