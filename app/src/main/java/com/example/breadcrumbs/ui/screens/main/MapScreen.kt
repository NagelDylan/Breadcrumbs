package com.example.breadcrumbs.ui.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.breadcrumbs.domain.Journey
import com.example.breadcrumbs.domain.Tab
import com.example.breadcrumbs.ui.components.JourneyButton
import com.example.breadcrumbs.ui.components.JourneyPhotoSheet
import com.example.breadcrumbs.ui.components.PhotoInteractionOverlay
import com.example.breadcrumbs.ui.components.rememberPhotoInteractionState
import com.example.breadcrumbs.ui.model.ViewportBounds
import com.example.breadcrumbs.ui.screens.map.Map
import com.example.breadcrumbs.viewmodels.HomeViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.round

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: HomeViewModel,
    onFullscreenPhotoVisibilityChanged: (Boolean) -> Unit = {},
) {
    val journeys by viewModel.journeys.collectAsState()
    val photosUpdateTrigger by viewModel.photosUpdateTrigger.collectAsState()

    val mapNodes by viewModel.mapNodes.collectAsState()
    val mapEdges by viewModel.mapEdges.collectAsState()
    val mapLoading by viewModel.mapLoading.collectAsState()
    val mapError by viewModel.mapError.collectAsState()
    val visitedCountryCodes by viewModel.visitedCountryCodes.collectAsState()

    var selectedJourney by remember { mutableStateOf<Journey?>(null) }
    var selectedTab by remember { mutableStateOf<Tab?>(null) }

    var pendingViewport by remember { mutableStateOf<ViewportBounds?>(null) }
    var lastRequestedViewport by remember { mutableStateOf<ViewportBounds?>(null) }

    val photoInteractionState = rememberPhotoInteractionState(
        onUpdateMetadata = { updated ->
            val journeyId = selectedJourney?.id ?: return@rememberPhotoInteractionState
            viewModel.updatePhotoMetadata(
                journeyId = journeyId,
                photoId = updated.id,
                takenDate = updated.takenDate,
                latitude = updated.latitude,
                longitude = updated.longitude,
            )
        },
        onDeletePhoto = { photo ->
            val journeyId = selectedJourney?.id ?: return@rememberPhotoInteractionState
            viewModel.removePhotoFromJourney(journeyId = journeyId, photoId = photo.id)
        },
        onToggleFavorite = { photo ->
            val journeyId = selectedJourney?.id ?: return@rememberPhotoInteractionState
            viewModel.togglePhotoFavorite(journeyId = journeyId, photoId = photo.id)
        },
    )

    val detailTabs = remember(selectedJourney) {
        selectedJourney?.let { journey ->
            listOf(
                Tab(id = "all", title = "All", description = journey.description),
                Tab(id = "favourites", title = "Favourites", description = ""),
            )
        } ?: emptyList()
    }

    LaunchedEffect(selectedJourney) {
        selectedTab = if (selectedJourney != null) detailTabs.firstOrNull() else null
        photoInteractionState.dismissFullscreen()
    }

    val photosForSelectedTab = remember(selectedTab, selectedJourney, photosUpdateTrigger) {
        val journey = selectedJourney
        val tabId = selectedTab?.id
        if (journey != null && tabId != null) {
            viewModel.getPhotosForTab(journey.id, tabId)
        } else {
            emptyList()
        }
    }

    LaunchedEffect(pendingViewport) {
        val viewport = pendingViewport ?: return@LaunchedEffect
        if (viewport == lastRequestedViewport) return@LaunchedEffect

        delay(400)

        if (viewport != pendingViewport) return@LaunchedEffect

        viewModel.loadMap(viewport)
        lastRequestedViewport = viewport
    }

    val collapsedFraction = 0.45f
    val expandedFraction = 0.95f
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val dragDamping = 0.40f

    var sheetHeightFraction by remember { mutableFloatStateOf(collapsedFraction) }
    val photoGridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    var settleJob by remember { mutableStateOf<Job?>(null) }

    fun isPhotoGridAtTop(): Boolean =
        photoGridState.firstVisibleItemIndex == 0 && photoGridState.firstVisibleItemScrollOffset == 0

    fun maxSheetFraction(): Float = if (selectedJourney == null) collapsedFraction else expandedFraction

    fun consumeSheetDelta(deltaY: Float): Float {
        val dampedDelta = deltaY * dragDamping
        val previous = sheetHeightFraction
        val next = (previous - (dampedDelta / screenHeightPx)).coerceIn(collapsedFraction, maxSheetFraction())
        sheetHeightFraction = next
        return (previous - next) * screenHeightPx
    }

    fun settleToNearest(velocityY: Float) {
        settleJob?.cancel()
        val midpoint = (collapsedFraction + maxSheetFraction()) / 2f
        val target = when {
            selectedJourney == null -> collapsedFraction
            velocityY < -1200f -> expandedFraction
            velocityY > 1200f -> collapsedFraction
            sheetHeightFraction >= midpoint -> expandedFraction
            else -> collapsedFraction
        }

        settleJob = coroutineScope.launch {
            animate(
                initialValue = sheetHeightFraction,
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) { value, _ ->
                sheetHeightFraction = value
            }
        }
    }

    fun focusJourney(journey: Journey) {
        selectedJourney = journey
        settleToNearest(-2000f)
    }

    fun closeSelectedJourney() {
        selectedJourney?.id?.let(viewModel::flushPendingJourneyChanges)
        selectedJourney = null
        selectedTab = null
        settleToNearest(2000f)
    }

    val sheetNestedScroll = remember(selectedJourney) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (selectedJourney == null) return Offset.Zero

                val deltaY = available.y
                val shouldExpand = deltaY < 0f && sheetHeightFraction < expandedFraction
                val shouldCollapse = deltaY > 0f && sheetHeightFraction > collapsedFraction && isPhotoGridAtTop()

                return if (shouldExpand || shouldCollapse) {
                    val movedPx = consumeSheetDelta(deltaY)
                    if (movedPx != 0f) Offset(0f, deltaY) else Offset.Zero
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (selectedJourney == null) return Velocity.Zero

                val flingY = available.y
                val shouldExpand = flingY < 0f && sheetHeightFraction < expandedFraction
                val shouldCollapse = flingY > 0f && sheetHeightFraction > collapsedFraction && isPhotoGridAtTop()

                if (shouldExpand || shouldCollapse) {
                    settleToNearest(flingY)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    PhotoInteractionOverlay(state = photoInteractionState)

    LaunchedEffect(photoInteractionState.fullscreenPhotoIndex) {
        onFullscreenPhotoVisibilityChanged(photoInteractionState.fullscreenPhotoIndex >= 0)
    }

    BackHandler(enabled = photoInteractionState.fullscreenPhotoIndex >= 0) {
        photoInteractionState.dismissFullscreen()
    }

    DisposableEffect(selectedJourney?.id) {
        val journeyId = selectedJourney?.id
        onDispose {
            if (journeyId != null) {
                viewModel.flushPendingJourneyChanges(journeyId)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Map(
            nodes = mapNodes,
            edges = mapEdges,
            visitedCountryCodes = visitedCountryCodes,
            onViewportChanged = { rawBounds ->
                val normalized = rawBounds.normalizedForMapRequests()
                if (normalized != pendingViewport) {
                    pendingViewport = normalized
                }
            },
            onNodeClick = { node ->
                journeys.firstOrNull { it.id == node.tripId }?.let(::focusJourney)
            },
        )

        if (mapLoading) {
            Text(
                text = "Loading map...",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        mapError?.let { error ->
            Text(
                text = error,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp),
                color = MaterialTheme.colorScheme.error,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxHeight(sheetHeightFraction)
                .nestedScroll(sheetNestedScroll)
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = selectedJourney == null,
                    state = rememberDraggableState { delta ->
                        settleJob?.cancel()
                        consumeSheetDelta(delta)
                    },
                    onDragStopped = { velocity ->
                        settleToNearest(velocity)
                    },
                ),
        ) {
            if (selectedJourney == null) {
                JourneyListSheet(
                    journeys = journeys,
                    visitedCountryCount = visitedCountryCodes.size,
                    onJourneyClick = ::focusJourney,
                )
            } else {
                JourneyPhotoSheet(
                    modifier = Modifier.fillMaxSize(),
                    scrollBehavior = null,
                    tabs = detailTabs,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    photos = photosForSelectedTab,
                    photoGridState = photoGridState,
                    showBackButton = true,
                    onBackClick = ::closeSelectedJourney,
                    onPhotoClick = { index ->
                        photoInteractionState.openFullscreen(photosForSelectedTab, index)
                    },
                    headerTitle = selectedJourney?.title,
                )
            }
        }
    }
}

fun ViewportBounds.normalizedForMapRequests(): ViewportBounds {
    fun Double.roundTo(step: Double): Double = round(this / step) * step

    return ViewportBounds(
        zoom = zoom.roundTo(0.1),
        minLng = minLng.roundTo(0.001),
        minLat = minLat.roundTo(0.001),
        maxLng = maxLng.roundTo(0.001),
        maxLat = maxLat.roundTo(0.001),
    )
}

@Composable
private fun JourneyListSheet(
    journeys: List<Journey>,
    visitedCountryCount: Int,
    onJourneyClick: (Journey) -> Unit,
    modifier: Modifier = Modifier,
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Your journeys",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            item {
                Text(
                    text = "${journeys.size} Journeys & $visitedCountryCount countries",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items(journeys) { journey ->
                JourneyButton(
                    journeyName = journey.title,
                    dateRange = journey.dateRange,
                    onClick = { onJourneyClick(journey) },
                )
            }

            item {
                Box(modifier = Modifier.padding(top = 80.dp))
            }
        }
    }
}
