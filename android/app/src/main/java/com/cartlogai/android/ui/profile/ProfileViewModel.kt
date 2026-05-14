package com.cartlogai.android.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartlogai.android.data.model.*
import com.cartlogai.android.data.network.ApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile? = null,
    val stats: ProfileStats? = null,
    val preferences: UserPreferences = UserPreferences(),
    val isLoading: Boolean = true,
    val error: String? = null,
    // Password change
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val pwLoading: Boolean = false,
    val pwMessage: String? = null,
    val pwIsError: Boolean = false,
    // Preferences
    val prefSaving: Boolean = false,
    val prefMessage: String? = null,
    val prefIsError: Boolean = false
)

class ProfileViewModel(private val apiService: ApiService) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val profileResponse = apiService.getProfile()
                val statsResponse = apiService.getProfileStats()
                val prefsResponse = apiService.getPreferences()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    profile = profileResponse.body(),
                    stats = statsResponse.body(),
                    preferences = prefsResponse.body() ?: UserPreferences()
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.localizedMessage
                )
            }
        }
    }

    // Password change
    fun onCurrentPasswordChange(v: String) { _uiState.value = _uiState.value.copy(currentPassword = v, pwMessage = null) }
    fun onNewPasswordChange(v: String) { _uiState.value = _uiState.value.copy(newPassword = v, pwMessage = null) }
    fun onConfirmPasswordChange(v: String) { _uiState.value = _uiState.value.copy(confirmPassword = v, pwMessage = null) }

    fun changePassword() {
        val state = _uiState.value
        if (state.newPassword != state.confirmPassword) {
            _uiState.value = state.copy(pwMessage = "Passwords do not match", pwIsError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(pwLoading = true, pwMessage = null)
            try {
                val response = apiService.changePassword(
                    ChangePasswordRequest(state.currentPassword, state.newPassword)
                )
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        pwLoading = false,
                        pwMessage = "Password changed successfully!",
                        pwIsError = false,
                        currentPassword = "",
                        newPassword = "",
                        confirmPassword = ""
                    )
                } else {
                    val error = try {
                        val json = com.google.gson.JsonParser.parseString(response.errorBody()?.string()).asJsonObject
                        json.get("detail")?.asString ?: "Failed"
                    } catch (e: Exception) { "Failed to change password" }
                    _uiState.value = _uiState.value.copy(pwLoading = false, pwMessage = error, pwIsError = true)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    pwLoading = false,
                    pwMessage = e.localizedMessage ?: "Error",
                    pwIsError = true
                )
            }
        }
    }

    // Preferences
    fun updatePreference(key: String, value: String) {
        val prefs = _uiState.value.preferences
        val updated = when (key) {
            "device_os" -> prefs.copy(device_os = value)
            "clothing_size" -> prefs.copy(clothing_size = value)
            "shoe_size" -> prefs.copy(shoe_size = value)
            "gender" -> prefs.copy(gender = value)
            "favorite_color" -> prefs.copy(favorite_color = value)
            "condition_preference" -> prefs.copy(condition_preference = value)
            "budget_range" -> prefs.copy(budget_range = value)
            "custom_notes" -> prefs.copy(custom_notes = value)
            else -> prefs
        }
        _uiState.value = _uiState.value.copy(preferences = updated, prefMessage = null)
    }

    fun savePreferences() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(prefSaving = true, prefMessage = null)
            try {
                val response = apiService.updatePreferences(_uiState.value.preferences)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        prefSaving = false,
                        prefMessage = "Preferences saved!",
                        prefIsError = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        prefSaving = false,
                        prefMessage = "Failed to save",
                        prefIsError = true
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    prefSaving = false,
                    prefMessage = e.localizedMessage ?: "Error",
                    prefIsError = true
                )
            }
        }
    }
}
