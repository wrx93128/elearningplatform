package com.example.e_learning_platform.course.notifications

import com.example.e_learning_platform.course.api.CourseApiService

/**
 * Pobiera listę kursów z API, porównuje ją z zapisanym snapshotem i zapisuje nowy stan.
 * Przy błędzie sieci snapshot pozostaje nietknięty, więc zmiany zostaną wykryte przy następnej próbie.
 */
class NewMaterialsChecker(
    private val apiService: CourseApiService,
    private val snapshotStore: CourseSnapshotStore
) {

    suspend fun check(): Result<List<MaterialChange>> {
        val remoteResult = apiService.getCourses()
        if (remoteResult.isFailure) {
            return Result.failure(
                remoteResult.exceptionOrNull()
                    ?: IllegalStateException("Nie udało się pobrać listy kursów.")
            )
        }

        val current = remoteResult.getOrThrow()
        val changes = NewMaterialsDetector.detect(snapshotStore.load(), current)
        snapshotStore.save(NewMaterialsDetector.snapshotOf(current))
        return Result.success(changes)
    }
}
