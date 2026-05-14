package com.cartlogai.android.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartlogai.android.data.model.ProductItem
import com.cartlogai.android.data.network.ApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class HistoryProduct(
    val item: ProductItem,
    val source: String
)

data class HistoryUiState(
    val products: List<HistoryProduct> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class HistoryViewModel(private val apiService: ApiService) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val conversationsResponse = apiService.getConversations()
                if (!conversationsResponse.isSuccessful) {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = "Failed to load conversations")
                    return@launch
                }

                val conversations = conversationsResponse.body() ?: emptyList()
                val allProducts = mutableListOf<HistoryProduct>()
                val seenUrls = mutableSetOf<String>()

                for (conv in conversations) {
                    try {
                        val historyResponse = apiService.getConversationHistory(conv.id)
                        if (historyResponse.isSuccessful) {
                            val messages = historyResponse.body() ?: continue
                            for (msg in messages) {
                                msg.results?.let { results ->
                                    results.amazon?.forEach { item ->
                                        val key = item.url ?: item.title ?: ""
                                        if (key.isNotEmpty() && key !in seenUrls) {
                                            seenUrls.add(key)
                                            allProducts.add(HistoryProduct(item, "Amazon"))
                                        }
                                    }
                                    results.ebay?.forEach { item ->
                                        val key = item.url ?: item.title ?: ""
                                        if (key.isNotEmpty() && key !in seenUrls) {
                                            seenUrls.add(key)
                                            allProducts.add(HistoryProduct(item, "eBay"))
                                        }
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        // Skip failed conversation, continue with others
                    }
                }

                _uiState.value = _uiState.value.copy(isLoading = false, products = allProducts)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.localizedMessage)
            }
        }
    }

    fun addToWishlist(product: HistoryProduct) {
        viewModelScope.launch {
            try {
                apiService.addToWishlist(
                    com.cartlogai.android.data.model.WishlistItemRequest(
                        title = product.item.title ?: "Unknown",
                        price = product.item.price,
                        image_url = product.item.image_url,
                        url = product.item.url ?: "",
                        source = product.source.lowercase()
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
