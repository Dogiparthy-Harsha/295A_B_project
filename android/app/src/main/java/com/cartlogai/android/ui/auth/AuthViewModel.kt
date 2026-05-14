package com.cartlogai.android.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartlogai.android.data.local.TokenManager
import com.cartlogai.android.data.model.RegisterRequest
import com.cartlogai.android.data.network.ApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLogin: Boolean = true,
    val username: String = "",
    val password: String = "",
    val email: String = "",
    val phone: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isAuthenticated: Boolean = false
)

class AuthViewModel(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    init {
        // Check if already logged in
        if (tokenManager.isLoggedIn()) {
            _uiState.value = _uiState.value.copy(isAuthenticated = true)
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.value = _uiState.value.copy(username = value, error = null)
    }

    fun onPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(password = value, error = null)
    }

    fun onEmailChange(value: String) {
        _uiState.value = _uiState.value.copy(email = value, error = null)
    }

    fun onPhoneChange(value: String) {
        _uiState.value = _uiState.value.copy(phone = value, error = null)
    }

    fun toggleMode() {
        _uiState.value = _uiState.value.copy(
            isLogin = !_uiState.value.isLogin,
            error = null
        )
    }

    fun submit() {
        val state = _uiState.value
        if (state.username.isBlank() || state.password.isBlank()) {
            _uiState.value = state.copy(error = "Username and password are required")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = if (state.isLogin) {
                    apiService.login(state.username, state.password)
                } else {
                    apiService.register(
                        RegisterRequest(
                            username = state.username,
                            password = state.password,
                            email = state.email.ifBlank { null },
                            phone_number = state.phone.ifBlank { null }
                        )
                    )
                }

                if (response.isSuccessful) {
                    val token = response.body()?.access_token
                    if (token != null) {
                        tokenManager.saveToken(token)
                        tokenManager.saveUsername(state.username)
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isAuthenticated = true
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "No token received"
                        )
                    }
                } else {
                    val errorBody = response.errorBody()?.string() ?: "Authentication failed"
                    // Try to extract "detail" from JSON error
                    val detail = try {
                        val json = com.google.gson.JsonParser.parseString(errorBody).asJsonObject
                        json.get("detail")?.asString ?: errorBody
                    } catch (e: Exception) {
                        errorBody
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = detail
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Connection failed: ${e.localizedMessage}"
                )
            }
        }
    }

    fun logout() {
        tokenManager.clearAll()
        _uiState.value = AuthUiState()
    }
}
