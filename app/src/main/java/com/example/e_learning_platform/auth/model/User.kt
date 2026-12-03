package com.example.e_learning_platform.auth.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class User(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("email") val email: String,
    @SerialName("role") val role: String = UserRole.STUDENT,
    /** Token JWT z odpowiedzi logowania/rejestracji (nie jest częścią obiektu `user` z API). */
    @SerialName("token") val token: String? = null
) {
    /** Instruktor i administrator mogą tworzyć, edytować i usuwać kursy. */
    val canManageCourses: Boolean
        get() = role == UserRole.INSTRUCTOR || role == UserRole.ADMIN
}

object UserRole {
    const val STUDENT = "STUDENT"
    const val INSTRUCTOR = "INSTRUCTOR"
    const val ADMIN = "ADMIN"
}
