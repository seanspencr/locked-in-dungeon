package com.example.lockedindungeon.data.model

import retrofit2.Response

/** Why an [ApiResult.Error] happened, so callers can react instead of parsing a message. */
enum class ApiErrorKind {
    /** Client could not reach the backend at all: no DNS, connection refused, TLS failure. */
    NO_CONNECTION,
    /** The request reached nobody in time: connect / read / call timeout. */
    TIMEOUT,
    /** The server answered, but with a non 2xx status. */
    HTTP,
    /** 2xx without a payload where the endpoint promised one. */
    EMPTY_BODY,
    /** A payload came back but it did not match the generated DTO. */
    BAD_RESPONSE,
    /** Anything else, including bugs on the client side. */
    UNKNOWN
}

sealed interface ApiResult<out T> {
    data class Success<T>(val code : Int, val data: T) : ApiResult<T>
    data class Error(
        val kind : ApiErrorKind,
        val message : String,
        val cause : Throwable? = null
    ) : ApiResult<Nothing>

    companion object {
        fun <T> mapFromResponse(response: Response<T>): ApiResult<T> {
            if (!response.isSuccessful) {
                return Error(
                    kind = ApiErrorKind.HTTP,
                    message = "Error in calling API, code : ${response.code()}"
                )
            }

            val body = response.body()
                ?: return Error(
                    kind = ApiErrorKind.EMPTY_BODY,
                    message = "API returned null body, code : ${response.code()}"
                )

            return Success(code = response.code(), data = body)
        }
    }
}
