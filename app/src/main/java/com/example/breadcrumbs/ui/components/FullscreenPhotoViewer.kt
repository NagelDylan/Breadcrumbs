package com.example.breadcrumbs.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.breadcrumbs.R
import com.example.breadcrumbs.domain.Photo
import kotlinx.coroutines.launch

@Composable
fun FullscreenPhotoViewer(
    photos: List<Photo>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onSharePhoto: (Photo) -> Unit,
    onEditPhoto: (Photo) -> Unit,
    onToggleFavorite: (Photo) -> Unit,
    onDeletePhoto: (Photo) -> Unit,
) {
    var currentIndex by remember { mutableIntStateOf(initialIndex) }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var swipeDirection by remember { mutableIntStateOf(SWIPE_NONE) }
    var showControls by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    if (photos.isEmpty()) {
        onDismiss()
        return
    }

    if (currentIndex > photos.lastIndex) {
        currentIndex = photos.lastIndex
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .zIndex(1000f)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { showControls = !showControls },
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        swipeDirection = SWIPE_NONE
                    },
                    onDragEnd = {
                        coroutineScope.launch {
                            val screenWidth = size.width.toFloat()
                            val screenHeight = size.height.toFloat()
                            val offsetThreshold = screenWidth * 0.10f
                            val verticalThreshold = screenHeight * 0.2f

                            // Check vertical swipe (down) to close
                            if (swipeDirection == SWIPE_VERTICAL && offsetY.value > verticalThreshold) {
                                onDismiss()
                                return@launch
                            }

                            // Handle horizontal swiping
                            if (swipeDirection == SWIPE_HORIZONTAL) {
                                when {
                                    // Swiped right and not at first photo
                                    offsetX.value > offsetThreshold && currentIndex > 0 -> {
                                        offsetX.animateTo(screenWidth, animationSpec = tween(durationMillis = 400))
                                        currentIndex--
                                        offsetX.snapTo(0f)
                                    }
                                    // Swiped left and not at last photo
                                    offsetX.value < -offsetThreshold && currentIndex < photos.size - 1 -> {
                                        offsetX.animateTo(-screenWidth, animationSpec = tween(durationMillis = 400))
                                        currentIndex++
                                        offsetX.snapTo(0f)
                                    }
                                    // Snap back to current photo
                                    else -> {
                                        offsetX.animateTo(0f, animationSpec = tween(durationMillis = 300))
                                    }
                                }
                            }

                            // Snap back offsets immediately
                            offsetX.snapTo(0f)
                            offsetY.snapTo(0f)
                            swipeDirection = SWIPE_NONE
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch {
                            if (swipeDirection == SWIPE_NONE) {
                                val absDragX = kotlin.math.abs(dragAmount.x)
                                val absDragY = kotlin.math.abs(dragAmount.y)

                                if (absDragY > absDragX && absDragY > 2f) {
                                    swipeDirection = SWIPE_VERTICAL
                                } else if (absDragX > absDragY && absDragX > 2f) {
                                    swipeDirection = SWIPE_HORIZONTAL
                                }
                                else {
                                    return@launch
                                }
                            }

                            when (swipeDirection) {
                                SWIPE_HORIZONTAL -> {
                                    val newOffsetX = offsetX.value + dragAmount.x
                                    if ((currentIndex == 0 && newOffsetX > 0) ||
                                        (currentIndex == photos.size - 1 && newOffsetX < 0)
                                    ) {
                                        offsetX.snapTo(newOffsetX * 0.3f)
                                    } else {
                                        offsetX.snapTo(newOffsetX)
                                    }
                                }

                                SWIPE_VERTICAL -> {
                                    val newOffsetY = offsetY.value + dragAmount.y
                                    if (newOffsetY > 0) {
                                        offsetY.snapTo(newOffsetY)
                                    }
                                }

                                else -> {}
                            }
                        }
                    },
                )
            },
    ) {
        if (currentIndex > 0) {
            photos.getOrNull(currentIndex - 1)?.let { photo ->
                ProgressiveFullscreenImage(
                    photo = photo,
                    context = context,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = offsetX.value - size.width
                            translationY = offsetY.value
                        },
                )
            }
        }

        val currentPhoto = photos.getOrNull(currentIndex)
        currentPhoto?.let { photo ->
            ProgressiveFullscreenImage(
                photo = photo,
                context = context,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offsetX.value
                        translationY = offsetY.value
                    },
            )
        }

        if (currentIndex < photos.size - 1) {
            photos.getOrNull(currentIndex + 1)?.let { photo ->
                ProgressiveFullscreenImage(
                    photo = photo,
                    context = context,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = offsetX.value + size.width
                            translationY = offsetY.value
                        },
                )
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(8.dp)
                    .zIndex(1001f),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_left),
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .zIndex(1001f),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { currentPhoto?.let(onToggleFavorite) }) {
                        Icon(
                            imageVector =
                                if (currentPhoto?.isFavorite == true) Icons.Default.Favorite
                                else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (currentPhoto?.isFavorite == true) Color(0xFFFF5A5F) else Color.White,
                        )
                    }
                    IconButton(onClick = { currentPhoto?.let(onSharePhoto) }) {
                        Icon(
                            painter = painterResource(R.drawable.share),
                            contentDescription = "Share photo",
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { currentPhoto?.let(onEditPhoto) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit metadata",
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { currentPhoto?.let(onDeletePhoto) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete photo",
                            tint = Color.White,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
                .zIndex(1001f),
        ) {
            Text(
                text = "${currentIndex + 1} / ${photos.size}",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ProgressiveFullscreenImage(
    photo: Photo,
    context: android.content.Context,
    modifier: Modifier,
) {
    val mediumUri = photo.mediumImageUri
    val fullUri = photo.fullImageUri

    if (mediumUri.isNullOrBlank() || mediumUri == fullUri) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(fullUri)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        return
    }

    Box(modifier = modifier) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(mediumUri)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(fullUri)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private const val SWIPE_NONE = 0
private const val SWIPE_HORIZONTAL = 1
private const val SWIPE_VERTICAL = 2
