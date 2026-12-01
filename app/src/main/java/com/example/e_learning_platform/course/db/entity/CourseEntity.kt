package com.example.e_learning_platform.course.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSection

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String = "",
    val category: String = "Ogólne",
    val coverImageUrl: String? = null,
    val localCoverImagePath: String? = null,
    val version: Long = 1L,
    val updatedAt: String = "",
    val isDownloadedLocally: Boolean = false,
    val lastSyncedAt: Long? = null
) {
    fun toDomainModel(sections: List<CourseSection> = emptyList()): Course {
        return Course(
            id = id,
            title = title,
            description = description,
            category = category,
            coverImageUrl = coverImageUrl,
            localCoverImagePath = localCoverImagePath,
            version = version,
            updatedAt = updatedAt,
            sections = sections,
            isDownloadedLocally = isDownloadedLocally,
            lastSyncedAt = lastSyncedAt
        )
    }

    companion object {
        fun fromDomainModel(course: Course): CourseEntity {
            return CourseEntity(
                id = course.id,
                title = course.title,
                description = course.description,
                category = course.category,
                coverImageUrl = course.coverImageUrl,
                localCoverImagePath = course.localCoverImagePath,
                version = course.version,
                updatedAt = course.updatedAt,
                isDownloadedLocally = course.isDownloadedLocally,
                lastSyncedAt = course.lastSyncedAt
            )
        }
    }
}

@Entity(
    tableName = "course_sections",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["courseId"])]
)
data class CourseSectionEntity(
    @PrimaryKey
    val id: String,
    val courseId: String,
    val title: String,
    val orderIndex: Int,
    val textContent: String,
    val imageUrl: String? = null,
    val localImagePath: String? = null,
    val imageCaption: String? = null,
    val isCompleted: Boolean = false
) {
    fun toDomainModel(): CourseSection {
        return CourseSection(
            id = id,
            title = title,
            order = orderIndex,
            textContent = textContent,
            imageUrl = imageUrl,
            localImagePath = localImagePath,
            imageCaption = imageCaption
        )
    }

    companion object {
        fun fromDomainModel(section: CourseSection, courseId: String, isCompleted: Boolean = false): CourseSectionEntity {
            return CourseSectionEntity(
                id = section.id,
                courseId = courseId,
                title = section.title,
                orderIndex = section.order,
                textContent = section.textContent,
                imageUrl = section.imageUrl,
                localImagePath = section.localImagePath,
                imageCaption = section.imageCaption,
                isCompleted = isCompleted
            )
        }
    }
}
