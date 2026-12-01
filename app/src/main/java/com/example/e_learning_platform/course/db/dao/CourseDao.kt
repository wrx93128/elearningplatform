package com.example.e_learning_platform.course.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.e_learning_platform.course.db.entity.CourseEntity
import com.example.e_learning_platform.course.db.entity.CourseSectionEntity
import com.example.e_learning_platform.course.db.relation.CourseWithSections
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCourse(course: CourseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSections(sections: List<CourseSectionEntity>): List<Long>

    @Transaction
    @Query("SELECT * FROM courses WHERE id = :courseId")
    suspend fun getCourseWithSections(courseId: String): CourseWithSections?

    @Transaction
    @Query("SELECT * FROM courses WHERE isDownloadedLocally = 1")
    suspend fun getAllDownloadedCoursesWithSections(): List<CourseWithSections>

    @Query("SELECT * FROM courses WHERE isDownloadedLocally = 1")
    suspend fun getAllDownloadedCourseEntities(): List<CourseEntity>

    @Query("SELECT version FROM courses WHERE id = :courseId")
    suspend fun getCourseVersion(courseId: String): Long?

    @Query("SELECT isDownloadedLocally FROM courses WHERE id = :courseId")
    suspend fun isCourseDownloaded(courseId: String): Boolean?

    @Query("DELETE FROM courses WHERE id = :courseId")
    suspend fun deleteCourse(courseId: String): Int

    @Query("DELETE FROM course_sections WHERE courseId = :courseId")
    suspend fun deleteSectionsForCourse(courseId: String): Int

    @Query("DELETE FROM courses")
    suspend fun clearAll(): Int

    @Query("UPDATE course_sections SET isCompleted = :isCompleted WHERE id = :sectionId")
    suspend fun updateSectionCompletion(sectionId: String, isCompleted: Boolean): Int

    @Transaction
    @Query("SELECT * FROM courses WHERE id = :courseId")
    fun observeCourseWithSections(courseId: String): Flow<CourseWithSections?>
}
