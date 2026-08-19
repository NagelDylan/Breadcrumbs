package com.example.breadcrumbs.domain

internal class FakeJourneyDataRepository : JourneyDataRepository {
    private val journeys = mutableListOf(
        Journey(
            id = "journey_japan",
            title = "Japan Spring 2025",
            dateRange = "Apr 1 - Apr 5",
            description = "Cherry blossoms and city walks",
            tabs = emptyList(),
        ),
        Journey(
            id = "journey_france",
            title = "France Summer 2024",
            dateRange = "Jun 10 - Jun 14",
            description = "Paris highlights",
            tabs = emptyList(),
        ),
    )

    private val photos = mutableListOf(
        Photo(
            id = "photo_japan_1",
            journeyId = "journey_japan",
            imageUri = "content://photos/japan_1.jpg",
            takenDate = "2025-04-01",
            latitude = 35.6764,
            longitude = 139.6500,
            isFavorite = false
        ),
        Photo(
            id = "photo_japan_2",
            journeyId = "journey_japan",
            imageUri = "content://photos/japan_2.jpg",
            takenDate = "2025-04-05",
            latitude = 35.0116,
            longitude = 135.7681,
            isFavorite = false
        ),
        Photo(
            id = "photo_france_1",
            journeyId = "journey_france",
            imageUri = "content://photos/france_1.jpg",
            takenDate = "2024-06-10",
            latitude = 48.8584,
            longitude = 2.2945,
            isFavorite = true,
        ),
        Photo(
            id = "photo_france_2",
            journeyId = "journey_france",
            imageUri = "content://photos/france_2.jpg",
            takenDate = "2024-06-12",
            latitude = 48.8606,
            longitude = 2.3376,
            isFavorite = false
        ),
    )

    var storedVisitedCountryCodes: List<String> = listOf("FR", "JP")

    // Call Trackers
    var refreshCalls = 0
    var createJourneyCalls = 0
    var addPhotosCalls = 0
    var deleteJourneyCalls = 0
    var updateJourneyTitleCalls = 0
    var updateJourneyDescriptionCalls = 0
    var removePhotoCalls = 0
    var updatePhotoMetadataCalls = 0
    var togglePhotoFavoriteCalls = 0
    var rebuildTripCalls = 0

    // New Social Call Trackers
    var getJourneyMembersCalls = 0
    var getAddableFriendsCalls = 0
    var addMemberCalls = 0
    var removeMemberCalls = 0
    var leaveJourneyCalls = 0

    var throwOnCreateJourney: Throwable? = null
    private val pendingTripRebuilds = mutableSetOf<String>()

    private var nextJourneyId = 100
    private var nextPhotoId = 1000

    override suspend fun refreshFromDatabase() {
        refreshCalls += 1
    }

    override fun getJourneys(): List<Journey> = journeys.toList()

    override fun getVisitedCountryCodes(): List<String> = storedVisitedCountryCodes

    override fun getJourney(journeyId: String): Journey? = journeys.firstOrNull { it.id == journeyId }

    override fun getPhotosForJourney(journeyId: String): List<Photo> =
        photos.filter { it.journeyId == journeyId }.sortedBy { it.takenDate }

    override fun getPhotosForTab(journeyId: String, tabId: String): List<Photo> =
        when (tabId.lowercase()) {
            "all" -> getPhotosForJourney(journeyId)
            "favourites", "favorites" -> getPhotosForJourney(journeyId).filter { it.isFavorite }
            else -> emptyList()
        }

    override suspend fun createJourney(name: String, description: String, photoUris: List<String>): Journey {
        throwOnCreateJourney?.let { throw it }
        createJourneyCalls += 1

        val journeyId = "journey_created_${nextJourneyId++}"
        val created = Journey(
            id = journeyId,
            title = name,
            dateRange = if (photoUris.isEmpty()) "Mar 30, 2026" else "Mar 30 - Mar 30",
            description = description,
            tabs = emptyList(),
        )
        journeys += created

        if (photoUris.isNotEmpty()) {
            photoUris.distinct().forEach { uri ->
                photos += Photo(
                    id = "photo_${nextPhotoId++}",
                    journeyId = journeyId,
                    imageUri = uri,
                    takenDate = "2026-03-30T09:00:00.000Z",
                    latitude = null,
                    longitude = null,
                    isFavorite = false
                )
            }
            pendingTripRebuilds += journeyId
            updateJourneyDateRange(journeyId)
        }

        return getJourney(journeyId) ?: created
    }

    override suspend fun addPhotosToJourney(journeyId: String, photoUris: List<String>) {
        addPhotosCalls += 1

        photoUris.distinct().forEach { uri ->
            photos += Photo(
                id = "photo_${nextPhotoId++}",
                journeyId = journeyId,
                imageUri = uri,
                takenDate = "2026-03-30T09:00:00.000Z",
                latitude = null,
                longitude = null,
                isFavorite = false
            )
        }

        if (photoUris.isNotEmpty()) {
            pendingTripRebuilds += journeyId
            updateJourneyDateRange(journeyId)
        }
    }

    override suspend fun deleteJourney(journeyId: String) {
        deleteJourneyCalls += 1
        pendingTripRebuilds.remove(journeyId)
        journeys.removeAll { it.id == journeyId }
        photos.removeAll { it.journeyId == journeyId }
    }

    override suspend fun updateJourneyTitle(journeyId: String, title: String) {
        updateJourneyTitleCalls += 1
        val journeyIndex = journeys.indexOfFirst { it.id == journeyId }
        if (journeyIndex >= 0) {
            journeys[journeyIndex] = journeys[journeyIndex].copy(title = title)
        }
    }

    override suspend fun updateJourneyDescription(journeyId: String, description: String) {
        updateJourneyDescriptionCalls += 1
        val journeyIndex = journeys.indexOfFirst { it.id == journeyId }
        if (journeyIndex >= 0) {
            journeys[journeyIndex] = journeys[journeyIndex].copy(description = description)
        }
    }

    override suspend fun removePhotoFromJourney(journeyId: String, photoId: String) {
        removePhotoCalls += 1
        pendingTripRebuilds += journeyId
        photos.removeAll { it.journeyId == journeyId && it.id == photoId }
        updateJourneyDateRange(journeyId)
    }

    override suspend fun updatePhotoMetadata(
        journeyId: String,
        photoId: String,
        takenDate: String,
        latitude: Double?,
        longitude: Double?,
    ) {
        updatePhotoMetadataCalls += 1
        pendingTripRebuilds += journeyId

        val index = photos.indexOfFirst { it.journeyId == journeyId && it.id == photoId }
        if (index >= 0) {
            val existing = photos[index]
            photos[index] = existing.copy(
                takenDate = takenDate,
                latitude = latitude,
                longitude = longitude,
            )
        }
        updateJourneyDateRange(journeyId)
    }

    override suspend fun togglePhotoFavorite(journeyId: String, photoId: String) {
        togglePhotoFavoriteCalls += 1
        val index = photos.indexOfFirst { it.journeyId == journeyId && it.id == photoId }
        if (index >= 0) {
            val existing = photos[index]
            photos[index] = existing.copy(isFavorite = !existing.isFavorite)
        }
    }

    override suspend fun rebuildTripIfNeeded(journeyId: String): Boolean {
        if (!pendingTripRebuilds.remove(journeyId)) return false
        rebuildTripCalls += 1
        return true
    }


    override suspend fun getJourneyMembers(journeyId: String): List<JourneyMember> {
        getJourneyMembersCalls += 1
        return emptyList()
    }

    override suspend fun getAddableFriendsForJourney(journeyId: String): List<User> {
        getAddableFriendsCalls += 1
        return emptyList()
    }

    override suspend fun addMemberToJourney(journeyId: String, userId: String) {
        addMemberCalls += 1
    }

    override suspend fun removeMemberFromJourney(journeyId: String, userId: String) {
        removeMemberCalls += 1
    }

    override suspend fun leaveJourney(journeyId: String) {
        leaveJourneyCalls += 1
    }
    private fun updateJourneyDateRange(journeyId: String) {
        val journeyIndex = journeys.indexOfFirst { it.id == journeyId }
        if (journeyIndex < 0) return

        val journeyPhotos = getPhotosForJourney(journeyId)
        val updatedRange =
            when {
                journeyPhotos.isEmpty() -> "Mar 30, 2026"
                journeyPhotos.size == 1 -> journeyPhotos.first().takenDate
                else -> "${journeyPhotos.first().takenDate} - ${journeyPhotos.last().takenDate}"
            }

        journeys[journeyIndex] = journeys[journeyIndex].copy(dateRange = updatedRange)
    }
}