package com.example.lockedindungeon.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lockedindungeon.data.local.entities.TargetType
import com.example.lockedindungeon.data.local.repositories.AppBlockingRepository
import com.example.lockedindungeon.data.local.repositories.AppDatastoreRepository
import com.example.lockedindungeon.data.local.repositories.AppUsageRepository
import com.example.lockedindungeon.data.model.ApiResult
import com.example.lockedindungeon.data.model.SearchedUser
import com.example.lockedindungeon.data.remote.FriendRepository
import com.example.lockedindungeon.dto.AppUsageBragRequest
import com.example.lockedindungeon.dto.FollowUserRequest
import com.example.lockedindungeon.dto.FriendListResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FriendScreenTabState {
    FRIEND,
    FOLLOWER,
    FOLLOWING,
}

data class FriendScreenState(
    val tabState : FriendScreenTabState = FriendScreenTabState.FRIEND,
    val querySearch : String = "",
    val isSearchDialogOpen : Boolean = false,
    val searchResultUsers : List<SearchedUser> = listOf(),
    val isSearching : Boolean = false,
    /** True while the pull to refresh gesture is fetching the three lists. */
    val isRefreshing : Boolean = false,

    val followerList : List<SearchedUser> = listOf(),
    /** Users the client currently treats as followed, updated optimistically on follow/unfollow. */
    val followingUserList : List<SearchedUser> = listOf(),
    val friendList : List<SearchedUser> = listOf(),

    /** Last network failure, shown once by the screen and then cleared. */
    val errorMessage : String? = null,
    /** Last success (e.g. brag sent), shown once by the screen and then cleared. */
    val successMessage : String? = null,
    /** Friend the brag dialog is open for, null when the dialog is closed. */
    val bragTarget : SearchedUser? = null
)

@HiltViewModel
class FriendViewModel @Inject constructor(
    private val friendRepository: FriendRepository,
    private val blockingRepository: AppBlockingRepository,
    private val usageRepository: AppUsageRepository,
    private val datastoreRepository: AppDatastoreRepository
): ViewModel() {

    companion object {
        private const val TAG = "FriendViewModel"

        /** The endpoints are paginated, one page is enough for the list screens. */
        private const val PAGE_SIZE = 100

        /** Pre-filled text of the brag dialog. */
        const val DEFAULT_BRAG_MESSAGE = "Look at my stats!"
    }

    private val _state : MutableStateFlow<FriendScreenState> = MutableStateFlow(FriendScreenState())
    val state : StateFlow<FriendScreenState> = _state

    private var searchJob: Job? = null
    private var refreshJob: Job? = null

    /**
     * Bumped on every optimistic follow/unfollow, rollbacks included. A refresh that started before
     * a mutation carries the older version, so it may not write its stale snapshot back over it.
     */
    private var mutationVersion : Int = 0

    fun changeTab(tabState: FriendScreenTabState) {
        _state.value = _state.value.copy(tabState = tabState)
    }

    /**
     * Fetches friends, followers and following in parallel. Called from the screen's LaunchedEffect
     * on first composition and from the pull to refresh gesture.
     */
    fun refresh() {
        refreshJob?.cancel()
        _state.value = _state.value.copy(isRefreshing = true)
        val version = mutationVersion

        refreshJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val followingDeferred = async { friendRepository.getFollowing(page = 0, size = PAGE_SIZE) }
                val followerDeferred = async { friendRepository.getFollowers(page = 0, size = PAGE_SIZE) }
                val friendDeferred = async { friendRepository.getFriends(page = 0, size = PAGE_SIZE) }

                val following = followingDeferred.await().usersOf(isFollowed = true)
                val followedIds = following.mapNotNull { it.id }.toSet()
                val followers = followerDeferred.await().usersOf().withFollowState(followedIds)
                val friends = friendDeferred.await().usersOf().withFollowState(followedIds)

                if (version == mutationVersion) {
                    _state.value = _state.value.copy(
                        followingUserList = following,
                        followerList = followers,
                        friendList = friends,
                        searchResultUsers = _state.value.searchResultUsers.withFollowState(followedIds)
                    )
                } else {
                    Log.d(TAG, "refresh result dropped, a follow/unfollow happened while it was running")
                }
            }.onFailure { error ->
                Log.d(TAG, "refresh failed: ${error.message}")
            }
            _state.value = _state.value.copy(isRefreshing = false)
        }
    }

    fun openSearchDialog() {
        _state.value = _state.value.copy(
            isSearchDialogOpen = true,
            querySearch = "",
            searchResultUsers = emptyList(),
            isSearching = false
        )
        // refreshes the follow state, so rows already followed show Unfollow right away
        refresh()
    }

    fun dismissSearchDialog() {
        searchJob?.cancel()
        _state.value = _state.value.copy(
            isSearchDialogOpen = false,
            querySearch = "",
            searchResultUsers = emptyList(),
            isSearching = false
        )
    }

    fun onQuerySearchChange(query: String) {
        _state.value = _state.value.copy(querySearch = query)
        searchJob?.cancel()

        if (query.isBlank()) {
            _state.value = _state.value.copy(searchResultUsers = emptyList(), isSearching = false)
            return
        }

        _state.value = _state.value.copy(isSearching = true)
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(500)
            runCatching {
                val result : ApiResult<FriendListResponse?> = friendRepository.getFriendSuggestions(query)
                when(result) {
                    is ApiResult.Error -> {
                        Log.d(TAG, "getFriendSuggestions error: ${result.message}")
                        _state.value = _state.value.copy(
                            searchResultUsers = emptyList(),
                            isSearching = false,
                            errorMessage = result.message
                        )
                    }
                    is ApiResult.Success<FriendListResponse?> -> {
                        val followedIds = _state.value.followingUserList.mapNotNull { it.id }.toSet()
                        val users = result.data?.paginatedUser.orEmpty().map { user ->
                            SearchedUser(
                                id = user.id,
                                username = user.username.orEmpty(),
                                isFollowed = user.id != null && user.id in followedIds
                            )
                        }
                        _state.value = _state.value.copy(searchResultUsers = users, isSearching = false)
                    }
                }
            }.onFailure { err ->
                Log.d(TAG, "getFriendSuggestions failed: ${err.message}")
                _state.value = _state.value.copy(searchResultUsers = emptyList(), isSearching = false)
            }
        }
    }

    /** Opens the brag dialog for [target], the send only happens from the dialog. */
    fun openBragDialog(target : SearchedUser) {
        _state.value = _state.value.copy(bragTarget = target)
    }

    fun dismissBragDialog() {
        _state.value = _state.value.copy(bragTarget = null)
    }

    fun clearSuccess() {
        _state.value = _state.value.copy(successMessage = null)
    }

    /**
     * Sends this device's blocked usage summary to the target picked in [openBragDialog], with the
     * message the user typed. Failures keep the dialog open, successes close it and toast.
     */
    fun sendBrag(message : String) {
        val target = _state.value.bragTarget ?: return
        val targetId = target.id ?: return

        viewModelScope.launch(Dispatchers.IO) {
            val result = friendRepository.bragToFriend(buildBragRequest(targetId, message))

            (result as? ApiResult.Error)?.let { error ->
                Log.d(TAG, "brag to $targetId failed: ${error.message}")
                _state.value = _state.value.copy(errorMessage = error.message)
                return@launch
            }

            Log.d(TAG, "brag to $targetId sent")
            _state.value = _state.value.copy(
                bragTarget = null,
                successMessage = "Brag sent to ${target.username}"
            )
        }
    }

    /**
     * Mirrors the backend AppUsageBragContent: {"app": {pkg: millis}, "url": {host: millis}} for the
     * blocked targets only, plus the totals the brag screen shows.
     */
    private suspend fun buildBragRequest(targetUserId : Long, message : String) : AppUsageBragRequest {
        val usage = usageRepository.getUsageStats().orEmpty()
        val blocked = blockingRepository.blockingDetails.value

        val appDurations = mutableMapOf<String, Long>()
        val urlDurations = mutableMapOf<String, Long>()

        blocked.forEach { detail ->
            val minutes = usage.firstOrNull { it.packageInfo.packageName == detail.packageNameOrUrl }?.usageMinute ?: 0
            when (detail.targetType) {
                TargetType.APP -> appDurations[detail.packageNameOrUrl] = minutes.toLong() * 60_000
                TargetType.URL -> urlDurations[detail.packageNameOrUrl] = minutes.toLong() * 60_000
            }
        }

        return AppUsageBragRequest(
            targetUserid = targetUserId,
            blockedAppsDurationMillis = mapOf("app" to appDurations, "url" to urlDurations),
            dailyUsageDurationMinutes = usage.sumOf { it.usageMinute },
            currentStreak = datastoreRepository.currentDayStreak.value,
            message = message.ifBlank { null }
        )
    }

    fun follow(user : SearchedUser) {
        applyFollow(user, isFollowed = true)
        sendFollowChange(user, isFollowed = true)
    }

    fun unfollow(user : SearchedUser) {
        applyFollow(user, isFollowed = false)
        sendFollowChange(user, isFollowed = false)
    }

    /** Optimistic: the lists change before the request even leaves the device. */
    private fun applyFollow(user : SearchedUser, isFollowed : Boolean) {
        val userId = user.id ?: return

        // any refresh that is already in flight would restore the state from before this change
        mutationVersion++

        _state.value = _state.value.copy(
            followingUserList = if (isFollowed) {
                _state.value.followingUserList.filterNot { it.id == userId } + user.copy(isFollowed = true)
            } else {
                _state.value.followingUserList.filterNot { it.id == userId }
            },
            followerList = _state.value.followerList.map {
                if (it.id == userId) it.copy(isFollowed = isFollowed) else it
            },
            friendList = _state.value.friendList.map {
                if (it.id == userId) it.copy(isFollowed = isFollowed) else it
            },
            searchResultUsers = _state.value.searchResultUsers.map {
                if (it.id == userId) it.copy(isFollowed = isFollowed) else it
            }
        )
    }

    private fun sendFollowChange(user : SearchedUser, isFollowed : Boolean) {
        val userId = user.id ?: return

        viewModelScope.launch(Dispatchers.IO) {
            val request = FollowUserRequest(userId = userId)
            val result : ApiResult<*> = if (isFollowed) {
                friendRepository.followUser(request)
            } else {
                friendRepository.unfollowUser(request)
            }

            (result as? ApiResult.Error)?.let { error ->
                Log.d(TAG, "follow=$isFollowed for $userId failed, reverting: ${error.message}")
                applyFollow(user, isFollowed = !isFollowed)
                _state.value = _state.value.copy(errorMessage = error.message)
            }
        }
    }

    /** Maps a paginated user response to UI rows, logging instead of crashing on errors. */
    private fun ApiResult<FriendListResponse>.usersOf(isFollowed : Boolean = false) : List<SearchedUser> =
        when (this) {
            is ApiResult.Success<FriendListResponse> -> data.paginatedUser.orEmpty().map { user ->
                SearchedUser(
                    id = user.id,
                    username = user.username.orEmpty(),
                    isFollowed = isFollowed
                )
            }
            is ApiResult.Error -> {
                Log.d(TAG, "fetching users failed: $message")
                _state.value = _state.value.copy(errorMessage = message)
                emptyList()
            }
        }


    public fun clearError(){
        _state.value = _state.value.copy(
            errorMessage = null
        )
    }

    private fun List<SearchedUser>.withFollowState(followedIds : Set<Long>) : List<SearchedUser> =
        map { user -> user.copy(isFollowed = user.id != null && user.id in followedIds) }
}
