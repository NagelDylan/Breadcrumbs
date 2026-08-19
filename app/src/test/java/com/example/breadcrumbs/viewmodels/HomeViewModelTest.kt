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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var repository: FakeJourneyDataRepository
    private lateinit var viewModel: HomeViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeJourneyDataRepository()
        viewModel = HomeViewModel(repository)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_refreshesJourneysAndVisitedCountriesFromRepository() = runTest {
        advanceUntilIdle()

        val journeyIds = viewModel.journeys.value.map { it.id }
        assertEquals(1, repository.refreshCalls)
        assertEquals(listOf("FR", "JP"), viewModel.visitedCountryCodes.value)
        assertTrue("journey_japan" in journeyIds)
        assertTrue("journey_france" in journeyIds)
    }

    @Test
    fun createJourney_updatesFlowsAndInvokesCompletionCallback() = runTest {
        advanceUntilIdle()
        val beforeCount = viewModel.journeys.value.size
        var callbackJourneyId: String? = null

        viewModel.createJourney(
            name = "Weekend Trip",
            description = "Quick getaway",
            photoUris = listOf("content://photos/new_trip_1.jpg"),
            onComplete = { callbackJourneyId = it.id },
        )

        advanceUntilIdle()

        assertEquals(1, repository.createJourneyCalls)
        assertEquals(0, repository.rebuildTripCalls)
        assertEquals(beforeCount + 1, viewModel.journeys.value.size)
        assertEquals(listOf("FR", "JP"), viewModel.visitedCountryCodes.value)
        assertNull(viewModel.createJourneyError.value)
        assertTrue(callbackJourneyId?.startsWith("journey_created_") == true)
    }

    @Test
    fun createJourney_surfacesRepositoryFailure() = runTest {
        advanceUntilIdle()
        repository.throwOnCreateJourney = IllegalStateException("Upload failed")

        viewModel.createJourney(
            name = "Broken Trip",
            description = "Should fail",
            photoUris = listOf("content://photos/bad.jpg"),
        )

        advanceUntilIdle()

        assertEquals("Upload failed", viewModel.createJourneyError.value)
        assertEquals(false, viewModel.creatingJourney.value)
    }
}
