package com.example.breadcrumbs.ui.screens.journey

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.breadcrumbs.domain.Tab
import com.example.breadcrumbs.ui.components.DialogPrimaryButton
import com.example.breadcrumbs.ui.components.DialogSecondaryButton
import com.example.breadcrumbs.ui.components.FloatingActionButtons
import com.example.breadcrumbs.ui.components.JourneyExportSheet
import com.example.breadcrumbs.ui.components.JourneyPhotoSheet
import com.example.breadcrumbs.ui.components.PhotoInteractionOverlay
import com.example.breadcrumbs.ui.components.ShareSheet
import com.example.breadcrumbs.ui.components.rememberPhotoInteractionState
import com.example.breadcrumbs.viewmodels.JourneyDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDetailScreen(
    viewModel: JourneyDetailViewModel,
    onBack: () -> Unit,
    onJourneyDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val journey by viewModel.journey.collectAsState()
    val currentJourney = journey
    val photosUpdateTrigger by viewModel.photosUpdateTrigger.collectAsState()
    val savingChanges by viewModel.savingChanges.collectAsState()
    val deletingJourney by viewModel.deletingJourney.collectAsState()
    val deleteJourneyError by viewModel.deleteJourneyError.collectAsState()
    val journeyMembers by viewModel.journeyMembers.collectAsState()
    val addableFriends by viewModel.addableFriends.collectAsState()
    val memberActionInFlight by viewModel.memberActionInFlight.collectAsState()
    val membersError by viewModel.membersError.collectAsState()
    val shareMapNodes by viewModel.shareMapNodes.collectAsState()
    val shareMapEdges by viewModel.shareMapEdges.collectAsState()
    val shareMapLoading by viewModel.shareMapLoading.collectAsState()
    val shareMapError by viewModel.shareMapError.collectAsState()

    val photoInteractionState = rememberPhotoInteractionState(
        onUpdateMetadata = { updated ->
            viewModel.updatePhotoMetadata(
                photoId = updated.id,
                takenDate = updated.takenDate,
                latitude = updated.latitude,
                longitude = updated.longitude,
            )
        },
        onDeletePhoto = { photo ->
            viewModel.removePhotoFromJourney(photo.id)
        },
        onToggleFavorite = { photo ->
            viewModel.togglePhotoFavorite(photo.id)
        },
    )

    BackHandler(enabled = photoInteractionState.fullscreenPhotoIndex >= 0) {
        photoInteractionState.dismissFullscreen()
    }
    BackHandler(enabled = photoInteractionState.fullscreenPhotoIndex < 0 && !savingChanges && !deletingJourney) {
        viewModel.exitJourney(onBack)
    }

    val fixedTabs = remember(currentJourney) {
        listOf(
            Tab(
                id = "all",
                title = "All",
                description = currentJourney?.description.orEmpty(),
            ),
            Tab(id = "favourites", title = "Favourites", description = ""),
        )
    }

    var selectedTab by remember(currentJourney) { mutableStateOf<Tab?>(fixedTabs.first()) }

    // Update selected tab when journey changes
    LaunchedEffect(currentJourney) {
        if (selectedTab == null) {
            selectedTab = fixedTabs.first()
        }
    }

    // Share sheet state
    var showShareSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showDeleteJourneyDialog by remember { mutableStateOf(false) }
    var showEditTitleDialog by remember { mutableStateOf(false) }
    var showEditDescriptionDialog by remember { mutableStateOf(false) }
    var titleDraft by remember { mutableStateOf("") }
    var descriptionDraft by remember { mutableStateOf("") }

    // Photo picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            // Take persistent URI permissions
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Permission already granted or not available
                }
            }
            viewModel.addPhotosToJourney(uris.map { it.toString() })
        }
    }

    val openMembersSheet: () -> Unit = {
        viewModel.loadMembersPanel()
        showShareSheet = true
    }

    val openExportSheet: () -> Unit = {
        viewModel.loadShareMap()
        showExportSheet = true
    }

    val headerPhoto = remember(currentJourney) {
        currentJourney?.let { viewModel.getPhotosForJourney(it.id).firstOrNull() }
    }

    val expandedAppBarHeight = (LocalConfiguration.current.screenHeightDp * 0.36f).dp - 120.dp
    val headerTranslation = (expandedAppBarHeight / 2)

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scrollState = scrollBehavior.state
    val appBarExpanded by remember {
        derivedStateOf { scrollState.collapsedFraction < 0.9f }
    }

    // Show fullscreen viewer if open
    PhotoInteractionOverlay(state = photoInteractionState)

    Box {
        // Image background
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.36f)
                    .background(Color.Blue),
        ) {
            headerPhoto?.let { photo ->
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(photo.mediumImageUri ?: photo.fullImageUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier =
                        Modifier
                            .zIndex(1f)
                            .fillMaxWidth()
                            .background(Color.Transparent),
                ) {
                    CollapsedJourneyBar(
                        visible = !appBarExpanded,
                        journey = currentJourney,
                        onBack = { viewModel.exitJourney(onBack) },
                        actions = {
                            JourneyOverflowMenu(
                                deletingJourney = deletingJourney,
                                onEditTitle = {
                                    titleDraft = currentJourney?.title.orEmpty()
                                    showEditTitleDialog = true
                                },
                                onEditDescription = {
                                    descriptionDraft = currentJourney?.description.orEmpty()
                                    showEditDescriptionDialog = true
                                },
                                onDeleteJourney = { showDeleteJourneyDialog = true },
                            )
                        },
                    )
                    CenterAlignedTopAppBar(
                        title = {
                            JourneyBarHeader(
                                modifier =
                                    Modifier
                                        .height(expandedAppBarHeight)
                                        .graphicsLayer {
                                            translationY =
                                                scrollState.collapsedFraction * headerTranslation.toPx()
                                        },
                                visible = appBarExpanded,
                                journey = currentJourney,
                                isSharedJourney = journeyMembers.size > 1,
                                onShareClick = openMembersSheet,
                            )
                        },
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                scrolledContainerColor = Color.Transparent,
                            ),
                        expandedHeight = expandedAppBarHeight,
                        windowInsets = WindowInsets(0),
                        scrollBehavior = scrollBehavior,
                    )
                }
            },
        ) { innerPadding ->
            val cornerRadius = 16.dp
            Box(
                modifier =
                    Modifier
                        .zIndex(10f)
                        .fillMaxSize()
                        .padding(innerPadding),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .background(Color.Transparent),
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val shadowColor = Color.Black.copy(alpha = 0.25f)
                                val paint =
                                    Paint().asFrameworkPaint().apply {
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
                                shape =
                                    RoundedCornerShape(
                                        topStart = cornerRadius,
                                        topEnd = cornerRadius,
                                    ),
                            ),
                ) {
                    // Get photos for selected tab
                    val photosForTab = remember(selectedTab, photosUpdateTrigger) {
                        selectedTab?.let { viewModel.getPhotosForTab(it.id) } ?: emptyList()
                    }

                    JourneyPhotoSheet(
                        scrollBehavior = scrollBehavior,
                        tabs = fixedTabs,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        photos = photosForTab,
                        onPhotoClick = { index ->
                            photoInteractionState.openFullscreen(photosForTab, index)
                        }
                    )
                }
            }
        }

        // Floating action buttons overlay
        FloatingActionButtons(
            onShareClick = openExportSheet,
            onAddPhotosClick = { photoPickerLauncher.launch("image/*") },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (showExportSheet) {
            val allPhotos = remember(currentJourney) {
                currentJourney?.let { viewModel.getPhotosForJourney(it.id) } ?: emptyList()
            }

            JourneyExportSheet(
                journey = currentJourney,
                photos = allPhotos,
                mapNodes = shareMapNodes,
                mapEdges = shareMapEdges,
                mapLoading = shareMapLoading,
                mapError = shareMapError,
                onDismiss = { showExportSheet = false }
            )
        }

        // Share sheet
        if (showShareSheet) {
            ShareSheet(
                members = journeyMembers,
                addableFriends = addableFriends,
                isOwner = viewModel.isCurrentUserOwner(),
                actionInFlight = memberActionInFlight,
                membersError = membersError,
                onAddMember = { userId -> viewModel.addMember(userId) },
                onRemoveMember = { userId -> viewModel.removeMember(userId) },
                onLeaveJourney = {
                    viewModel.leaveJourney {
                        showShareSheet = false
                        onJourneyDeleted()
                    }
                },
                onDismiss = {
                    viewModel.clearMembersError()
                    showShareSheet = false
                },
            )
        }

        if (showEditTitleDialog) {
            JourneyTextEditDialog(
                title = "Edit Title",
                body = "Choose a new title for this journey.",
                value = titleDraft,
                onValueChange = { titleDraft = it },
                confirmText = "Save",
                onDismiss = { showEditTitleDialog = false },
                onConfirm = {
                    viewModel.updateJourneyTitle(titleDraft)
                    showEditTitleDialog = false
                },
                confirmEnabled = titleDraft.trim().isNotEmpty(),
                singleLine = true,
                minLines = 1,
                maxLines = 1,
            )
        }

        if (showEditDescriptionDialog) {
            JourneyTextEditDialog(
                title = "Edit Description",
                body = "Update the journey description.",
                value = descriptionDraft,
                onValueChange = { descriptionDraft = it },
                confirmText = "Save",
                onDismiss = { showEditDescriptionDialog = false },
                onConfirm = {
                    viewModel.updateJourneyDescription(descriptionDraft)
                    showEditDescriptionDialog = false
                },
                confirmEnabled = true,
                singleLine = false,
                minLines = 3,
                maxLines = 5,
            )
        }

        if (showDeleteJourneyDialog) {
            Dialog(
                onDismissRequest = {
                    if (!deletingJourney) showDeleteJourneyDialog = false
                },
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = "Delete Journey",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "This will permanently delete the journey, all photos, and all stops.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DialogSecondaryButton(
                                text = "Cancel",
                                onClick = { showDeleteJourneyDialog = false },
                                enabled = !deletingJourney,
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            DialogPrimaryButton(
                                text = if (deletingJourney) "Deleting..." else "Delete",
                                onClick = { viewModel.deleteJourney(onJourneyDeleted) },
                                enabled = !deletingJourney,
                            )
                        }
                    }
                }
            }
        }

        deleteJourneyError?.let { message ->
            AlertDialog(
                onDismissRequest = viewModel::clearDeleteJourneyError,
                title = { Text("Could not delete journey") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = viewModel::clearDeleteJourneyError) {
                        Text("OK")
                    }
                },
            )
        }

        // Overlays are rendered through PhotoInteractionOverlay.
    }
}

@Composable
private fun JourneyTextEditDialog(
    title: String,
    body: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean,
    singleLine: Boolean,
    minLines: Int,
    maxLines: Int,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DialogSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        enabled = true,
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    DialogPrimaryButton(
                        text = confirmText,
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                    )
                }
            }
        }
    }
}
