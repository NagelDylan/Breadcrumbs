package com.example.breadcrumbs.domain

interface JourneyDataRepository {
    suspend fun refreshFromDatabase()
    fun getJourneys(): List<Journey>
    fun getVisitedCountryCodes(): List<String>
    fun getJourney(journeyId: String): Journey?
    fun getPhotosForJourney(journeyId: String): List<Photo>
    fun getPhotosForTab(journeyId: String, tabId: String): List<Photo>
    suspend fun createJourney(name: String, description: String, photoUris: List<String>): Journey
    suspend fun addPhotosToJourney(journeyId: String, photoUris: List<String>)
    suspend fun deleteJourney(journeyId: String)
    suspend fun updateJourneyTitle(journeyId: String, title: String)
    suspend fun updateJourneyDescription(journeyId: String, description: String)
    suspend fun removePhotoFromJourney(journeyId: String, photoId: String)
    suspend fun updatePhotoMetadata(
        journeyId: String,
        photoId: String,
        takenDate: String,
        latitude: Double?,
        longitude: Double?,
    )
    suspend fun togglePhotoFavorite(journeyId: String, photoId: String)
    suspend fun rebuildTripIfNeeded(journeyId: String): Boolean
    suspend fun getJourneyMembers(journeyId: String): List<JourneyMember>
    suspend fun getAddableFriendsForJourney(journeyId: String): List<User>
    suspend fun addMemberToJourney(journeyId: String, userId: String)
    suspend fun removeMemberFromJourney(journeyId: String, userId: String)
    suspend fun leaveJourney(journeyId: String)
}
