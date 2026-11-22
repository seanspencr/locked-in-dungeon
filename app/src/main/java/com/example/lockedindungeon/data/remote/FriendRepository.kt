package com.example.lockedindungeon.data.remote

import com.example.lockedindungeon.api.FollowControllerApi
import com.example.lockedindungeon.data.model.ApiResult
import com.example.lockedindungeon.dto.AppUsageBragRequest
import com.example.lockedindungeon.dto.FollowDto
import com.example.lockedindungeon.dto.FollowUserRequest
import com.example.lockedindungeon.dto.FriendListResponse
import com.example.lockedindungeon.dto.MessageResponse
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class FriendRepository @Inject constructor(
    client : SingletonApiClientWrapper,
    private val ioDispatcher : CoroutineDispatcher = Dispatchers.IO
) {
    private  val friendApi : FollowControllerApi = client.authenticatedApiClient.createService(
        FollowControllerApi::class.java)

    public suspend fun getFriends(page : Int?, size : Int?): ApiResult<FriendListResponse> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(friendApi.getFriendList(page, size))
        }


    public suspend fun getFollowers(page : Int?, size : Int?): ApiResult<FriendListResponse> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(friendApi.getFollowersOnly(page, size))
        }


    public suspend fun getFollowing(page : Int?, size : Int?): ApiResult<FriendListResponse> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(friendApi.getFollowingOnly(page, size))
        }



    public suspend fun getFriendSuggestions(query : String): ApiResult<FriendListResponse?> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(friendApi.searchNewFriend(query = query))
        }

    public fun getIncomingFriendRequest(){
        TODO("backend does not exist yet")

    }


    public suspend fun followUser(req : FollowUserRequest): ApiResult<FollowDto> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(friendApi.followUser(req))
        }

    public suspend fun unfollowUser(req  : FollowUserRequest): ApiResult<MessageResponse?> =
        withContext(ioDispatcher) {
            // unfollow may answer with an empty body, that is still a success
            ApiResult.mapFromResponse(friendApi.unfollowUser(req))
        }

    public suspend fun bragStats(req : AppUsageBragRequest): ApiResult<MessageResponse?> =
        withContext(ioDispatcher) {
            ApiResult.mapFromResponse(friendApi.bragToFriend(req))
        }
}
