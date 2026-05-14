package com.cartlogai.android.data.model

import com.google.gson.annotations.SerializedName

// ─── Auth ───────────────────────────────────────────────

data class LoginRequest(
    val username: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String? = null,
    val phone_number: String? = null
)

data class TokenResponse(
    val access_token: String,
    val token_type: String
)

// ─── Chat ───────────────────────────────────────────────

data class ChatRequest(
    val message: String,
    val conversation_id: Int? = null,
    val history: List<Map<String, Any>>,
    val image_data: String? = null
)

data class ChatResponse(
    val type: String,
    val message: String,
    val conversation_id: Int,
    val history: List<Map<String, Any>>,
    val results: SearchResults? = null,
    val image_data: String? = null
)

data class SearchResults(
    @SerializedName("ebay") val ebay: List<ProductItem>? = null,
    @SerializedName("amazon") val amazon: List<ProductItem>? = null
)

data class ProductItem(
    @SerializedName("title") val title: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("image_url") val image_url: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("condition") val condition: String? = null,
    @SerializedName("rating") val rating: String? = null
)

// ─── Conversations ──────────────────────────────────────

data class Conversation(
    val id: Int,
    val title: String,
    val created_at: String
)

data class ChatMessage(
    val role: String,
    val content: String? = null,
    val results: SearchResults? = null,
    val image_data: String? = null
)

// ─── Wishlist ───────────────────────────────────────────

data class WishlistItemRequest(
    val title: String,
    val price: String? = null,
    val image_url: String? = null,
    val url: String,
    val source: String
)

data class WishlistItem(
    val id: Int,
    val title: String,
    val price: String? = null,
    val image_url: String? = null,
    val url: String,
    val source: String,
    val saved_at: String
)

// ─── Profile ────────────────────────────────────────────

data class UserProfile(
    val username: String,
    val email: String? = null,
    val phone_number: String? = null
)

data class ChangePasswordRequest(
    val current_password: String,
    val new_password: String
)

data class ProfileStats(
    val total_conversations: Int = 0,
    val total_searches: Int = 0,
    val wishlist_count: Int = 0,
    val favorite_platform: String? = null,
    val source_breakdown: Map<String, Int>? = null,
    val recent_searches: List<RecentSearch>? = null,
    val top_products: List<TopProduct>? = null,
    val member_since: String? = null
)

data class RecentSearch(
    val title: String,
    val created_at: String? = null
)

data class TopProduct(
    val title: String,
    val price: String? = null,
    val source: String? = null,
    val image_url: String? = null
)

// ─── Preferences ────────────────────────────────────────

data class UserPreferences(
    val device_os: String? = null,
    val clothing_size: String? = null,
    val shoe_size: String? = null,
    val gender: String? = null,
    val favorite_color: String? = null,
    val condition_preference: String? = null,
    val budget_range: String? = null,
    val custom_notes: String? = null,
    val custom_fields: List<CustomField>? = null
)

data class CustomField(
    val key: String,
    val value: String
)

// ─── Share ──────────────────────────────────────────────

data class ShareRequest(
    val method: String,
    val results: SearchResults
)

data class MessageResponse(
    val message: String
)
