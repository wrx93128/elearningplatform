package com.example.e_learning_platform.course.sync

import com.example.e_learning_platform.course.api.CourseApiService
import com.example.e_learning_platform.course.data.LocalCourseStorage
import com.example.e_learning_platform.course.model.CourseSyncResult

class CourseSyncManager(
    private val apiService: CourseApiService = CourseApiService.default,
    private val localStorage: LocalCourseStorage
) {

    suspend fun syncCourse(courseId: String): CourseSyncResult {
        val isDownloadedLocally = localStorage.isCourseDownloaded(courseId)
        val localCourse = if (isDownloadedLocally) localStorage.getLocalCourse(courseId) else null
        val localVersion = localCourse?.version ?: 0L

        // Fetch remote version info
        val remoteVersionResult = apiService.getCourseVersion(courseId)
        if (remoteVersionResult.isFailure) {
            val error = remoteVersionResult.exceptionOrNull()
            return if (localCourse != null) {
                CourseSyncResult.Success(
                    courseId = courseId,
                    isUpdated = false,
                    message = "Brak połączenia z serwerem. Załadowano zachowaną kopię lokalną (v$localVersion)."
                )
            } else {
                CourseSyncResult.Error(
                    courseId = courseId,
                    errorMessage = error?.localizedMessage ?: "Nie udało się połączyć z API kursów",
                    cause = error
                )
            }
        }

        val remoteVersionInfo = remoteVersionResult.getOrThrow()

        // If local copy exists and remote version is not newer -> update lastSyncedAt and return UP_TO_DATE
        if (localCourse != null && remoteVersionInfo.version <= localVersion) {
            val refreshedCourse = localCourse.copy(lastSyncedAt = System.currentTimeMillis())
            localStorage.saveCourseLocally(refreshedCourse) { url ->
                apiService.downloadImageBytes(url)
            }
            return CourseSyncResult.Success(
                courseId = courseId,
                isUpdated = false,
                message = "Treść kursu jest aktualna (wersja v$localVersion)."
            )
        }

        // Otherwise (new download or remote update available), fetch full remote course details
        val remoteCourseResult = apiService.getCourseDetails(courseId)
        if (remoteCourseResult.isFailure) {
            val error = remoteCourseResult.exceptionOrNull()
            return if (localCourse != null) {
                CourseSyncResult.Error(
                    courseId = courseId,
                    errorMessage = "Nie udało się pobrać aktualizacji (v${remoteVersionInfo.version}). Zachowano poprzednią kopię lokalną (v$localVersion).",
                    cause = error
                )
            } else {
                CourseSyncResult.Error(
                    courseId = courseId,
                    errorMessage = "Nie udało się pobrać treści kursu z API.",
                    cause = error
                )
            }
        }

        val remoteCourse = remoteCourseResult.getOrThrow()

        // Download resources (text + images) and save to local storage
        return try {
            val savedLocalCourse = localStorage.saveCourseLocally(remoteCourse) { imageUrl ->
                apiService.downloadImageBytes(imageUrl)
            }

            val msg = if (localCourse == null) {
                "Pomyślnie zapisano kurs '${savedLocalCourse.title}' (v${savedLocalCourse.version}) do pracy offline."
            } else {
                "Zaktualizowano treść kursu '${savedLocalCourse.title}' z v$localVersion do v${savedLocalCourse.version}."
            }

            CourseSyncResult.Success(
                courseId = courseId,
                isUpdated = true,
                message = msg
            )
        } catch (e: Exception) {
            CourseSyncResult.Error(
                courseId = courseId,
                errorMessage = "Błąd podczas zapisu lokalnego kursu: ${e.localizedMessage}",
                cause = e
            )
        }
    }

    suspend fun syncAllDownloadedCourses(): List<CourseSyncResult> {
        val downloadedSummaries = localStorage.getAllLocalSummaries()
        if (downloadedSummaries.isEmpty()) return emptyList()

        return downloadedSummaries.map { summary ->
            syncCourse(summary.id)
        }
    }

    suspend fun isUpdateAvailable(courseId: String): Boolean {
        val localVersion = localStorage.getLocalCourseVersion(courseId) ?: return false
        val remoteVersionResult = apiService.getCourseVersion(courseId)
        if (remoteVersionResult.isFailure) return false
        val remoteVersion = remoteVersionResult.getOrThrow().version
        return remoteVersion > localVersion
    }
}
