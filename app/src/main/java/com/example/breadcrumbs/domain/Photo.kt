package com.example.breadcrumbs.domain

data class Photo(
    val id: String,
    val journeyId: String,
    val imageUri: String,
    val mediumImageUri: String? = null,
    val fullImageUri: String = imageUri,
    val takenDate: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isFavorite: Boolean = false,
)
