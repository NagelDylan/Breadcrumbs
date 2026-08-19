package com.example.breadcrumbs.domain

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.example.breadcrumbs.data.SupabaseModule
import com.example.breadcrumbs.utils.PhotoUtils
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration.Companion.hours

class JourneyRepository(private val context: Context) : JourneyDataRepository {
    private val supabase = SupabaseModule.client

    // These caches keep the existing synchronous UI-facing API unchanged.
    private var journeys: List<Journey> = emptyList()
    private var photos: List<Photo> = emptyList()
    private var visitedCountryCodes: List<String> = emptyList()
    private val pendingTripRebuilds = mutableSetOf<String>()
    private val signedUrlCache = mutableMapOf<String, CachedSignedUrl>()

    override suspend fun refreshFromDatabase() {
        withContext(Dispatchers.IO) {
            val currentUserId = supabase.auth.currentUserOrNull()?.id.orEmpty()

            val ownedTripDtos =
                if (currentUserId.isBlank()) {
                    emptyList()
                } else {
                    supabase.from("trips").select {
                        filter { eq("creator_user_id", currentUserId) }
                    }.decodeList<TripDto>()
                }

            val membershipRows =
                if (currentUserId.isBlank()) {
                    emptyList()
                } else {
                    supabase.from("trip_members").select {
                        filter { eq("user_id", currentUserId) }
                    }.decodeList<TripMemberDto>()
                }

            val visibleTripIds =
                (ownedTripDtos.map { it.id } + membershipRows.map { it.tripId })
                    .distinct()

            val tripDtos =
                if (visibleTripIds.isEmpty()) {
                    emptyList()
                } else {
                    supabase.from("trips").select {
                        filter { isIn("id", visibleTripIds) }
                    }.decodeList<TripDto>()
                }

            val photoDtos =
                if (visibleTripIds.isEmpty()) {
                    emptyList()
                } else {
                    supabase.from("trip_photos").select {
                        filter { isIn("trip_id", visibleTripIds) }
                    }.decodeList<TripPhotoDto>()
                }

            visitedCountryCodes =
                if (currentUserId.isBlank()) {
                    emptyList()
                } else {
                    supabase.from("users").select {
                        filter { eq("id", currentUserId) }
                    }.decodeList<UserCountriesDto>()
                        .firstOrNull()
                        ?.countriesVisited
                        .orEmpty()
                        .map { it.trim().uppercase(Locale.US) }
                        .filter { it.length == 2 }
                        .distinct()
                        .sorted()
                }

            val signablePaths =
                photoDtos
                    .flatMap { dto -> listOfNotNull(dto.thumbPath, dto.medSizePath, dto.originalPath) }
                    .filterNot { it.startsWith("http", ignoreCase = true) }
                    .distinct()

            val nowMs = System.currentTimeMillis()
            val pathsNeedingSign =
                signablePaths.filter { path ->
                    val cached = signedUrlCache[path]
                    cached == null || (cached.expiresAtMs - nowMs) <= SIGNED_URL_REFRESH_BUFFER_MS
                }

            if (pathsNeedingSign.isNotEmpty()) {
                val newlySigned =
                    supabase
                        .storage
                        .from("trip-media")
                        .createSignedUrls(SIGNED_URL_TTL_HOURS.hours, *pathsNeedingSign.toTypedArray())

                val expiresAtMs = nowMs + SIGNED_URL_TTL_MS
                newlySigned.forEach { result ->
                    signedUrlCache[result.path] = CachedSignedUrl(result.signedURL, expiresAtMs)
                }
            }

            val signedUrlByPath =
                signablePaths.associateWith { path ->
                    signedUrlCache[path]?.url.orEmpty()
                }

            val mappedPhotos =
                photoDtos.map { dto ->
                    val previewUri = resolveSignedPath(dto.thumbPath, signedUrlByPath)
                        ?: resolveSignedPath(dto.medSizePath, signedUrlByPath)
                        ?: resolveSignedPath(dto.originalPath, signedUrlByPath)
                        ?: ""
                    val mediumUri = resolveSignedPath(dto.medSizePath, signedUrlByPath)
                    val fullUri = resolveSignedPath(dto.originalPath, signedUrlByPath)
                        ?: mediumUri
                        ?: previewUri

                    val (lat, lng) = dto.location.toLatLng()

                    Photo(
                        id = dto.id,
                        journeyId = dto.tripId,
                        imageUri = previewUri,
                        mediumImageUri = mediumUri,
                        fullImageUri = fullUri,
                        takenDate = dto.capturedAt.orEmpty(),
                        latitude = lat,
                        longitude = lng,
                        isFavorite = dto.isFavourite ?: false,
                    )
                }

            val photosByJourney = mappedPhotos.groupBy { it.journeyId }

            journeys =
                tripDtos
                    .sortedByDescending { it.updatedAt }
                    .map { dto ->
                        val journeyPhotos = photosByJourney[dto.id].orEmpty().sortedBy { it.takenDate }
                        Journey(
                            id = dto.id,
                            title = dto.title,
                            dateRange = journeyPhotos.toDateRange(),
                            description = dto.description.orEmpty(),
                            tabs = emptyList(),
                        )
                    }

            photos = mappedPhotos
        }
    }

    override fun getJourneys(): List<Journey> = journeys

    override fun getVisitedCountryCodes(): List<String> = visitedCountryCodes

    override fun getJourney(journeyId: String): Journey? = journeys.firstOrNull { it.id == journeyId }

    override fun getPhotosForJourney(journeyId: String): List<Photo> =
        photos
            .filter { it.journeyId == journeyId }
            .sortedBy { it.takenDate }

    override fun getPhotosForTab(journeyId: String, tabId: String): List<Photo> {
        val filtered =
            when (tabId.lowercase(Locale.US)) {
                "all" -> photos.filter { it.journeyId == journeyId }
                "favourites", "favorites" -> photos.filter { it.journeyId == journeyId && it.isFavorite }
                else -> emptyList()
            }

        return filtered.sortedBy { it.takenDate }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun createJourney(name: String, description: String, photoUris: List<String>): Journey {
        return withContext(Dispatchers.IO) {
            val journeyId = UUID.randomUUID().toString()
            val currentUserId = requireCurrentUserId()
            val pendingPhotos = preparePendingTripPhotos(journeyId, photoUris, currentUserId)

            try {
                supabase.from("trips").insert(
                    NewTripInsertDto(
                        id = journeyId,
                        creatorUserId = currentUserId,
                        title = name,
                        description = description,
                        photoCount = 0,
                        stopCount = 0,
                    ),
                )


                if (pendingPhotos.isNotEmpty()) {
                    insertTripPhotos(pendingPhotos)
                    uploadPendingTripPhotos(pendingPhotos)
                    pendingTripRebuilds += journeyId
                }
            } catch (error: Exception) {
                rollbackFailedJourneyCreation(journeyId, pendingPhotos)
                throw error
            }

            refreshFromDatabase()

            getJourney(journeyId)
                ?: Journey(
                    id = journeyId,
                    title = name,
                    description = description,
                    dateRange = getCurrentDateRange(),
                    tabs = emptyList(),
                )
        }
    }

    override suspend fun addPhotosToJourney(journeyId: String, photoUris: List<String>) {
        withContext(Dispatchers.IO) {
            val currentUserId = requireCurrentUserId()
            val pendingPhotos = preparePendingTripPhotos(journeyId, photoUris, currentUserId)

            if (pendingPhotos.isEmpty()) return@withContext

            try {
                insertTripPhotos(pendingPhotos)
                uploadPendingTripPhotos(pendingPhotos)
                pendingTripRebuilds += journeyId
            } catch (error: Exception) {
                rollbackFailedPhotoBatch(journeyId, pendingPhotos)
                throw error
            }

            refreshFromDatabase()
        }
    }

    override suspend fun deleteJourney(journeyId: String) {
        withContext(Dispatchers.IO) {
            val photoRecords =
                supabase.from("trip_photos").select {
                    filter { eq("trip_id", journeyId) }
                }.decodeList<TripPhotoMutationDto>()

            val uploadedPaths =
                photoRecords
                    .flatMap { listOfNotNull(it.originalPath, it.medSizePath, it.thumbPath) }
                    .distinct()

            supabase.from("trip_photos").delete {
                filter { eq("trip_id", journeyId) }
            }

            supabase.from("trip_stops").delete {
                filter { eq("trip_id", journeyId) }
            }

            supabase.from("trips").delete {
                filter { eq("id", journeyId) }
            }

            runCatching {
                deleteUploadedPaths(uploadedPaths)
            }

            pendingTripRebuilds.remove(journeyId)
            journeys = journeys.filterNot { it.id == journeyId }
            photos = photos.filterNot { it.journeyId == journeyId }

            refreshFromDatabase()
        }
    }

    override suspend fun updateJourneyTitle(journeyId: String, title: String) {
        withContext(Dispatchers.IO) {
            supabase.from("trips").update(
                {
                    set("title", title)
                },
            ) {
                filter { eq("id", journeyId) }
            }

            updateCachedJourney(journeyId) { journey ->
                journey.copy(title = title)
            }
        }
    }

    override suspend fun updateJourneyDescription(journeyId: String, description: String) {
        withContext(Dispatchers.IO) {
            supabase.from("trips").update(
                {
                    set("description", description)
                },
            ) {
                filter { eq("id", journeyId) }
            }

            updateCachedJourney(journeyId) { journey ->
                journey.copy(description = description)
            }
        }
    }

    override suspend fun getJourneyMembers(journeyId: String): List<JourneyMember> {
        return withContext(Dispatchers.IO) {
            val currentUserId = supabase.auth.currentUserOrNull()?.id.orEmpty()
            val trip = supabase.from("trips").select {
                filter { eq("id", journeyId) }
            }.decodeList<TripWithOwnerDto>().firstOrNull() ?: return@withContext emptyList()

            val membershipRows = supabase.from("trip_members").select {
                filter { eq("trip_id", journeyId) }
            }.decodeList<TripMemberDto>()

            val roleByUserId = membershipRows.associate { it.userId to it.role }
            val memberIds = (membershipRows.map { it.userId } + trip.creatorUserId).distinct()
            if (memberIds.isEmpty()) return@withContext emptyList()

            val users = supabase.from("users").select {
                filter { isIn("id", memberIds) }
            }.decodeList<MemberUserDto>()

            users
                .map { user ->
                    val role = when {
                        user.id == trip.creatorUserId -> OWNER_ROLE
                        else -> roleByUserId[user.id] ?: MEMBER_ROLE
                    }
                    JourneyMember(
                        userId = user.id,
                        fullName = user.fullName?.takeIf { it.isNotBlank() } ?: user.username ?: "Unknown",
                        username = user.username,
                        profileImageUrl = user.profilePhotoUrl,
                        role = role,
                        isCurrentUser = user.id == currentUserId,
                    )
                }
                .sortedWith(
                    compareByDescending<JourneyMember> { it.role.equals(OWNER_ROLE, ignoreCase = true) }
                        .thenBy { it.fullName.lowercase(Locale.US) },
                )
        }
    }

    override suspend fun getAddableFriendsForJourney(journeyId: String): List<User> {
        return withContext(Dispatchers.IO) {
            val currentUserId = requireCurrentUserId()

            val tripOwnerId =
                supabase.from("trips").select {
                    filter { eq("id", journeyId) }
                }.decodeList<TripWithOwnerDto>()
                    .firstOrNull()
                    ?.creatorUserId

            val acceptedFriendRows = supabase.from("friends").select {
                filter {
                    eq("status", "accepted")
                    or {
                        eq("requester_id", currentUserId)
                        eq("addressee_id", currentUserId)
                    }
                }
            }.decodeList<FriendshipDto>()

            if (acceptedFriendRows.isEmpty()) return@withContext emptyList()

            val friendIds =
                acceptedFriendRows.map {
                    if (it.requesterId == currentUserId) it.addresseeId else it.requesterId
                }.distinct()

            val existingMemberIds =
                supabase.from("trip_members").select {
                    filter { eq("trip_id", journeyId) }
                }.decodeList<TripMemberDto>()
                    .map { it.userId }
                    .toMutableSet()
                    .apply {
                        if (!tripOwnerId.isNullOrBlank()) add(tripOwnerId)
                    }

            val candidateIds = friendIds.filterNot { it in existingMemberIds }
            if (candidateIds.isEmpty()) return@withContext emptyList()

            supabase.from("users").select {
                filter { isIn("id", candidateIds) }
            }.decodeList<MemberUserDto>()
                .map { dto ->
                    User(
                        id = dto.id,
                        email = dto.email.orEmpty(),
                        fullName = dto.fullName?.takeIf { it.isNotBlank() } ?: dto.username ?: "Unknown",
                        username = dto.username,
                        profileImageUrl = dto.profilePhotoUrl,
                    )
                }
                .sortedBy { it.fullName.lowercase(Locale.US) }
        }
    }

    override suspend fun addMemberToJourney(journeyId: String, userId: String) {
        withContext(Dispatchers.IO) {
            val existing = supabase.from("trip_members").select {
                filter {
                    eq("trip_id", journeyId)
                    eq("user_id", userId)
                }
            }.decodeList<TripMemberDto>()

            if (existing.isNotEmpty()) return@withContext

            supabase.from("trip_members").insert(
                TripMemberInsertDto(
                    tripId = journeyId,
                    userId = userId,
                    role = MEMBER_ROLE,
                    joinedAt = Instant.now().toString(),
                ),
            )

            refreshFromDatabase()
        }
    }

    override suspend fun removeMemberFromJourney(journeyId: String, userId: String) {
        withContext(Dispatchers.IO) {
            supabase.from("trip_members").delete {
                filter {
                    eq("trip_id", journeyId)
                    eq("user_id", userId)
                }
            }

            refreshFromDatabase()
        }
    }

    override suspend fun leaveJourney(journeyId: String) {
        withContext(Dispatchers.IO) {
            val currentUserId = requireCurrentUserId()
            removeMemberFromJourney(journeyId, currentUserId)
        }
    }

    private fun requireCurrentUserId(): String =
        supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("You must be logged in to upload trip photos")

    private fun preparePendingTripPhotos(
        journeyId: String,
        photoUris: List<String>,
        currentUserId: String,
    ): List<PendingTripPhoto> {
        val distinctUris = photoUris.distinct()
        if (distinctUris.isEmpty()) return emptyList()

        val extractedPhotos =
            distinctUris.map { uriString ->
                val uri = uriString.toUri()
                val originalBytes =
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Unable to read photo data for $uri")

                val metadata = PhotoUtils.extractPhotoMetadata(context, uri)

                ExtractedTripPhoto(
                    sourceUri = uri,
                    originalBytes = originalBytes,
                    originalContentType = resolveOriginalContentType(uri),
                    thumbnailBytes = PhotoUtils.createThumbnailBytes(context, uri),
                    mediumBytes = PhotoUtils.createMediumBytes(context, uri),
                    capturedAtEpochMillis = metadata.capturedAtEpochMillis,
                )
            }

        val resolvedCapturedAt = resolveCapturedAtEpochs(extractedPhotos.map { it.capturedAtEpochMillis })

        return extractedPhotos.mapIndexed { index, extracted ->
            val photoId = UUID.randomUUID().toString()
            val originalPath = "$journeyId/$photoId/original"
            val thumbPath = "$journeyId/$photoId/thumb"
            val mediumPath = "$journeyId/$photoId/medium"

            PendingTripPhoto(
                id = photoId,
                originalPath = originalPath,
                thumbPath = thumbPath,
                mediumPath = mediumPath,
                originalBytes = extracted.originalBytes,
                originalContentType = extracted.originalContentType,
                thumbnailBytes = extracted.thumbnailBytes,
                mediumBytes = extracted.mediumBytes,
                insertDto = NewTripImageInsertDto(
                    id = photoId,
                    tripId = journeyId,
                    uploadedByUserId = currentUserId,
                    thumbPath = thumbPath,
                    medSizePath = mediumPath,
                    originalPath = originalPath,
                    capturedAt = PhotoUtils.formatCapturedAt(resolvedCapturedAt[index]),
                    countryCode = null,
                    location = null,
                ),
            )
        }
    }

    private fun resolveOriginalContentType(uri: Uri): ContentType {
        val mimeType = context.contentResolver.getType(uri)
        return runCatching {
            ContentType.parse(mimeType ?: "image/jpeg")
        }.getOrElse {
            ContentType.Image.JPEG
        }
    }

    private fun resolveCapturedAtEpochs(rawEpochs: List<Long?>): List<Long> {
        return JourneyRepositorySupport.resolveCapturedAtEpochs(rawEpochs)
    }

    private suspend fun insertTripPhotos(pendingPhotos: List<PendingTripPhoto>) {
        if (pendingPhotos.isEmpty()) return

        supabase.from("trip_photos").insert(pendingPhotos.map { it.insertDto })
    }

    private suspend fun uploadPendingTripPhotos(pendingPhotos: List<PendingTripPhoto>) {
        val tripMediaBucket = supabase.storage.from("trip-media")

        pendingPhotos.forEach { photo ->
            tripMediaBucket.upload(photo.originalPath, photo.originalBytes) {
                upsert = true
                contentType = photo.originalContentType
            }
            tripMediaBucket.upload(photo.mediumPath, photo.mediumBytes) {
                upsert = true
                contentType = ContentType.Image.JPEG
            }
            tripMediaBucket.upload(photo.thumbPath, photo.thumbnailBytes) {
                upsert = true
                contentType = ContentType.Image.JPEG
            }
        }
    }

    private suspend fun rollbackFailedJourneyCreation(
        journeyId: String,
        pendingPhotos: List<PendingTripPhoto>,
    ) {
        runCatching {
            deleteUploadedFiles(pendingPhotos)
        }

        runCatching {
            supabase.from("trips").delete {
                filter { eq("id", journeyId) }
            }
        }
    }

    private suspend fun rollbackFailedPhotoBatch(
        journeyId: String,
        pendingPhotos: List<PendingTripPhoto>,
    ) {
        runCatching {
            deleteUploadedFiles(pendingPhotos)
        }

        pendingPhotos.forEach { photo ->
            runCatching {
                supabase.from("trip_photos").delete {
                    filter {
                        eq("trip_id", journeyId)
                        eq("id", photo.id)
                    }
                }
            }
        }

        runCatching {
            rebuildTrip(journeyId)
        }
    }

    private suspend fun deleteUploadedFiles(pendingPhotos: List<PendingTripPhoto>) {
        deleteUploadedPaths(
            pendingPhotos.flatMap { photo ->
                listOf(photo.originalPath, photo.mediumPath, photo.thumbPath)
            },
        )
    }

    private suspend fun deleteUploadedPaths(paths: List<String>) {
        if (paths.isNotEmpty()) {
            paths.forEach { signedUrlCache.remove(it) }
            supabase.storage.from("trip-media").delete(paths)
        }
    }

    private suspend fun getTripPhotoMutationRecord(
        journeyId: String,
        photoId: String,
    ): TripPhotoMutationDto? =
        supabase.from("trip_photos").select {
            filter {
                eq("trip_id", journeyId)
                eq("id", photoId)
            }
        }.decodeList<TripPhotoMutationDto>().firstOrNull()

    private suspend fun rebuildTrip(tripId: String) {
        val firstAttempt = runCatching {
            supabase.postgrest.rpc("rebuild_trip", mapOf("trip_id" to tripId))
        }
        if (firstAttempt.isSuccess) return

        val secondAttempt = runCatching {
            supabase.postgrest.rpc("rebuild_trip", mapOf("p_trip_id" to tripId))
        }
        if (secondAttempt.isSuccess) return

        throw (secondAttempt.exceptionOrNull() ?: firstAttempt.exceptionOrNull() ?: IllegalStateException("Failed to rebuild trip"))
    }

    override suspend fun removePhotoFromJourney(journeyId: String, photoId: String) {
        withContext(Dispatchers.IO) {
            val photoRecord = getTripPhotoMutationRecord(journeyId, photoId) ?: return@withContext

            supabase.from("trip_photos").delete {
                filter {
                    eq("trip_id", journeyId)
                    eq("id", photoId)
                }
            }

            pendingTripRebuilds += journeyId

            runCatching {
                deleteUploadedPaths(
                    listOfNotNull(photoRecord.originalPath, photoRecord.medSizePath, photoRecord.thumbPath),
                )
            }

            refreshFromDatabase()
        }
    }

    override suspend fun updatePhotoMetadata(
        journeyId: String,
        photoId: String,
        takenDate: String,
        latitude: Double?,
        longitude: Double?,
    ) {
        withContext(Dispatchers.IO) {
            val countryCode =
                if (latitude != null && longitude != null) {
                    PhotoUtils.resolveCountryCode(context, latitude, longitude)
                } else {
                    null
                }

            supabase.postgrest.rpc(
                "update_trip_photo_metadata",
                UpdateTripPhotoMetadataParams(
                    tripId = journeyId,
                    photoId = photoId,
                    capturedAt = takenDate,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = countryCode,
                ),
            )
            pendingTripRebuilds += journeyId
            updateCachedPhotoMetadata(
                journeyId = journeyId,
                photoId = photoId,
                takenDate = takenDate,
                latitude = latitude,
                longitude = longitude,
            )
        }
    }

    override suspend fun togglePhotoFavorite(journeyId: String, photoId: String) {
        withContext(Dispatchers.IO) {
            val currentIsFavorite =
                photos.firstOrNull { it.journeyId == journeyId && it.id == photoId }?.isFavorite
                    ?: supabase.from("trip_photos").select {
                        filter {
                            eq("trip_id", journeyId)
                            eq("id", photoId)
                        }
                    }.decodeList<TripPhotoFavoriteDto>()
                        .firstOrNull()
                        ?.isFavourite
                    ?: false

            val nextIsFavorite = !currentIsFavorite

            supabase.from("trip_photos").update(
                {
                    set("is_favorite", nextIsFavorite)
                },
            ) {
                filter {
                    eq("trip_id", journeyId)
                    eq("id", photoId)
                }
            }

            updateCachedPhotoFavorite(
                journeyId = journeyId,
                photoId = photoId,
                isFavorite = nextIsFavorite,
            )
        }
    }

    override suspend fun rebuildTripIfNeeded(journeyId: String): Boolean {
        return withContext(Dispatchers.IO) {
            if (!pendingTripRebuilds.contains(journeyId)) {
                false
            } else {
                rebuildTrip(journeyId)
                pendingTripRebuilds.remove(journeyId)
                true
            }
        }
    }

    private fun updateCachedPhotoMetadata(
        journeyId: String,
        photoId: String,
        takenDate: String,
        latitude: Double?,
        longitude: Double?,
    ) {
        val photoIndex = photos.indexOfFirst { it.journeyId == journeyId && it.id == photoId }
        if (photoIndex < 0) return

        val updatedPhotos = photos.toMutableList()
        updatedPhotos[photoIndex] =
            updatedPhotos[photoIndex].copy(
                takenDate = takenDate,
                latitude = latitude,
                longitude = longitude,
            )
        photos = updatedPhotos

        journeys =
            journeys.map { journey ->
                if (journey.id != journeyId) {
                    journey
                } else {
                    journey.copy(
                        dateRange = photos.filter { it.journeyId == journeyId }.toDateRange(),
                    )
                }
            }
    }

    private fun updateCachedPhotoFavorite(
        journeyId: String,
        photoId: String,
        isFavorite: Boolean,
    ) {
        val photoIndex = photos.indexOfFirst { it.journeyId == journeyId && it.id == photoId }
        if (photoIndex < 0) return

        val updatedPhotos = photos.toMutableList()
        updatedPhotos[photoIndex] = updatedPhotos[photoIndex].copy(isFavorite = isFavorite)
        photos = updatedPhotos
    }

    private fun updateCachedJourney(journeyId: String, transform: (Journey) -> Journey) {
        journeys = journeys.map { journey ->
            if (journey.id == journeyId) transform(journey) else journey
        }
    }

    private fun resolveSignedPath(
        path: String?,
        signedUrlByPath: Map<String, String>,
    ): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith("http", ignoreCase = true)) {
            path
        } else {
            signedUrlByPath[path]
        }
    }

    private fun JsonElement?.toLatLng(): Pair<Double?, Double?> = JourneyRepositorySupport.parseLocation(this)

    private fun List<Photo>.toDateRange(): String {
        if (isEmpty()) return getCurrentDateRange()

        val sorted = sortedBy { it.takenDate }
        val first = sorted.first().takenDate.take(10)
        val last = sorted.last().takenDate.take(10)

        if (first.isBlank() || last.isBlank()) return getCurrentDateRange()
        return calculateDateRange(first, last)
    }

    private fun calculateDateRange(firstDate: String, lastDate: String): String {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val outputFormat = SimpleDateFormat("MMM d", Locale.getDefault())

        return try {
            val first = inputFormat.parse(firstDate)
            val last = inputFormat.parse(lastDate)

            if (first != null && last != null) {
                if (firstDate == lastDate) {
                    outputFormat.format(first)
                } else {
                    "${outputFormat.format(first)} - ${outputFormat.format(last)}"
                }
            } else {
                getCurrentDateRange()
            }
        } catch (_: Exception) {
            getCurrentDateRange()
        }
    }

    private fun getCurrentDateRange(): String {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return dateFormat.format(java.util.Date())
    }
}

@Serializable
private data class TripDto(
    val id: String,
    @SerialName("creator_user_id")
    val creatorUserId: String,
    val title: String,
    val description: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

@Serializable
private data class TripWithOwnerDto(
    val id: String,
    @SerialName("creator_user_id")
    val creatorUserId: String,
)

@Serializable
private data class TripMemberDto(
    @SerialName("trip_id")
    val tripId: String,
    @SerialName("user_id")
    val userId: String,
    val role: String,
)

@Serializable
private data class TripMemberInsertDto(
    @SerialName("trip_id")
    val tripId: String,
    @SerialName("user_id")
    val userId: String,
    val role: String,
    @SerialName("joined_at")
    val joinedAt: String,
)

@Serializable
private data class FriendshipDto(
    @SerialName("requester_id")
    val requesterId: String,
    @SerialName("addressee_id")
    val addresseeId: String,
)

@Serializable
private data class MemberUserDto(
    val id: String,
    val email: String? = null,
    @SerialName("full_name")
    val fullName: String? = null,
    val username: String? = null,
    @SerialName("profile_photo_url")
    val profilePhotoUrl: String? = null,
)

@Serializable
private data class TripPhotoDto(
    val id: String,
    @SerialName("trip_id")
    val tripId: String,
    @SerialName("captured_at")
    val capturedAt: String? = null,
    val location: JsonElement? = null,
    @SerialName("thumb_path")
    val thumbPath: String? = null,
    @SerialName("med_size_path")
    val medSizePath: String? = null,
    @SerialName("original_path")
    val originalPath: String? = null,
    @SerialName("is_favorite")
    val isFavourite: Boolean? = null,
)

@Serializable
private data class TripPhotoFavoriteDto(
    @SerialName("is_favorite")
    val isFavourite: Boolean? = null,
)

@Serializable
private data class TripPhotoMutationDto(
    @SerialName("thumb_path")
    val thumbPath: String? = null,
    @SerialName("med_size_path")
    val medSizePath: String? = null,
    @SerialName("original_path")
    val originalPath: String? = null,
)

@Serializable
private data class NewTripInsertDto(
    val id: String,
    @SerialName("creator_user_id")
    val creatorUserId: String,
    val title: String,
    val description: String,
    @SerialName("photo_count")
    val photoCount: Int,
    @SerialName("stop_count")
    val stopCount: Int,
)

@Serializable
private data class NewTripImageInsertDto(
    val id: String,
    @SerialName("trip_id")
    val tripId: String,
    @SerialName("uploaded_by_user_id")
    val uploadedByUserId: String,
    @SerialName("thumb_path")
    val thumbPath: String,
    @SerialName("med_size_path")
    val medSizePath: String,
    @SerialName("original_path")
    val originalPath: String,
    @SerialName("captured_at")
    val capturedAt: String,
    @SerialName("country_code")
    val countryCode: String? = null,
    val location: String? = null,
)

@Serializable
private data class UserCountriesDto(
    @SerialName("countries_visited")
    val countriesVisited: List<String> = emptyList(),
)

@Serializable
private data class UpdateTripPhotoMetadataParams(
    @SerialName("p_trip_id")
    val tripId: String,
    @SerialName("p_photo_id")
    val photoId: String,
    @SerialName("p_captured_at")
    val capturedAt: String,
    @SerialName("p_lat")
    val latitude: Double? = null,
    @SerialName("p_lng")
    val longitude: Double? = null,
    @SerialName("p_country_code")
    val countryCode: String? = null,
)

private data class ExtractedTripPhoto(
    val sourceUri: Uri,
    val originalBytes: ByteArray,
    val originalContentType: ContentType,
    val thumbnailBytes: ByteArray,
    val mediumBytes: ByteArray,
    val capturedAtEpochMillis: Long?,
)

private data class PendingTripPhoto(
    val id: String,
    val originalPath: String,
    val thumbPath: String,
    val mediumPath: String,
    val originalBytes: ByteArray,
    val originalContentType: ContentType,
    val thumbnailBytes: ByteArray,
    val mediumBytes: ByteArray,
    val insertDto: NewTripImageInsertDto,
)

private data class CachedSignedUrl(
    val url: String,
    val expiresAtMs: Long,
)

private const val OWNER_ROLE = "creator"
private const val MEMBER_ROLE = "contributor"
private const val SIGNED_URL_TTL_HOURS = 6
private const val SIGNED_URL_TTL_MS = SIGNED_URL_TTL_HOURS * 60L * 60L * 1000L
private const val SIGNED_URL_REFRESH_BUFFER_MS = 5L * 60L * 1000L

