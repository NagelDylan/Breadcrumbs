package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.breadcrumbs.domain.JourneyMember
import com.example.breadcrumbs.domain.User

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(
    members: List<JourneyMember>,
    addableFriends: List<User>,
    isOwner: Boolean,
    membersLoading: Boolean = false,
    actionInFlight: Boolean = false,
    membersError: String? = null,
    onAddMember: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveJourney: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val addPeopleSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddPeopleSheet by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .padding(start = 20.dp, top = 6.dp, end = 20.dp, bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Members",
                style = MaterialTheme.typography.titleLarge,
            )

            OutlinedButton(
                onClick = { showAddPeopleSheet = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !membersLoading && !actionInFlight,
            ) {
                Text("Add people")
            }

            membersError?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            HorizontalDivider()

            members.forEach { member ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(0.72f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MemberAvatar(
                            imageUrl = member.profileImageUrl,
                            label = member.fullName,
                        )
                        Column {
                            Text(
                                text = member.fullName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val subtitle = when {
                                member.role.equals("owner", ignoreCase = true) -> "Owner"
                                member.username.isNullOrBlank() -> "Member"
                                else -> "@${member.username}"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    when {
                        isOwner && !member.isCurrentUser -> {
                            TextButton(
                                onClick = { onRemoveMember(member.userId) },
                                enabled = !actionInFlight,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                modifier = Modifier.height(32.dp),
                            ) {
                                Text("Remove", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        !isOwner && member.isCurrentUser -> {
                            TextButton(
                                onClick = onLeaveJourney,
                                enabled = !actionInFlight,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                modifier = Modifier.height(32.dp),
                            ) {
                                Text("Leave", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                HorizontalDivider()
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showAddPeopleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddPeopleSheet = false },
            sheetState = addPeopleSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.4f)
                    .padding(start = 20.dp, top = 6.dp, end = 20.dp, bottom = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Add people",
                    style = MaterialTheme.typography.titleMedium,
                )

                if (addableFriends.isEmpty()) {
                    Text(
                        text = "No eligible friends to add.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    addableFriends.forEach { friend ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(0.72f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MemberAvatar(
                                    imageUrl = friend.profileImageUrl,
                                    label = friend.fullName,
                                )
                                Column {
                                    Text(friend.fullName, style = MaterialTheme.typography.bodyLarge)
                                    friend.username?.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            text = "@$it",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    onAddMember(friend.id)
                                    showAddPeopleSheet = false
                                },
                                enabled = !membersLoading && !actionInFlight,
                            ) {
                                Text("Add")
                            }
                        }
                        HorizontalDivider()
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MemberAvatar(imageUrl: String?, label: String) {
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    if (imageUrl.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        AsyncImage(
            model = imageUrl,
            contentDescription = "$label profile picture",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape),
        )
    }
}
