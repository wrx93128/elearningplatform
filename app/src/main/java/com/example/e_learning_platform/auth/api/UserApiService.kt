package com.example.e_learning_platform.auth.api

import com.example.e_learning_platform.auth.model.User
import com.example.e_learning_platform.network.ApiErrors
import com.example.e_learning_platform.network.ApiException
import com.example.e_learning_platform.network.NetworkClient
import retrofit2.Response
import retrofit2.http.GET

interface UserNetworkApi {
    @GET("api/users/me")
    suspend fun getMe(): Response<User>
}

/** Profil zalogowanego użytkownika (GET /api/users/me, wymaga tokenu JWT). */
class RemoteUserApiService(
    private val api: UserNetworkApi = NetworkClient.createService()
) {
    suspend fun getMe(): Result<User> = runCatching {
        val response = api.getMe()
        if (!response.isSuccessful) throw ApiErrors.toException(response)
        response.body() ?: throw IllegalStateException("Serwer zwrócił pusty profil.")
    }.recoverCatching { error ->
        if (error is ApiException) throw error
        throw java.io.IOException("Brak połączenia z serwerem — wyświetlam zapisane dane profilu.", error)
    }
}
