package com.example.e_learning_platform.course.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CourseSection(
    @SerialName("id")
    val id: String,
    @SerialName("title")
    val title: String,
    @SerialName("order")
    val order: Int,
    @SerialName("textContent")
    val textContent: String,
    @SerialName("imageUrl")
    val imageUrl: String? = null,
    @SerialName("localImagePath")
    val localImagePath: String? = null,
    @SerialName("imageCaption")
    val imageCaption: String? = null
)

@Serializable
data class Course(
    @SerialName("id")
    val id: String,
    @SerialName("title")
    val title: String,
    @SerialName("description")
    val description: String = "",
    @SerialName("category")
    val category: String = "Ogólne",
    @SerialName("coverImageUrl")
    val coverImageUrl: String? = null,
    @SerialName("localCoverImagePath")
    val localCoverImagePath: String? = null,
    @SerialName("version")
    val version: Long = 1L,
    @SerialName("updatedAt")
    val updatedAt: String = "",
    @SerialName("sections")
    val sections: List<CourseSection> = emptyList(),
    @SerialName("isDownloadedLocally")
    val isDownloadedLocally: Boolean = false,
    @SerialName("lastSyncedAt")
    val lastSyncedAt: Long? = null
) {
    val estimatedReadTimeMinutes: Int
        get() {
            val totalWords = sections.sumOf { section ->
                val trimmed = section.textContent.trim()
                if (trimmed.isEmpty()) 0 else trimmed.split("\\s+".toRegex()).size
            }
            return (totalWords / 150).coerceAtLeast(1)
        }
}

@Serializable
data class CourseSummary(
    @SerialName("id")
    val id: String,
    @SerialName("title")
    val title: String,
    @SerialName("description")
    val description: String = "",
    @SerialName("category")
    val category: String = "Ogólne",
    @SerialName("coverImageUrl")
    val coverImageUrl: String? = null,
    @SerialName("localCoverImagePath")
    val localCoverImagePath: String? = null,
    @SerialName("version")
    val version: Long = 1L,
    @SerialName("updatedAt")
    val updatedAt: String = "",
    @SerialName("sectionCount")
    val sectionCount: Int = 0,
    @SerialName("estimatedReadTimeMinutes")
    val estimatedReadTimeMinutes: Int = 1,
    @SerialName("isDownloadedLocally")
    val isDownloadedLocally: Boolean = false,
    @SerialName("hasUpdateAvailable")
    val hasUpdateAvailable: Boolean = false,
    @SerialName("lastSyncedAt")
    val lastSyncedAt: Long? = null
)

@Serializable
data class CourseVersionInfo(
    @SerialName("courseId")
    val courseId: String,
    @SerialName("version")
    val version: Long,
    @SerialName("updatedAt")
    val updatedAt: String,
    @SerialName("contentHash")
    val contentHash: String = ""
)

enum class CourseSyncStatus {
    NOT_DOWNLOADED,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    SYNCING,
    ERROR
}

sealed class CourseSyncResult {
    data class Success(
        val courseId: String,
        val isUpdated: Boolean,
        val message: String
    ) : CourseSyncResult()

    data class Error(
        val courseId: String,
        val errorMessage: String,
        val cause: Throwable? = null
    ) : CourseSyncResult()
}
