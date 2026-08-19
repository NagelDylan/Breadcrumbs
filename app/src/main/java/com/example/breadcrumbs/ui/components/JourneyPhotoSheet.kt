package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.breadcrumbs.R
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.domain.Tab
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridItemSpan

/**
 * Reusable component that displays a photo grid with tabs.
 * Sheet drag/expand behavior is controlled by parent screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyPhotoSheet(
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    tabs: List<Tab>,
    selectedTab: Tab?,
    onTabSelected: (Tab) -> Unit,
    photos: List<Photo>,
    photoGridState: LazyGridState = rememberLazyGridState(),
    showBackButton: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    onPhotoClick: (Int) -> Unit = {},
    headerTitle: String? = null,
) {
    val cornerRadius = 16.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val shadowColor = Color.Black.copy(alpha = 0.25f)
                val paint = Paint().asFrameworkPaint().apply {
                    color = android.graphics.Color.TRANSPARENT
                    setShadowLayer(
                        4.dp.toPx(),
                        0f,
                        (-1).dp.toPx(),
                        shadowColor.toArgb(),
                    )
                }

                drawIntoCanvas {
                    it.nativeCanvas.drawRoundRect(
                        0f,
                        0f,
                        size.width,
                        size.height / 2,
                        cornerRadius.toPx(),
                        cornerRadius.toPx(),
                        paint,
                    )
                }
            }
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(
                    topStart = cornerRadius,
                    topEnd = cornerRadius,
                ),
            ),
    ) {
        PhotoGridHeader(
            tabs = tabs,
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            showBackButton = showBackButton,
            onBackClick = onBackClick,
            headerTitle = headerTitle,
        )

        PhotoGrid(
            modifier = if (scrollBehavior != null) {
                Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
            } else {
                Modifier
            },
            selectedTab = selectedTab,
            photos = photos,
            state = photoGridState,
            onPhotoClick = onPhotoClick,
        )
    }
}

@Composable
private fun PhotoGridHeader(
    modifier: Modifier = Modifier,
    tabs: List<Tab>,
    selectedTab: Tab?,
    onTabSelected: (Tab) -> Unit,
    showBackButton: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    headerTitle: String? = null,
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(top = 12.dp),
        ) {
            // Back button (if shown)
            if (showBackButton && onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                        .padding(start = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_left),
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Drag handle indicator
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 36.dp, height = 5.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    ),
            )
        }

        // Header title
        headerTitle?.takeIf { it.isNotBlank() }?.let { title ->
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            tabs.forEach { tab ->
                val isSelected = tab.id == selectedTab?.id
                Text(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        )
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    text = tab.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun PhotoGrid(
    modifier: Modifier = Modifier,
    selectedTab: Tab?,
    photos: List<Photo>,
    state: LazyGridState,
    onPhotoClick: (Int) -> Unit = {},
) {
    Column(modifier = modifier) {
        // Show tab description
        selectedTab?.let { tab ->
            if (tab.description.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = tab.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            state = state,
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(8.dp),
        ) {
            items(items = photos, key = { it.id }) { photo ->
                val photoIndex = photos.indexOf(photo)
                Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.1f)) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(photo.imageUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .aspectRatio(1f)
                            .clickable { onPhotoClick(photoIndex) },
                    )
                }
            }

            // Scrollable trailing space to clear the bottom bar overlap.
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(72.dp),
                )
            }
        }
    }
}
