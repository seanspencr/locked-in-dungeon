package com.example.lockedindungeon.data.remote

import android.util.Log
import com.example.lockedindungeon.api.AuthControllerApi
import com.example.lockedindungeon.api.UserControllerApi
import com.example.lockedindungeon.data.local.repositories.AppDatastoreRepository
import com.example.lockedindungeon.data.model.ApiResult
import com.example.lockedindungeon.dto.FirebaseEntity
import com.example.lockedindungeon.dto.LoginRequest
import com.example.lockedindungeon.dto.LoginResponse
import com.example.lockedindungeon.dto.MeResponse
import com.example.lockedindungeon.dto.RegisterFirebaseRequest
import com.example.lockedindungeon.dto.SignupRequest
import com.example.lockedindungeon.dto.SignupResponse
import com.example.lockedindungeon.utils.auth.IdentityManager
import com.example.lockedindungeon.utils.notification.registerFirebaseMessaging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.openapitools.client.infrastructure.ApiClient
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class AuthRepository @Inject constructor(
    val datastore: AppDatastoreRepository,
    val apiClient: ApiClient,
    private val applicationScope : CoroutineScope,
    private val ioDispatcher : CoroutineDispatcher = Dispatchers.IO
) {

    companion object {
        private const val TAG = "AuthRepository"
    }



    private val authApi : AuthControllerApi = apiClient.createService(AuthControllerApi::class.java)
    private val userApi : UserControllerApi = apiClient.createService(UserControllerApi::class.java)



    suspend fun registerFirebaseToServer(fid : String, deviceName : String) : ApiResult<FirebaseEntity> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(userApi.registerFirebaseEntity(RegisterFirebaseRequest(fid, deviceName)))
        }

    suspend fun login(username : String, password : String) : ApiResult<LoginResponse> =
        withContext(ioDispatcher) {
            val response = authApi.login(LoginRequest(username = username, password = password))

            when (val result = ApiResult.mapFromResponse(response)) {
                is ApiResult.Success -> {
                    IdentityManager.accessToken = result.data.accessToken
                    saveRefreshToken(result.data.refreshToken)
                    tryGetUserInfo()

                    registerFirebaseMessaging { fid, deviceName ->
                        applicationScope.launch {
                            when (val registered = registerFirebaseToServer(fid, deviceName)) {
                                is ApiResult.Success -> Log.d(TAG, "firebase registered: ${registered.data}")
                                is ApiResult.Error -> Log.e(TAG, "firebase registration failed: ${registered.message}")
                            }
                        }
                    }

                    result
                }
                is ApiResult.Error -> result
            }
        }


    suspend fun signup(username : String, password : String) : ApiResult<SignupResponse> =
        withContext(ioDispatcher) {
            val response = authApi.createUser(SignupRequest(username = username, password = password))
            return@withContext ApiResult.mapFromResponse(response)
        }



    suspend fun tryGetUserInfo() : ApiResult<MeResponse> =
        withContext(ioDispatcher){
            val response = authApi.me()

            when (val result = ApiResult.mapFromResponse(response)) {
                is ApiResult.Success -> {
                    IdentityManager.username = result.data.username
                    Log.d(TAG, "me: ${result.data}")
                    result
                }
                is ApiResult.Error -> result
            }
        }

    suspend fun saveRefreshToken(refreshToken: String?){
        this.datastore.setRefreshToken(refreshToken)
        // login writes the access token first, so both are present here on a successful login
        syncLoginState(datastore)
    }

    /** Drops both tokens, which is what flips IdentityManager.isLoggedIn back to false. */
    suspend fun signOut(){
        IdentityManager.accessToken = null
        IdentityManager.username = null
        saveRefreshToken(null)
    }

}
