package com.example.e_learning_platform.course.api

import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseVersionInfo
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Url

interface CourseNetworkApi {

    @GET("api/courses")
    suspend fun getCourses(): List<CourseSummary>

    @GET("api/courses/{id}")
    suspend fun getCourseDetails(@Path("id") id: String): Course

    @GET("api/courses/{id}/version")
    suspend fun getCourseVersion(@Path("id") id: String): CourseVersionInfo

    @GET
    suspend fun downloadImage(@Url url: String): Response<ResponseBody>
}
