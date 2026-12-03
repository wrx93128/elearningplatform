package com.example.e_learning_platform.network

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response

/** Błąd HTTP z API z czytelnym komunikatem (pole `detail`/`message` z backendu). */
class ApiException(val code: Int, message: String) : Exception(message)

object ApiErrors {

    fun <T> toException(response: Response<T>): ApiException =
        ApiException(response.code(), parseMessage(response))

    fun <T> parseMessage(response: Response<T>): String {
        val code = response.code()
        val rawError = runCatching { response.errorBody()?.string() }.getOrNull()

        if (!rawError.isNullOrBlank()) {
            runCatching {
                val json = NetworkClient.json.parseToJsonElement(rawError).jsonObject
                val detail = json["detail"]?.jsonPrimitive?.content
                if (!detail.isNullOrBlank()) return detail
                val message = json["message"]?.jsonPrimitive?.content
                if (!message.isNullOrBlank()) return message
            }
        }

        return when (code) {
            401 -> "Sesja wygasła lub brak logowania. Zaloguj się ponownie."
            403 -> "Brak uprawnień do wykonania tej operacji."
            404 -> "Nie znaleziono zasobu na serwerze."
            else -> "Błąd serwera ($code)"
        }
    }
}
