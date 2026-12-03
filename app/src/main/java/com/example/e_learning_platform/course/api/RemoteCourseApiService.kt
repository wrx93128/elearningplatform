package com.example.e_learning_platform.course.api

import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseUpsertRequest
import com.example.e_learning_platform.network.ApiErrors
import com.example.e_learning_platform.course.model.CourseVersionInfo
import com.example.e_learning_platform.network.NetworkClient

class RemoteCourseApiService : CourseApiService {

    private val api: CourseNetworkApi by lazy {
        NetworkClient.createService()
    }

    override suspend fun getCourses(): Result<List<CourseSummary>> {
        return runCatching {
            api.getCourses()
        }
    }

    override suspend fun getCourseDetails(id: String): Result<Course> {
        return runCatching {
            api.getCourseDetails(id)
        }
    }

    override suspend fun getCourseVersion(id: String): Result<CourseVersionInfo> {
        return runCatching {
            api.getCourseVersion(id)
        }
    }

    override suspend fun downloadImageBytes(imageUrl: String): Result<ByteArray> {
        return runCatching {
            val response = api.downloadImage(imageUrl)
            if (response.isSuccessful) {
                response.body()?.bytes() ?: throw IllegalStateException("Empty image body from $imageUrl")
            } else {
                throw IllegalStateException("HTTP ${response.code()} downloading image from $imageUrl")
            }
        }
    }

    override suspend fun createCourse(request: CourseUpsertRequest): Result<Course> = runCatching {
        val response = api.createCourse(request)
        if (!response.isSuccessful) throw ApiErrors.toException(response)
        response.body() ?: throw IllegalStateException("Serwer zwrócił pustą odpowiedź.")
    }

    override suspend fun updateCourse(id: String, request: CourseUpsertRequest): Result<Course> = runCatching {
        val response = api.updateCourse(id, request)
        if (!response.isSuccessful) throw ApiErrors.toException(response)
        response.body() ?: throw IllegalStateException("Serwer zwrócił pustą odpowiedź.")
    }

    override suspend fun deleteCourse(id: String): Result<Unit> = runCatching {
        val response = api.deleteCourse(id)
        if (!response.isSuccessful) throw ApiErrors.toException(response)
    }
}
