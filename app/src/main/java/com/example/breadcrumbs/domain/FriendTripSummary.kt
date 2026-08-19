package com.example.breadcrumbs.domain

data class FriendTripSummary(
    val id: String,
    val title: String,
    val description: String,
    val coverPhotoUrl: String?,
    val photoCount: Int,
    val dateRange: String = ""
)