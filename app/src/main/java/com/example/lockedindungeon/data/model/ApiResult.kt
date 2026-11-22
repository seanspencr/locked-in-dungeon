package com.example.lockedindungeon.data.model

import retrofit2.Response


sealed interface ApiResult<out T> {
    data class Success<T>(val code : Int, val data: T) : ApiResult<T>
    data class Error(val message: String) : ApiResult<Nothing>

    companion object {
        fun <T> mapFromResponse(response: Response<T>): ApiResult<T> {
            if (!response.isSuccessful) {
                return Error("Error in calling API, code : ${response.code()}")
            }

            if(response.body() == null){
                return Error("API returned null body, code : ${response.code()}")
            }
            return Success(code = response.code(), data = response.body()!!)
        }
    }
}