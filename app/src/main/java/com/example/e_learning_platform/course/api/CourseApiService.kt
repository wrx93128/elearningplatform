package com.example.e_learning_platform.course.api

import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseVersionInfo
import com.example.e_learning_platform.network.ApiProvider

interface CourseApiService {

    suspend fun getCourses(): Result<List<CourseSummary>>

    suspend fun getCourseDetails(id: String): Result<Course>

    suspend fun getCourseVersion(id: String): Result<CourseVersionInfo>

    suspend fun downloadImageBytes(imageUrl: String): Result<ByteArray>

    companion object {
        val default: CourseApiService get() = ApiProvider.courseApiService
    }
}
