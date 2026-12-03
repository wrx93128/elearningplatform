package com.example.e_learning_platform.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Aktualny token JWT zalogowanego użytkownika (w pamięci).
 * Ustawiany przez SessionManager przy logowaniu / odtwarzaniu sesji, czyszczony przy wylogowaniu.
 */
object AuthTokenStore {
    @Volatile
    var token: String? = null
}

/** Dołącza nagłówek `Authorization: Bearer <token>` do każdego zapytania, jeśli użytkownik jest zalogowany. */
class AuthInterceptor(
    private val tokenProvider: () -> String? = { AuthTokenStore.token }
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenProvider()
        if (token.isNullOrBlank() || request.header(HEADER) != null) {
            return chain.proceed(request)
        }
        return chain.proceed(
            request.newBuilder()
                .header(HEADER, "Bearer $token")
                .build()
        )
    }

    private companion object {
        const val HEADER = "Authorization"
    }
}
