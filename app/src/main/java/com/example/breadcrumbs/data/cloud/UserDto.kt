package com.example.breadcrumbs.data.cloud

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    @SerialName("id") val id: String,
    @SerialName("username") val username: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("countries_visited") val countriesVisited: List<String> = emptyList(),
    @SerialName("profile_photo_url") val profilePhotoUrl: String? = null,
    @SerialName("allow_notifications") val allowNotifications: Boolean = true,
    @SerialName("profile_visibility") val profileVisibility: Boolean = false,
    @SerialName("default_journey_privacy") val defaultJourneyPrivacy: String = "FRIENDS"
)