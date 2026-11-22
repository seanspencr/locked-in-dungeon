package com.example.lockedindungeon.data.remote

import com.example.lockedindungeon.api.UserControllerApi
import com.example.lockedindungeon.data.model.ApiResult
import com.example.lockedindungeon.dto.ModifySettingsRequest
import com.example.lockedindungeon.dto.UserSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class UserRepository @Inject constructor(
    val apiClientWrapper: SingletonApiClientWrapper,
    private val ioDispatcher : CoroutineDispatcher = Dispatchers.IO
) {

    private val userApi : UserControllerApi = apiClientWrapper.authenticatedApiClient.createService(
        UserControllerApi::class.java)
    public fun searchUserByUsername(username : String){
        TODO("blom ada backend")
    }

    public fun findUserByUsername(username : String){
        searchUserByUsername(username)
    }

    public suspend fun getUserSettings(): ApiResult<UserSettings?> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(userApi.getUserSettings())
        }

    public suspend fun updateSettings(req : ModifySettingsRequest): ApiResult<UserSettings?> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(userApi.modifySettings(req))
        }
}
