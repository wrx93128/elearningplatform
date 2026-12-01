package com.example.e_learning_platform.course

import com.example.e_learning_platform.course.db.dao.CourseDao
import com.example.e_learning_platform.course.db.entity.CourseEntity
import com.example.e_learning_platform.course.db.entity.CourseSectionEntity
import com.example.e_learning_platform.course.db.relation.CourseWithSections
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeCourseDao : CourseDao {

    private val courses = mutableMapOf<String, CourseEntity>()
    private val sections = mutableMapOf<String, MutableList<CourseSectionEntity>>()

    override suspend fun insertOrUpdateCourse(course: CourseEntity): Long {
        courses[course.id] = course
        return 1L
    }

    override suspend fun insertOrUpdateSections(sectionsList: List<CourseSectionEntity>): List<Long> {
        sectionsList.forEach { sec ->
            val list = sections.getOrPut(sec.courseId) { mutableListOf() }
            list.removeAll { it.id == sec.id }
            list.add(sec)
        }
        return sectionsList.map { 1L }
    }

    override suspend fun getCourseWithSections(courseId: String): CourseWithSections? {
        val course = courses[courseId] ?: return null
        val courseSections = sections[courseId] ?: emptyList()
        return CourseWithSections(course, courseSections)
    }

    override suspend fun getAllDownloadedCoursesWithSections(): List<CourseWithSections> {
        return courses.values.filter { it.isDownloadedLocally }.map { course ->
            CourseWithSections(course, sections[course.id] ?: emptyList())
        }
    }

    override suspend fun getAllDownloadedCourseEntities(): List<CourseEntity> {
        return courses.values.filter { it.isDownloadedLocally }
    }

    override suspend fun getCourseVersion(courseId: String): Long? {
        return courses[courseId]?.version
    }

    override suspend fun isCourseDownloaded(courseId: String): Boolean? {
        return courses[courseId]?.isDownloadedLocally
    }

    override suspend fun deleteCourse(courseId: String): Int {
        val removed = courses.remove(courseId) != null
        sections.remove(courseId)
        return if (removed) 1 else 0
    }

    override suspend fun deleteSectionsForCourse(courseId: String): Int {
        val count = sections[courseId]?.size ?: 0
        sections.remove(courseId)
        return count
    }

    override suspend fun clearAll(): Int {
        val count = courses.size
        courses.clear()
        sections.clear()
        return count
    }

    override suspend fun updateSectionCompletion(sectionId: String, isCompleted: Boolean): Int {
        sections.values.forEach { list ->
            val index = list.indexOfFirst { it.id == sectionId }
            if (index != -1) {
                list[index] = list[index].copy(isCompleted = isCompleted)
                return 1
            }
        }
        return 0
    }

    override fun observeCourseWithSections(courseId: String): Flow<CourseWithSections?> {
        return flowOf(getCourseWithSectionsSync(courseId))
    }

    private fun getCourseWithSectionsSync(courseId: String): CourseWithSections? {
        val course = courses[courseId] ?: return null
        val courseSections = sections[courseId] ?: emptyList()
        return CourseWithSections(course, courseSections)
    }
}
