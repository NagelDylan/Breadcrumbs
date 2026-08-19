package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.breadcrumbs.ui.screens.journey.PhotoMetadataEditorDialog

@Composable
fun PhotoInteractionOverlay(state: PhotoInteractionState) {
    if (state.fullscreenPhotoIndex >= 0 && state.fullscreenPhotos.isNotEmpty()) {
        FullscreenPhotoViewer(
            photos = state.fullscreenPhotos,
            initialIndex = state.fullscreenPhotoIndex,
            onDismiss = { state.dismissFullscreen() },
            onSharePhoto = { photo -> state.sharePhoto(photo) },
            onEditPhoto = { photo -> state.startEditPhoto(photo) },
            onToggleFavorite = { photo -> state.toggleFavorite(photo) },
            onDeletePhoto = { photo -> state.requestDeletePhoto(photo) },
        )
    }

    if (state.editingPhoto != null) {
        PhotoMetadataEditorDialog(
            takenAtMillis = state.editTakenAtMillis,
            location = state.editLocation,
            onDateTimeChange = { state.updateDateTime(it) },
            onLocationChange = { state.updateLocation(it) },
            onDismiss = { state.dismissEdit() },
            onSave = { state.saveEditedPhoto() },
        )
    }

    if (state.photoPendingDelete != null) {
        AlertDialog(
            onDismissRequest = { state.dismissDelete() },
            shape = RoundedCornerShape(12.dp),
            title = { Text("Delete photo") },
            text = { Text("Are you sure you want to delete this photo?") },
            confirmButton = {
                TextButton(onClick = { state.confirmDelete() }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { state.dismissDelete() }) {
                    Text("Cancel")
                }
            },
        )
    }
}
