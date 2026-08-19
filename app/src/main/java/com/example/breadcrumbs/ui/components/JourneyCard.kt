package com.example.breadcrumbs.ui.components

import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.breadcrumbs.R
import com.example.breadcrumbs.domain.Photo

@Composable
fun JourneyCard(
    title: String = "France Trip",
    desc: String = "Apr 14 - 28, 2025",
    photos: List<Photo> = listOf(),
    onClick: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp, pressedElevation = 4.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        desc,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (photos.size >= 4) {
                BoxWithConstraints(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(bottom = 20.dp),
                ) {
                    val cardWidth = maxWidth
                    PhotoBorder(
                        photo = photos[0],
                        rotation = -4f,
                        offsetX = 0.dp,
                        offsetY = 20.dp,
                    )

                    PhotoBorder(
                        photo = photos[1],
                        rotation = 5f,
                        offsetX = cardWidth * 0.23f,
                        offsetY = 50.dp,
                    )

                    PhotoBorder(
                        photo = photos[2],
                        rotation = -12f,
                        offsetX = cardWidth * 0.42f,
                        offsetY = 0.dp,
                    )

                    PhotoBorder(
                        photo = photos[3],
                        rotation = 8f,
                        offsetX = cardWidth * 0.68f,
                        offsetY = 25.dp,
                    )
                }
            }
        }
        }
    }


@Composable
private fun PhotoBorder(
    photo: Photo,
    rotation: Float,
    offsetX: Dp,
    offsetY: Dp,
) {
    Surface(
        modifier =
            Modifier
                .size(100.dp)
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
                model = ImageRequest.Builder(LocalContext.current)
                    .data(photo.imageUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
