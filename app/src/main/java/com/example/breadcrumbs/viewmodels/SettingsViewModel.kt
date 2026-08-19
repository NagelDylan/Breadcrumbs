package com.example.breadcrumbs.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.domain.Model
import com.example.breadcrumbs.domain.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val saveSuccess: Boolean = false
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val globalModel: Model
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun saveProfileChanges(newName: String, newEmail: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, saveSuccess = false) }
            val currentUser = globalModel.currentUser.value
            val userId = globalModel.currentUser.value?.id

            if (userId == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Session lost! Please log out and log back in.") }
                return@launch
            }

            val result = repository.updateProfile(
                userId = userId,
                fullName = newName,
                email = newEmail
            )

            result.fold(
                onSuccess = {
                    globalModel.updateCurrentUserData(
                        userId = userId,
                        newName = newName,
                        newEmail = newEmail,
                        userName = currentUser?.username,
                        newPhoto = currentUser?.profileImageUrl
                    )

                    _uiState.update { it.copy(isLoading = false, saveSuccess = true)}
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
            )
        }
    }

    fun saveProfilePhoto(imageBytes: ByteArray, onSuccess: () -> Unit = {}) {
        val currentUser = globalModel.currentUser.value ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, saveSuccess = false) }

            val result = repository.updateProfilePhoto(
                userId = currentUser.id,
                imageBytes = imageBytes
            )

            result.fold(
                onSuccess = {
                    val freshUser = repository.fetchCurrentUser()
                    if (freshUser != null) {
                        globalModel.updateCurrentUserData(
                            userId = freshUser.id,
                            newName = freshUser.fullName,
                            newEmail = freshUser.email,
                            userName = freshUser.username,
                            newPhoto = freshUser.profileImageUrl
                        )
                    }
                    _uiState.update { it.copy(isLoading = false, saveSuccess = true) }
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
            )
        }
    }

    fun changePassword(newPassword: String) {
        val currentUser = globalModel.currentUser.value

        if (currentUser == null) {
            _uiState.update { it.copy(errorMessage = "Session lost! Please log out and log back in.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, saveSuccess = false) }

            val result = repository.updatePassword(
                userId = currentUser.id,
                newPassword = newPassword
            )
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, saveSuccess = true) }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
            )
        }
    }

    fun resetSuccessState() {
        _uiState.update { it.copy(saveSuccess = false) }
    }
}