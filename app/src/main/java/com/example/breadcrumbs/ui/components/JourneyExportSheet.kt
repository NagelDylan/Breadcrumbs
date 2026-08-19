package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.breadcrumbs.R
import com.example.breadcrumbs.domain.Journey
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import com.mapbox.geojson.Point
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.dsl.cameraOptions
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.rememberMapState
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.plugin.gestures.generated.GesturesSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyExportSheet(
    journey: Journey?,
    photos: List<Photo>,
    mapNodes: List<MapNodeUi> = emptyList(),
    mapEdges: List<MapEdgeUi> = emptyList(),
    mapLoading: Boolean = false,
    mapError: String? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Shareable Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 5f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary),
            ) {
                ShareableImage(
                    journey = journey,
                    photos = photos,
                    mapNodes = mapNodes,
                    mapEdges = mapEdges,
                    mapLoading = mapLoading,
                    mapError = mapError,
                )
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShareActionButton(
                    icon = R.drawable.share,
                    label = "Copy Link",
                    onClick = { }
                )
                ShareActionButton(
                    icon = R.drawable.share,
                    label = "Stories",
                    onClick = { }
                )
                ShareActionButton(
                    icon = R.drawable.share,
                    label = "SMS",
                    onClick = { }
                )
                ShareActionButton(
                    icon = R.drawable.share,
                    label = "Snapchat",
                    onClick = { }
                )
                ShareActionButton(
                    icon = R.drawable.share,
                    label = "Post",
                    onClick = {}
                )
            }
        }
    }
}

@Composable
fun ShareableImage(
    journey: Journey?,
    photos: List<Photo>,
    mapNodes: List<MapNodeUi> = emptyList(),
    mapEdges: List<MapEdgeUi> = emptyList(),
    mapLoading: Boolean = false,
    mapError: String? = null,
) {
    val context = LocalContext.current
    val remoteRoutePreview = remember(mapNodes, mapEdges) { buildShareRoutePreview(mapNodes, mapEdges) }
    val fallbackRoutePreview = remember(photos) { buildShareRoutePreviewFromPhotos(photos) }
    val routePreview =
        when {
            remoteRoutePreview.points.isNotEmpty() -> remoteRoutePreview
            else -> fallbackRoutePreview
        }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        ShareRouteMapBackground(
            preview = routePreview,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.88f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.28f),
                        ),
                    ),
                ),
        )

        if (mapLoading && remoteRoutePreview.points.isEmpty()) {
            Text(
                text = "Loading trip map...",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Black.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            )
        } else if (mapError != null && remoteRoutePreview.points.isEmpty() && fallbackRoutePreview.points.isEmpty()) {
            Text(
                text = mapError,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
            )
        }


        // Top section - Title and dates (centered)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = journey?.title ?: "Journey",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center,
            )
            Text(
                text = journey?.dateRange ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Black.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }

        // Scattered photos around the space
        if (photos.size >= 4) {
            // Photo 1 - Top right, slightly rotated
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photos[1].imageUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(100.dp)
                    .offset(x = 10.dp, y = 120.dp)
                    .align(Alignment.TopEnd)
                    .rotate(12f)
                    .clip(RoundedCornerShape(4.dp)),
            )

            // Photo 2 - Middle left, rotated differently
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photos[2].imageUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(100.dp)
                    .offset(x = 10.dp, y = (-40).dp)
                    .align(Alignment.CenterStart)
                    .rotate(8f)
                    .clip(RoundedCornerShape(4.dp)),
            )

            // Photo 3 - Bottom right
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photos[3].imageUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(100.dp)
                    .offset(x = (-10).dp, y = (-40).dp)
                    .align(Alignment.BottomEnd)
                    .rotate(-6f)
                    .clip(RoundedCornerShape(4.dp)),
            )

            // Photo 4 - Bottom left, slight rotation
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photos[0].imageUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(100.dp)
                    .offset(x = (-10).dp, y = (60).dp)
                    .align(Alignment.CenterStart)
                    .rotate(-10f)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }

        // Bottom section - Branding
        Text(
            text = "Created with Breadcrumbs",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }
}

@Composable
private fun ShareRouteMapBackground(
    preview: ShareRoutePreview,
    modifier: Modifier = Modifier,
) {
    if (preview.points.isEmpty()) {
        Box(
            modifier = modifier.background(Color(0xFFDDE5D5)),
        )
        return
    }

    val density = LocalDensity.current
    val viewportState =
        rememberMapViewportState {
            setCameraOptions {
                center(preview.points.first())
                zoom(2.0)
            }
        }
    val mapState =
        rememberMapState {
            gesturesSettings =
                GesturesSettings {
                    scrollEnabled = false
                    pinchToZoomEnabled = false
                    simultaneousRotateAndPinchToZoomEnabled = false
                    rotateEnabled = false
                    pitchEnabled = false
                    doubleTapToZoomInEnabled = false
                    doubleTouchToZoomOutEnabled = false
                    quickZoomEnabled = false
                    pinchScrollEnabled = false
                    scrollDecelerationEnabled = false
                    rotateDecelerationEnabled = false
                    pinchToZoomDecelerationEnabled = false
                }
        }

    LaunchedEffect(preview, density) {
        val topPaddingPx = with(density) { 96.dp.toPx().toDouble() }
        val horizontalPaddingPx = with(density) { 36.dp.toPx().toDouble() }
        val bottomPaddingPx = with(density) { 104.dp.toPx().toDouble() }

        val camera =
            if (preview.points.size == 1) {
                cameraOptions {
                    center(preview.points.first())
                    zoom(8.5)
                }
            } else {
                viewportState.cameraForCoordinates(
                    coordinates = preview.points,
                    coordinatesPadding =
                        EdgeInsets(
                            topPaddingPx,
                            horizontalPaddingPx,
                            bottomPaddingPx,
                            horizontalPaddingPx,
                        ),
                    maxZoom = 11.5,
                )
            }

        viewportState.setCameraOptions(camera)
    }

    MapboxMap(
        modifier = modifier,
        mapViewportState = viewportState,
        mapState = mapState,
        style = {
            MapStyle(style = SHARE_MAP_STYLE)
        },
        logo = { },
        attribution = { },
        compass = { },
        scaleBar = { },
    ) {
        preview.segments.forEach { segment ->
            PolylineAnnotation(points = listOf(segment.from, segment.to)) {
                lineColor = Color(0xFF2F4030)
                lineWidth = 4.5
            }
        }
    }
}

@Composable
fun ShareActionButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
            contentPadding = PaddingValues(0.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private data class ShareRoutePreview(
    val points: List<Point>,
    val segments: List<ShareRouteSegment>,
)

private data class ShareRouteSegment(
    val from: Point,
    val to: Point,
)

private fun buildShareRoutePreview(
    nodes: List<MapNodeUi>,
    edges: List<MapEdgeUi>,
): ShareRoutePreview {
    val orderedEdges = edges.sortedBy { it.segmentOrder }
    val points =
        when {
            orderedEdges.isNotEmpty() -> {
                buildList {
                    add(orderedEdges.first().from)
                    orderedEdges.forEach { edge -> add(edge.to) }
                }
            }
            nodes.isNotEmpty() -> nodes.map { it.point }
            else -> emptyList()
        }.dedupeConsecutivePoints()

    return ShareRoutePreview(
        points = points,
        segments = orderedEdges.map { ShareRouteSegment(from = it.from, to = it.to) },
    )
}

private fun buildShareRoutePreviewFromPhotos(photos: List<Photo>): ShareRoutePreview {
    val orderedPoints =
        photos
            .sortedBy { it.takenDate }
            .mapNotNull { photo ->
                val latitude = photo.latitude ?: return@mapNotNull null
                val longitude = photo.longitude ?: return@mapNotNull null
                Point.fromLngLat(longitude, latitude)
            }.dedupeConsecutivePoints()

    return ShareRoutePreview(
        points = orderedPoints,
        segments =
            orderedPoints.zipWithNext { from, to ->
                ShareRouteSegment(from = from, to = to)
            },
    )
}

private fun Point.hasSameCoordinates(other: Point): Boolean =
    longitude() == other.longitude() && latitude() == other.latitude()

private fun List<Point>.dedupeConsecutivePoints(): List<Point> =
    fold(mutableListOf<Point>()) { points, point ->
        val lastPoint = points.lastOrNull()
        if (lastPoint == null || !lastPoint.hasSameCoordinates(point)) {
            points += point
        }
        points
    }

private const val SHARE_MAP_STYLE = "mapbox://styles/dylan-nagel/cmlhkizgb003401qxfmq21bnd"
