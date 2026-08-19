package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val CardBgColor = Color(0xFFF2EFE5)
private val AvatarBgColor = Color(0xFFE8DEEB)
private val ActionColor = Color(0xFF5D7257)
private val DisabledBtnColor = Color(0xFFDEDDDD)
private val DisabledTextColor = Color(0xFF888888)

@Composable
fun AddFriendCard(
    friend: PotentialFriend,
    onAddClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Avatar Placeholder
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AvatarBgColor)
                        .border(1.dp, Color.Black, CircleShape),
            ) {
                Text(
                    text = friend.initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.Black,
                )
            }

            // Friend Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friend.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.Black,
                )
                Text(
                    text = "${friend.mutualFriends} mutual friends",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                )
            }

            // Action Button
            if (friend.status == FriendRequestStatus.NOT_ADDED) {
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(containerColor = ActionColor),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Text(
                        text = "Add",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = {},
                    enabled = false,
                    colors =
                        ButtonDefaults.buttonColors(
                            disabledContainerColor = DisabledBtnColor,
                            disabledContentColor = DisabledTextColor,
                        ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Text(
                        text = "Request sent",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            // Dismiss Action
            IconButton(
                onClick = onRemoveClick,
                modifier = Modifier.size(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove suggestion",
                    tint = Color.Black,
                )
            }
        }
    }
}

enum class FriendRequestStatus {
    NOT_ADDED,
    REQUEST_SENT,
}

data class PotentialFriend(
    val id: Int,
    val name: String,
    val mutualFriends: Int,
    val initial: String,
    var status: FriendRequestStatus = FriendRequestStatus.NOT_ADDED,
)
