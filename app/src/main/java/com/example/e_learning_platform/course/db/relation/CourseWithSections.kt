package com.example.e_learning_platform.course.db.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.example.e_learning_platform.course.db.entity.CourseEntity
import com.example.e_learning_platform.course.db.entity.CourseSectionEntity
import com.example.e_learning_platform.course.model.Course

data class CourseWithSections(
    @Embedded
    val course: CourseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "courseId"
    )
    val sections: List<CourseSectionEntity>
) {
    fun toDomainModel(): Course {
        val sortedSections = sections.sortedBy { it.orderIndex }.map { it.toDomainModel() }
        return course.toDomainModel(sortedSections)
    }
}
