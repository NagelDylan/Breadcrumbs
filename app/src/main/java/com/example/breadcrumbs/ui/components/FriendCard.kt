package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun FriendCard(
    name: String = "",
    stats: String = "",
    hasNewJourney: Boolean = true,
    photos: List<String> = emptyList(),
    onClick: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp, pressedElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                    ) {
                        Text(
                            text = if (name.isNotEmpty()) name.first().toString().uppercase() else "?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stats,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (hasNewJourney) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF4CAF50), CircleShape),
                        )
                        Text(
                            text = "New journey!",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                }
            }

            if (photos.isNotEmpty()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val cardWidth = maxWidth

                    if (photos.size > 0) {
                        PhotoBorder(
                            imageUrl = photos[0],
                            rotation = -4f,
                            offsetX = 0.dp,
                            offsetY = 10.dp,
                        )
                    }

                    if (photos.size > 1) {
                        PhotoBorder(
                            imageUrl = photos[1],
                            rotation = 5f,
                            offsetX = cardWidth * 0.23f,
                            offsetY = 30.dp,
                        )
                    }

                    if (photos.size > 2) {
                        PhotoBorder(
                            imageUrl = photos[2],
                            rotation = -12f,
                            offsetX = cardWidth * 0.46f,
                            offsetY = 0.dp,
                        )
                    }

                    if (photos.size > 3) {
                        PhotoBorder(
                            imageUrl = photos[3],
                            rotation = 8f,
                            offsetX = cardWidth * 0.68f,
                            offsetY = 15.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoBorder(
    imageUrl: String,
    rotation: Float,
    offsetX: Dp,
    offsetY: Dp,
) {
    Surface(
        modifier = Modifier
            .size(80.dp)
            .offset(x = offsetX, y = offsetY)
            .rotate(rotation),
        color = Color.White,
        shadowElevation = 4.dp,
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(
            modifier = Modifier.padding(2.dp),
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Journey Cover Photo",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop,
            )
        }
    }
}