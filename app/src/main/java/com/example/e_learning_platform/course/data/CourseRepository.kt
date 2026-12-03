package com.example.e_learning_platform.course.data

import android.content.Context
import com.example.e_learning_platform.course.api.CourseApiService
import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseSyncResult
import com.example.e_learning_platform.course.model.CourseUpsertRequest
import com.example.e_learning_platform.course.sync.CourseSyncManager

class CourseRepository(
    private val apiService: CourseApiService = CourseApiService.default,
    private val localStorage: LocalCourseStorage,
    private val syncManager: CourseSyncManager = CourseSyncManager(apiService, localStorage)
) {

    constructor(context: Context) : this(
        apiService = CourseApiService.default,
        localStorage = LocalCourseStorage(context)
    )

    suspend fun getCourses(forceRefresh: Boolean = false): Result<List<CourseSummary>> {
        val localSummaries = localStorage.getAllLocalSummaries().associateBy { it.id }

        val remoteResult = apiService.getCourses()
        if (remoteResult.isSuccess) {
            val remoteSummaries = remoteResult.getOrThrow()
            val remoteIds = remoteSummaries.map { it.id }.toSet()
            val combinedSummaries = remoteSummaries.map { remote ->
                val localCopy = localSummaries[remote.id]
                val isDownloaded = localCopy != null
                val localVersion = localCopy?.version ?: 0L
                val hasUpdate = isDownloaded && remote.version > localVersion

                remote.copy(
                    isDownloadedLocally = isDownloaded,
                    hasUpdateAvailable = hasUpdate,
                    lastSyncedAt = localCopy?.lastSyncedAt,
                    localCoverImagePath = localCopy?.localCoverImagePath
                )
            }
            val localOnlySummaries = localSummaries.values.filter { it.id !in remoteIds }
            return Result.success(combinedSummaries + localOnlySummaries)
        }

        // Offline fallback: if network request failed, return local summaries
        if (localSummaries.isNotEmpty()) {
            return Result.success(localSummaries.values.toList())
        }

        return Result.failure(
            remoteResult.exceptionOrNull()
                ?: IllegalStateException("Brak połączenia z siecią oraz brak zapisanych kursów lokalnych.")
        )
    }

    suspend fun getCourseDetails(courseId: String, preferOffline: Boolean = false): Result<Course> {
        val isDownloaded = localStorage.isCourseDownloaded(courseId)
        val localCourse = if (isDownloaded) localStorage.getLocalCourse(courseId) else null

        if (preferOffline && localCourse != null) {
            return Result.success(localCourse)
        }

        val remoteResult = apiService.getCourseDetails(courseId)
        if (remoteResult.isSuccess) {
            val remoteCourse = remoteResult.getOrThrow()
            if (localCourse != null) {
                // If remote has newer version, update local copy
                if (remoteCourse.version > localCourse.version) {
                    val updatedLocal = localStorage.saveCourseLocally(remoteCourse) { url ->
                        apiService.downloadImageBytes(url)
                    }
                    return Result.success(updatedLocal)
                }
                val refreshedCourse = localCourse.copy(lastSyncedAt = System.currentTimeMillis())
                localStorage.saveCourseLocally(refreshedCourse) { Result.success(ByteArray(0)) }
                return Result.success(refreshedCourse)
            }
            return Result.success(remoteCourse)
        }

        // Offline fallback when network call fails
        if (localCourse != null) {
            return Result.success(localCourse)
        }

        return Result.failure(
            remoteResult.exceptionOrNull()
                ?: IllegalStateException("Nie znaleziono kursu '$courseId' ani w sieci, ani w pamięci urządzenia.")
        )
    }

    suspend fun downloadCourseForOffline(courseId: String): CourseSyncResult {
        return syncManager.syncCourse(courseId)
    }

    suspend fun syncCourse(courseId: String): CourseSyncResult {
        return syncManager.syncCourse(courseId)
    }

    suspend fun syncAllDownloadedCourses(): List<CourseSyncResult> {
        return syncManager.syncAllDownloadedCourses()
    }

    suspend fun deleteOfflineCourse(courseId: String): Boolean {
        return localStorage.deleteLocalCourse(courseId)
    }

    suspend fun createCourse(request: CourseUpsertRequest): Result<Course> =
        apiService.createCourse(request)

    /** Aktualizuje kurs na serwerze; jeśli kurs był pobrany offline, odświeża też kopię lokalną. */
    suspend fun updateCourse(courseId: String, request: CourseUpsertRequest): Result<Course> {
        val result = apiService.updateCourse(courseId, request)
        val updated = result.getOrNull() ?: return result
        if (localStorage.isCourseDownloaded(courseId)) {
            runCatching {
                localStorage.saveCourseLocally(updated) { url -> apiService.downloadImageBytes(url) }
            }
        }
        return result
    }

    /** Usuwa kurs z serwera oraz jego kopię offline z urządzenia. */
    suspend fun deleteCourse(courseId: String): Result<Unit> {
        val result = apiService.deleteCourse(courseId)
        if (result.isSuccess) {
            localStorage.deleteLocalCourse(courseId)
        }
        return result
    }

    suspend fun isCourseDownloaded(courseId: String): Boolean {
        return localStorage.isCourseDownloaded(courseId)
    }
}
