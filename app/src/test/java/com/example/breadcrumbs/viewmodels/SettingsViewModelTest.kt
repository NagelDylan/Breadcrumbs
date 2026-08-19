package com.example.breadcrumbs.viewmodels

import com.example.breadcrumbs.data.FakeSettingsRepository
import com.example.breadcrumbs.domain.Model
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

@OptIn(ExperimentalCoroutinesApi::class)
internal class SettingsViewModelTest {

    private lateinit var fakeRepository: FakeSettingsRepository
    private lateinit var globalModel: Model
    private lateinit var viewModel: SettingsViewModel

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        fakeRepository = FakeSettingsRepository()
        val mockAuthRepo = com.example.breadcrumbs.data.MockAuthRepository()

        globalModel = Model(authRepository = mockAuthRepo)

        val startingUser = com.example.breadcrumbs.domain.User(
            id = "test_user_123",
            email = "old@test.com",
            fullName = "Old Name",
            username = "testUser"
        )

        fakeRepository.simulatedUser = startingUser
        globalModel.setUserData(startingUser)

        viewModel = SettingsViewModel(fakeRepository, globalModel)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun saveProfileChanges_withValidData_updatesGlobalModelAndEmitsSuccess() = runTest {
        viewModel.saveProfileChanges("New Name", "new@test.com")

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(true, state.saveSuccess)

        val currentUser = globalModel.currentUser.value
        assertEquals("New Name", currentUser?.fullName)
        assertEquals("new@test.com", currentUser?.email)
    }

    @Test
    fun saveProfileChanges_withMissingAtSymbol_emitsErrorState() = runTest {
        viewModel.saveProfileChanges("New Name", "bademailformat.com")

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(false, state.saveSuccess)
        assertEquals("Invalid email format.", state.errorMessage)

        val currentUser = globalModel.currentUser.value
        assertEquals("Old Name", currentUser?.fullName)
    }

    @Test
    fun changePassword_withValidUser_emitsSuccessState() = runTest {
        viewModel.resetSuccessState()
        viewModel.changePassword("newSecurePassword123")

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertNull(state.errorMessage, "Expected no error, but got: ${state.errorMessage}")
        assertEquals(true, state.saveSuccess)
    }

    @Test
    fun changePassword_whenSessionIsLost_emitsErrorState() = runTest {
        globalModel.logout()

        viewModel.changePassword("newSecurePassword123")

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(false, state.saveSuccess)
        assertEquals("Session lost! Please log out and log back in.", state.errorMessage)
    }


}