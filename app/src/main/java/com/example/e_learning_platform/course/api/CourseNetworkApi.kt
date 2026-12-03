package com.example.e_learning_platform.course.api

import com.example.e_learning_platform.course.model.Course
import com.example.e_learning_platform.course.model.CourseSummary
import com.example.e_learning_platform.course.model.CourseUpsertRequest
import com.example.e_learning_platform.course.model.CourseVersionInfo
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Url

interface CourseNetworkApi {

    @GET("api/courses")
    suspend fun getCourses(): List<CourseSummary>

    @GET("api/courses/{id}")
    suspend fun getCourseDetails(@Path("id") id: String): Course

    @GET("api/courses/{id}/version")
    suspend fun getCourseVersion(@Path("id") id: String): CourseVersionInfo

    @POST("api/courses")
    suspend fun createCourse(@Body request: CourseUpsertRequest): Response<Course>

    @PUT("api/courses/{id}")
    suspend fun updateCourse(@Path("id") id: String, @Body request: CourseUpsertRequest): Response<Course>

    @DELETE("api/courses/{id}")
    suspend fun deleteCourse(@Path("id") id: String): Response<Unit>

    @GET
    suspend fun downloadImage(@Url url: String): Response<ResponseBody>
}
