package com.example.breadcrumbs.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.ui.screens.journey.formatForSupabaseTimestamp
import com.example.breadcrumbs.ui.screens.journey.parseMetadataTimeOrNow

class PhotoInteractionState(
    private val onUpdateMetadata: (Photo) -> Unit,
    private val onDeletePhoto: (Photo) -> Unit,
    private val onToggleFavorite: (Photo) -> Unit,
    private val onShareFallbackText: (String) -> Unit,
) {
    var fullscreenPhotoIndex by mutableStateOf(-1)
    var fullscreenPhotos by mutableStateOf<List<Photo>>(emptyList())

    var editingPhoto by mutableStateOf<Photo?>(null)
    var photoPendingDelete by mutableStateOf<Photo?>(null)
    var editTakenAtMillis by mutableLongStateOf(System.currentTimeMillis())
    var editLocation by mutableStateOf<Pair<Double, Double>?>(null)

    fun openFullscreen(photos: List<Photo>, index: Int) {
        fullscreenPhotos = photos
        fullscreenPhotoIndex = index
    }

    fun dismissFullscreen() {
        fullscreenPhotoIndex = -1
    }

    fun sharePhoto(photo: Photo) {
        onShareFallbackText(photo.imageUri)
    }

    fun startEditPhoto(photo: Photo) {
        editingPhoto = photo
        editTakenAtMillis = parseMetadataTimeOrNow(photo.takenDate)
        editLocation = if (photo.latitude != null && photo.longitude != null) {
            photo.latitude to photo.longitude
        } else {
            null
        }
    }

    fun updateDateTime(millis: Long) {
        editTakenAtMillis = millis
    }

    fun updateLocation(location: Pair<Double, Double>?) {
        editLocation = location
    }

    fun saveEditedPhoto() {
        val targetPhoto = editingPhoto ?: return
        val updated = targetPhoto.copy(
            takenDate = formatForSupabaseTimestamp(editTakenAtMillis),
            latitude = editLocation?.first,
            longitude = editLocation?.second,
        )

        onUpdateMetadata(updated)

        if (fullscreenPhotoIndex >= 0) {
            fullscreenPhotos = fullscreenPhotos.map { if (it.id == updated.id) updated else it }
        }

        editingPhoto = null
    }

    fun dismissEdit() {
        editingPhoto = null
    }

    fun requestDeletePhoto(photo: Photo) {
        photoPendingDelete = photo
    }

    fun dismissDelete() {
        photoPendingDelete = null
    }

    fun confirmDelete() {
        val pending = photoPendingDelete ?: return
        val deletedIndex = fullscreenPhotos.indexOfFirst { it.id == pending.id }

        onDeletePhoto(pending)

        if (fullscreenPhotoIndex >= 0) {
            val remaining = fullscreenPhotos.filterNot { it.id == pending.id }
            fullscreenPhotos = remaining
            if (remaining.isEmpty()) {
                fullscreenPhotoIndex = -1
            } else if (deletedIndex >= 0) {
                fullscreenPhotoIndex = minOf(deletedIndex, remaining.lastIndex)
            }
        }

        photoPendingDelete = null
    }

    fun toggleFavorite(photo: Photo) {
        onToggleFavorite(photo)
        val updated = photo.copy(isFavorite = !photo.isFavorite)

        if (fullscreenPhotoIndex >= 0) {
            fullscreenPhotos = fullscreenPhotos.map { if (it.id == updated.id) updated else it }
        }
    }
}

@Composable
fun rememberPhotoInteractionState(
    onUpdateMetadata: (Photo) -> Unit,
    onDeletePhoto: (Photo) -> Unit,
    onToggleFavorite: (Photo) -> Unit,
): PhotoInteractionState {
    val context = LocalContext.current

    return remember(onUpdateMetadata, onDeletePhoto, onToggleFavorite) {
        PhotoInteractionState(
            onUpdateMetadata = onUpdateMetadata,
            onDeletePhoto = onDeletePhoto,
            onToggleFavorite = onToggleFavorite,
            onShareFallbackText = { imageUri ->
                val uri = Uri.parse(imageUri)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    if (uri.scheme == "content" || uri.scheme == "file") {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } else {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, imageUri)
                    }
                }
                context.startActivity(Intent.createChooser(intent, "Share photo"))
            },
        )
    }
}
