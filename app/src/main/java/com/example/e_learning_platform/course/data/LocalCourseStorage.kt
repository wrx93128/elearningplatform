package com.example.e_learning_platform.course.data

import android.content.Context
import com.example.e_learning_platform.course.db.AppCourseDatabase
import com.example.e_learning_platform.course.db.dao.CourseDao
import com.example.e_learning_platform.course.db.entity.CourseEntity
import com.example.e_learning_platform.course.db.entity.CourseSectionEntity
import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class LocalCourseStorage(
    private val courseDao: CourseDao,
    private val imagesBaseDir: File
) {

    constructor(context: Context) : this(
        courseDao = AppCourseDatabase.getInstance(context).courseDao(),
        imagesBaseDir = context.filesDir
    )

    private val mutex = Mutex()
    private val coursesDir = File(imagesBaseDir, "courses").apply { mkdirs() }

    suspend fun saveCourseLocally(
        course: Course,
        imageDownloader: suspend (String) -> Result<ByteArray>
    ): Course = withContext(Dispatchers.IO) {
        mutex.withLock {
            val courseDir = File(coursesDir, course.id).apply { mkdirs() }
            val imagesDir = File(courseDir, "images").apply { mkdirs() }

            val activeLocalImagePaths = mutableSetOf<String>()

            // Download cover image if present
            var localCoverPath: String? = course.localCoverImagePath
            if (!localCoverPath.isNullOrBlank() && File(localCoverPath).exists()) {
                activeLocalImagePaths.add(File(localCoverPath).absolutePath)
            }
            if (!course.coverImageUrl.isNullOrBlank()) {
                val fileName = "cover_${course.coverImageUrl.hashCode().toUnsignedString()}.jpg"
                val targetFile = File(imagesDir, fileName)
                if (!targetFile.exists() || targetFile.length() == 0L) {
                    val imageResult = imageDownloader(course.coverImageUrl)
                    if (imageResult.isSuccess) {
                        val bytes = imageResult.getOrThrow()
                        targetFile.writeBytes(bytes)
                    }
                }
                if (targetFile.exists()) {
                    localCoverPath = targetFile.absolutePath
                    activeLocalImagePaths.add(targetFile.absolutePath)
                }
            }

            // Download section images
            val updatedSections = course.sections.map { section ->
                var localSectionImagePath = section.localImagePath
                if (!localSectionImagePath.isNullOrBlank() && File(localSectionImagePath).exists()) {
                    activeLocalImagePaths.add(File(localSectionImagePath).absolutePath)
                }
                if (!section.imageUrl.isNullOrBlank()) {
                    val fileName = "section_${section.id}_${section.imageUrl.hashCode().toUnsignedString()}.jpg"
                    val targetFile = File(imagesDir, fileName)
                    if (!targetFile.exists() || targetFile.length() == 0L) {
                        val imageResult = imageDownloader(section.imageUrl)
                        if (imageResult.isSuccess) {
                            val bytes = imageResult.getOrThrow()
                            targetFile.writeBytes(bytes)
                        }
                    }
                    if (targetFile.exists()) {
                        localSectionImagePath = targetFile.absolutePath
                        activeLocalImagePaths.add(targetFile.absolutePath)
                    }
                }
                section.copy(localImagePath = localSectionImagePath)
            }

            // Clean up obsolete image files
            imagesDir.listFiles()?.forEach { file ->
                if (!activeLocalImagePaths.contains(file.absolutePath)) {
                    file.delete()
                }
            }

            val updatedCourse = course.copy(
                sections = updatedSections,
                localCoverImagePath = localCoverPath,
                isDownloadedLocally = true,
                lastSyncedAt = System.currentTimeMillis()
            )

            // Save into Room Database
            val courseEntity = CourseEntity.fromDomainModel(updatedCourse)
            val sectionEntities = updatedSections.map { section ->
                CourseSectionEntity.fromDomainModel(section, course.id)
            }
            courseDao.insertOrUpdateCourse(courseEntity)
            courseDao.deleteSectionsForCourse(course.id)
            courseDao.insertOrUpdateSections(sectionEntities)

            return@withLock updatedCourse
        }
    }

    suspend fun getLocalCourse(courseId: String): Course? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val courseWithSections = courseDao.getCourseWithSections(courseId) ?: return@withLock null
            return@withLock courseWithSections.toDomainModel()
        }
    }

    suspend fun getAllLocalSummaries(): List<CourseSummary> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val coursesWithSections = courseDao.getAllDownloadedCoursesWithSections()
            return@withLock coursesWithSections.map { courseWithSections ->
                val course = courseWithSections.toDomainModel()
                CourseSummary(
                    id = course.id,
                    title = course.title,
                    description = course.description,
                    category = course.category,
                    coverImageUrl = course.coverImageUrl,
                    localCoverImagePath = course.localCoverImagePath,
                    version = course.version,
                    updatedAt = course.updatedAt,
                    sectionCount = course.sections.size,
                    estimatedReadTimeMinutes = course.estimatedReadTimeMinutes,
                    isDownloadedLocally = true,
                    hasUpdateAvailable = false,
                    lastSyncedAt = course.lastSyncedAt
                )
            }
        }
    }

    suspend fun isCourseDownloaded(courseId: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            courseDao.isCourseDownloaded(courseId) == true
        }
    }

    suspend fun getLocalCourseVersion(courseId: String): Long? = withContext(Dispatchers.IO) {
        mutex.withLock {
            courseDao.getCourseVersion(courseId)
        }
    }

    suspend fun deleteLocalCourse(courseId: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            courseDao.deleteCourse(courseId)
            val courseDir = File(coursesDir, courseId)
            if (courseDir.exists()) {
                courseDir.deleteRecursively()
            } else {
                true
            }
        }
    }

    suspend fun clearAll(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            courseDao.clearAll()
            if (coursesDir.exists()) {
                coursesDir.deleteRecursively()
                coursesDir.mkdirs()
            }
            true
        }
    }

    private fun Int.toUnsignedString(): String = (this.toLong() and 0xFFFFFFFFL).toString(16)
}
