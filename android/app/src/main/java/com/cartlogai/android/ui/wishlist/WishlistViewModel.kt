package com.cartlogai.android.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartlogai.android.data.model.WishlistItem
import com.cartlogai.android.data.network.ApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class WishlistUiState(
    val items: List<WishlistItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class WishlistViewModel(private val apiService: ApiService) : ViewModel() {

    private val _uiState = MutableStateFlow(WishlistUiState())
    val uiState: StateFlow<WishlistUiState> = _uiState

    init {
        loadWishlist()
    }

    fun loadWishlist() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = apiService.getWishlist()
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        items = response.body() ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Failed to load wishlist"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.localizedMessage
                )
            }
        }
    }

    fun removeItem(itemId: Int) {
        viewModelScope.launch {
            try {
                val response = apiService.removeFromWishlist(itemId)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        items = _uiState.value.items.filter { it.id != itemId }
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
