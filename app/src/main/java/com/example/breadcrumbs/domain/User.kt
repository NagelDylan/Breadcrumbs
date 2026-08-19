package com.example.breadcrumbs.domain

enum class JourneyPrivacy {
    PUBLIC, FRIENDS, PRIVATE
}
data class User(
    val id: String,
    val email: String,
    val fullName: String,
    val countriesVisited: List<String>? = emptyList(),
    val username: String?,
    val profileImageUrl: String? = null,
    val allowNotifications: Boolean = true,
    val profileVisibilityEnabled: Boolean = false,
    val defaultJourneyPrivacy: JourneyPrivacy = JourneyPrivacy.FRIENDS
)

sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class FriendProfile(
    val user: User,
    val countriesVisited: Int,
    val recentPhotos: List<String>,
    val hasNewJourney: Boolean
)