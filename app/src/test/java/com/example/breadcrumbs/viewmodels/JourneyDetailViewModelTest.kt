package com.example.breadcrumbs.viewmodels

import com.example.breadcrumbs.domain.FakeJourneyDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class JourneyDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var repository: FakeJourneyDataRepository
    private lateinit var viewModel: JourneyDetailViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeJourneyDataRepository()
        viewModel = JourneyDetailViewModel(repository, "journey_france")
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_loadsJourneyFromRepository() = runTest {
        advanceUntilIdle()

        val journey = viewModel.journey.value
        assertNotNull(journey)
        assertEquals("journey_france", journey.id)
        assertEquals("France Summer 2024", journey.title)
        assertEquals(1, repository.refreshCalls)
    }

    @Test
    fun updateJourneyTitle_updatesRepositoryAndRefreshesState() = runTest {
        advanceUntilIdle()
        val beforeTrigger = viewModel.photosUpdateTrigger.value

        viewModel.updateJourneyTitle("France Fall 2024")

        advanceUntilIdle()

        assertEquals(1, repository.updateJourneyTitleCalls)
        assertEquals(beforeTrigger + 1, viewModel.photosUpdateTrigger.value)
        assertEquals("France Fall 2024", repository.getJourney("journey_france")?.title)
        assertEquals("France Fall 2024", viewModel.journey.value?.title)
    }

    @Test
    fun updateJourneyDescription_updatesRepositoryAndRefreshesState() = runTest {
        advanceUntilIdle()
        val beforeTrigger = viewModel.photosUpdateTrigger.value

        viewModel.updateJourneyDescription("Updated notes for Paris and Lyon")

        advanceUntilIdle()

        assertEquals(1, repository.updateJourneyDescriptionCalls)
        assertEquals(beforeTrigger + 1, viewModel.photosUpdateTrigger.value)
        assertEquals("Updated notes for Paris and Lyon", repository.getJourney("journey_france")?.description)
        assertEquals("Updated notes for Paris and Lyon", viewModel.journey.value?.description)
    }

    @Test
    fun addPhotosToJourney_usesRepositoryMutationPathAndRefreshesTripState() = runTest {
        advanceUntilIdle()
        val beforeTrigger = viewModel.photosUpdateTrigger.value
        val beforeCount = repository.getPhotosForJourney("journey_france").size

        viewModel.addPhotosToJourney(
            listOf("content://photos/france_3.jpg", "content://photos/france_4.jpg"),
        )

        advanceUntilIdle()

        assertEquals(1, repository.addPhotosCalls)
        assertEquals(0, repository.rebuildTripCalls)
        assertEquals(beforeTrigger + 1, viewModel.photosUpdateTrigger.value)
        assertEquals(beforeCount + 2, repository.getPhotosForJourney("journey_france").size)
    }

    @Test
    fun removePhotoFromJourney_usesRepositoryMutationPathAndRefreshesTripState() = runTest {
        advanceUntilIdle()
        val original = repository.getPhotosForJourney("journey_france").first()
        val beforeTrigger = viewModel.photosUpdateTrigger.value

        viewModel.removePhotoFromJourney(original.id)

        advanceUntilIdle()

        assertEquals(1, repository.removePhotoCalls)
        assertEquals(0, repository.rebuildTripCalls)
        assertEquals(beforeTrigger + 1, viewModel.photosUpdateTrigger.value)
        assertTrue(repository.getPhotosForJourney("journey_france").none { it.id == original.id })
    }

    @Test
    fun updatePhotoMetadata_usesRepositoryMutationPathAndRefreshesTripState() = runTest {
        advanceUntilIdle()
        val original = repository.getPhotosForJourney("journey_france").first()
        val beforeTrigger = viewModel.photosUpdateTrigger.value

        viewModel.updatePhotoMetadata(
            photoId = original.id,
            takenDate = "2026-03-01T09:00:00.000Z",
            latitude = 37.5665,
            longitude = 126.9780,
        )

        advanceUntilIdle()

        val updated = repository.getPhotosForJourney("journey_france").first { it.id == original.id }
        assertEquals(1, repository.updatePhotoMetadataCalls)
        assertEquals(0, repository.rebuildTripCalls)
        assertEquals(beforeTrigger + 1, viewModel.photosUpdateTrigger.value)
        assertEquals("2026-03-01T09:00:00.000Z", updated.takenDate)
        assertEquals(37.5665, updated.latitude)
        assertEquals(126.9780, updated.longitude)
    }

    @Test
    fun exitJourney_rebuildsOnceAfterMultiplePendingEdits() = runTest {
        advanceUntilIdle()

        val original = repository.getPhotosForJourney("journey_france").first()
        var callbackCount = 0

        viewModel.addPhotosToJourney(listOf("content://photos/france_3.jpg"))
        viewModel.updatePhotoMetadata(
            photoId = original.id,
            takenDate = "2026-03-02T10:30:00.000Z",
            latitude = 40.7128,
            longitude = -74.0060,
        )
        viewModel.removePhotoFromJourney(original.id)

        advanceUntilIdle()
        assertEquals(0, repository.rebuildTripCalls)

        viewModel.exitJourney {
            callbackCount += 1
        }

        advanceUntilIdle()

        assertEquals(1, repository.rebuildTripCalls)
        assertEquals(1, callbackCount)
    }

    @Test
    fun exitJourney_withoutPendingEdits_doesNotRebuild() = runTest {
        advanceUntilIdle()

        var callbackCount = 0

        viewModel.exitJourney {
            callbackCount += 1
        }

        advanceUntilIdle()

        assertEquals(0, repository.rebuildTripCalls)
        assertEquals(1, callbackCount)
    }

    @Test
    fun togglePhotoFavorite_refreshesJourneyPhotos() = runTest {
        advanceUntilIdle()
        val original = repository.getPhotosForJourney("journey_france").first()
        val beforeTrigger = viewModel.photosUpdateTrigger.value

        viewModel.togglePhotoFavorite(original.id)

        advanceUntilIdle()

        val updated = repository.getPhotosForJourney("journey_france").first { it.id == original.id }
        assertEquals(1, repository.togglePhotoFavoriteCalls)
        assertEquals(beforeTrigger + 1, viewModel.photosUpdateTrigger.value)
        assertEquals(!original.isFavorite, updated.isFavorite)
    }

    @Test
    fun deleteJourney_removesJourney() = runTest {
        advanceUntilIdle()
        var callbackCount = 0

        viewModel.deleteJourney {
            callbackCount += 1
        }

        advanceUntilIdle()

        assertEquals(1, repository.deleteJourneyCalls)
        assertEquals(1, callbackCount)
        assertNull(viewModel.journey.value)
        assertNull(repository.getJourney("journey_france"))
        assertTrue(repository.getPhotosForJourney("journey_france").isEmpty())
        assertNull(viewModel.deleteJourneyError.value)
        assertEquals(false, viewModel.deletingJourney.value)
    }
}
