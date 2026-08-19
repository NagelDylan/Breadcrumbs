package com.example.breadcrumbs.domain

import com.example.breadcrumbs.data.MockAuthRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ModelTest {

    @Test
    fun signUp_withNewEmail_returnsTrueAndUpdatesUser() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)

        val success = model.signUp("new@email.com", "password123")

        assertTrue(success)
        assertNotNull(model.currentUser.value)
        assertEquals("new@email.com", model.currentUser.value?.email)
        assertNull(model.authError.value)
    }

    @Test
    fun signUp_withExistingEmail_returnsFalseAndSetsError() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)
        model.signUp("existing@email.com", "password123")

        val success = model.signUp("existing@email.com", "password123")

        assertFalse(success)
        assertEquals("Email already registered.", model.authError.value)
    }

    @Test
    fun login_withValidCredentials_updatesCurrentUser() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)

        model.login("test@email.com", "password123")

        assertNotNull(model.currentUser.value)
        assertEquals("test@email.com", model.currentUser.value?.email)
        assertNull(model.authError.value)
    }

    @Test
    fun login_withInvalidCredentials_setsAuthError() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)

        model.login("test@email.com", "wrongpassword")

        assertNull(model.currentUser.value)
        assertEquals("Invalid email or password.", model.authError.value)
    }

    @Test
    fun saveName_whenNotLoggedIn_returnsFalseAndSetsError() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)

        val success = model.saveName("Jane Doe", "janedoe99")

        assertFalse(success)
        assertEquals("You must be logged in to save your name.", model.authError.value)
    }

    @Test
    fun saveName_whenRepositoryFails_returnsFalseAndSetsError() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)
        // Force a failure by bypassing login and setting a fake user ID that the MockRepo doesn't know
        model.setUserData(
            User(id = "unknown_id", email = "test@email.com", fullName = "Demo", username = "demo")
        )

        val success = model.saveName("Jane Doe", "janedoe99")

        assertFalse(success)
        assertEquals("User not found", model.authError.value)
    }

    @Test
    fun logout_clearsCurrentUser() = runBlocking {
        val mockRepo = MockAuthRepository()
        val model = Model(authRepository = mockRepo)
        model.login("test@email.com", "password123")

        model.logout()

        assertNull(model.currentUser.value)
        assertNull(model.authError.value)
    }

    @Test
    fun setUserData_updatesCurrentUser() = runBlocking {
        val model = Model(authRepository = MockAuthRepository())
        val mockUser = User(
            id = "999",
            email = "manual@email.com",
            fullName = "Manual",
            username = "manual"
        )

        model.setUserData(mockUser)

        assertEquals(mockUser, model.currentUser.value)
    }

    @Test
    fun setFriends_updatesCurrentFriends() = runBlocking {
        val model = Model(authRepository = MockAuthRepository())
        val mockFriends = listOf(
            User(id = "1", email = "friend1@email.com", fullName = "Friend 1", username = "f1"),
            User(id = "2", email = "friend2@email.com", fullName = "Friend 2", username = "f2")
        )

        model.setFriends(mockFriends)

        assertEquals(mockFriends, model.currentFriends.value)
    }

    @Test
    fun updateCurrentUserData_withExistingUser_updatesFields() = runBlocking {
        val model = Model(authRepository = MockAuthRepository())
        val initialUser = User(
            id = "123",
            email = "old@email.com",
            fullName = "Old Name",
            username = "oldName",
            profileImageUrl = "oldUrl"
        )
        model.setUserData(initialUser)

        model.updateCurrentUserData(
            userId = "123",
            newName = "New Name",
            newEmail = "new@email.com",
            newPhoto = "newUrl",
            userName = "newName"
        )

        val updatedUser = model.currentUser.value
        assertNotNull(updatedUser)
        assertEquals("New Name", updatedUser.fullName)
        assertEquals("new@email.com", updatedUser.email)
        assertEquals("newName", updatedUser.username)
        assertEquals("newUrl", updatedUser.profileImageUrl)
    }

    @Test
    fun updateCurrentUserData_withNullUser_createsNewUser() = runBlocking {
        val model = Model(authRepository = MockAuthRepository())

        model.updateCurrentUserData(
            userId = "456",
            newName = "New Name",
            newEmail = "new@email.com",
            newPhoto = "newUrl",
            userName = "newName"
        )

        val newUser = model.currentUser.value
        assertNotNull(newUser)
        assertEquals("456", newUser.id)
        assertEquals("New Name", newUser.fullName)
        assertEquals("new@email.com", newUser.email)
        assertEquals("newName", newUser.username)
    }

    @Test
    fun updateUserSettings_updatesSettings() = runBlocking {
        val model = Model(authRepository = MockAuthRepository())
        val initialUser = User(
            id = "123",
            email = "user@email.com",
            fullName = "User",
            username = "user"
        )
        model.setUserData(initialUser)

        model.updateUserSettings(
            notifications = true,
            visibility = false,
            privacy = JourneyPrivacy.PRIVATE
        )

        val updatedUser = model.currentUser.value
        assertNotNull(updatedUser)
        assertTrue(updatedUser.allowNotifications)
        assertFalse(updatedUser.profileVisibilityEnabled)
        assertEquals(JourneyPrivacy.PRIVATE, updatedUser.defaultJourneyPrivacy)
    }
}