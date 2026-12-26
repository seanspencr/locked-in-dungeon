package com.example.lockedindungeon.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lockedindungeon.components.MessageToast
import com.example.lockedindungeon.components.TitleBar
import com.example.lockedindungeon.data.model.SearchedUser
import com.example.lockedindungeon.viewmodels.FriendScreenTabState
import com.example.lockedindungeon.viewmodels.FriendViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendScreen(
    viewModel: FriendViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    MessageToast(message = state.errorMessage, onShown = viewModel::clearError)
    MessageToast(message = state.successMessage, onShown = viewModel::clearSuccess)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TitleBar(text = "Friends")

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                FriendScreenTabState.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = index == state.tabState.ordinal,
                        onClick = { viewModel.changeTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = FriendScreenTabState.entries.size
                        )
                    ) {
                        Text(
                            text = when (tab) {
                                FriendScreenTabState.ACTIVITIES -> "Activities"
                                FriendScreenTabState.FRIEND -> "Friends"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (state.tabState) {
                    FriendScreenTabState.ACTIVITIES -> {
                        FriendActivitiesTab(modifier = Modifier.fillMaxSize())
                    }
                    FriendScreenTabState.FRIEND -> {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 12.dp,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            friendSection(
                                title = "Pending Requests",
                                icon = Icons.Default.PersonAdd,
                                users = state.followerList,
                                emptyText = "No pending requests",
                                onFollow = viewModel::follow,
                                onUnfollow = viewModel::unfollow
                            )

                            friendSection(
                                title = "Friends",
                                icon = Icons.Default.People,
                                users = state.friendList,
                                emptyText = "No friends yet",
                                topSpacing = 16.dp,
                                onFollow = viewModel::follow,
                                onUnfollow = viewModel::unfollow,
                                onBrag = viewModel::openBragDialog
                            )

                            friendSection(
                                title = "Following",
                                icon = Icons.Default.Person,
                                users = state.followingUserList,
                                emptyText = "Not following anyone",
                                topSpacing = 16.dp,
                                onFollow = viewModel::follow,
                                onUnfollow = viewModel::unfollow
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { viewModel.openSearchDialog() },
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Search & Add Friend"
            )
        }
    }

    state.bragTarget?.let { target ->
        BragDialog(
            targetName = target.username,
            onDismiss = viewModel::dismissBragDialog,
            onSend = viewModel::sendBrag
        )
    }

    if (state.isSearchDialogOpen) {
        SearchUserDialog(
            query = state.querySearch,
            searchResultUsers = state.searchResultUsers,
            isSearching = state.isSearching,
            onQueryChange = { viewModel.onQuerySearchChange(it) },
            onFollow = { viewModel.follow(it) },
            onUnfollow = { viewModel.unfollow(it) },
            onDismissRequest = { viewModel.dismissSearchDialog() }
        )
    }
}

private fun LazyListScope.friendSection(
    title: String,
    icon: ImageVector,
    users: List<SearchedUser>,
    emptyText: String,
    topSpacing: Dp = 0.dp,
    onFollow: (SearchedUser) -> Unit,
    onUnfollow: (SearchedUser) -> Unit,
    onBrag: ((SearchedUser) -> Unit)? = null
) {
    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topSpacing)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (users.isEmpty()) {
        item {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    } else {
        items(users) { user ->
            UserCard(
                user = user,
                onFollow = { onFollow(user) },
                onUnfollow = { onUnfollow(user) },
                onBrag = onBrag?.let { callback -> { callback(user) } }
            )
        }
    }
}

@Composable
private fun FriendActivitiesTab(modifier: Modifier = Modifier) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        // an item instead of a plain Box, so dragging down still works when empty
        item {
            Box(
                modifier = Modifier.fillParentMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No activities yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BragDialog(
    targetName : String,
    onDismiss : () -> Unit,
    onSend : (String) -> Unit
) {
    var message by remember(targetName) { mutableStateOf(FriendViewModel.DEFAULT_BRAG_MESSAGE) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    text = "Brag to $targetName",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonColors(
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                    ) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = { onSend(message) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text("Send")
                    }
                }
            }
        }
    }
}

@Composable
fun SearchUserDialog(
    query: String,
    searchResultUsers: List<SearchedUser>,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onFollow: (SearchedUser) -> Unit,
    onUnfollow: (SearchedUser) -> Unit,
    onDismissRequest: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.7f),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Search User",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Search by username") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSearching) {
                        CircularProgressIndicator()
                    } else if (query.isNotBlank() && searchResultUsers.isEmpty()) {
                        Text(
                            text = "No users found",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(searchResultUsers) { user ->
                                UserCard(
                                    user = user,
                                    onFollow = { onFollow(user) },
                                    onUnfollow = { onUnfollow(user) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun UserCard(
    user: SearchedUser,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onBrag: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "User Icon",
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = user.username,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onBrag != null) {
                IconButton(onClick = onBrag) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Brag usage to ${user.username}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (user.isFollowed) {
                OutlinedButton(onClick = onUnfollow) {
                    Text("Unfollow")
                }
            } else {
                Button(
                    onClick = onFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text("Follow")
                }
            }
        }
    }
}
