package com.example.e_learning_platform.course.notifications

import com.example.e_learning_platform.course.model.CourseSummary

/** Zmiana w materiałach wykryta po stronie serwera. */
sealed class MaterialChange {
    abstract val courseId: String
    abstract val courseTitle: String

    data class NewCourse(
        override val courseId: String,
        override val courseTitle: String
    ) : MaterialChange()

    data class UpdatedCourse(
        override val courseId: String,
        override val courseTitle: String,
        val previousVersion: Long,
        val newVersion: Long
    ) : MaterialChange()
}

/**
 * Czysta logika (bez zależności od Androida) porównująca poprzedni snapshot
 * wersji kursów (courseId -> version) z aktualną listą kursów z API.
 */
object NewMaterialsDetector {

    /**
     * @param previous poprzedni snapshot; `null` oznacza pierwsze uruchomienie —
     *                 wtedy zapisujemy tylko stan bazowy i nie zgłaszamy zmian,
     *                 żeby użytkownik nie dostał powiadomienia o wszystkich kursach naraz.
     */
    fun detect(previous: Map<String, Long>?, current: List<CourseSummary>): List<MaterialChange> {
        if (previous == null) return emptyList()

        return current.mapNotNull { course ->
            val previousVersion = previous[course.id]
            when {
                previousVersion == null -> MaterialChange.NewCourse(course.id, course.title)
                course.version > previousVersion -> MaterialChange.UpdatedCourse(
                    courseId = course.id,
                    courseTitle = course.title,
                    previousVersion = previousVersion,
                    newVersion = course.version
                )
                else -> null
            }
        }
    }

    fun snapshotOf(current: List<CourseSummary>): Map<String, Long> =
        current.associate { it.id to it.version }
}
