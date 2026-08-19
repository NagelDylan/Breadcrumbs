package com.example.breadcrumbs.ui.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.breadcrumbs.R
import com.example.breadcrumbs.domain.FriendProfile
import com.example.breadcrumbs.domain.User
import com.example.breadcrumbs.ui.components.FriendCard

@Composable
fun FriendsScreen(
    friendDetails: List<FriendProfile>,
    pendingRequests: List<User>,
    onAddFriendClick: () -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onFriendClick: (String) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(32.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 112.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your Friends",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    IconButton(onClick = onAddFriendClick) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = "Add Friend",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            if (pendingRequests.isNotEmpty()) {
                item {
                    Text(
                        text = "Pending Requests (${pendingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(pendingRequests) { requester ->
                    PendingRequestItem(
                        user = requester,
                        onAccept = { onAcceptRequest(requester.id) },
                        onDecline = { onDeclineRequest(requester.id) }
                    )
                }

                item {
                    Divider(modifier = Modifier.padding(top = 8.dp))
                }
            }

            if (friendDetails.isEmpty()) {
                item {
                    Text(
                        text = "No friends yet! Tap the icon above to find some.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        friendDetails.forEach { profile ->
                            FriendCard(
                                name = profile.user.fullName,
                                stats = "Countries visited: ${profile.countriesVisited}",
                                hasNewJourney = profile.hasNewJourney,
                                photos = profile.recentPhotos,
                                onClick = { onFriendClick(profile.user.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PendingRequestItem(user: User, onAccept: () -> Unit, onDecline: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(url = user.profileImageUrl)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = user.fullName, fontWeight = FontWeight.Bold)
            Text(text = "@${user.email.substringBefore("@")}", style = MaterialTheme.typography.bodySmall) // Fallback for username
        }
        Row {
            TextButton(onClick = onDecline) {
                Text("Decline", color = MaterialTheme.colorScheme.error)
            }
            Button(onClick = onAccept) {
                Text("Accept")
            }
        }
    }
}
@Composable
fun FriendItem(user: User, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(url = user.profileImageUrl)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = user.fullName, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun UserAvatar(url: String?) {
    AsyncImage(
        model = url ?: "https://www.gravatar.com/avatar/00000000000000000000000000000000?d=mp&f=y",
        contentDescription = "Profile Picture",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}