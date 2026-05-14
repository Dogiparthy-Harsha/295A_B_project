package com.cartlogai.android.data.network

import com.cartlogai.android.data.model.*
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit API service matching the FastAPI backend at port 8000.
 * Every endpoint from the web frontend's visionClaw.js is mirrored here.
 */
interface ApiService {

    // ─── Auth ───────────────────────────────────────────
    // Login uses form-urlencoded (OAuth2PasswordRequestForm on backend)
    @FormUrlEncoded
    @POST("login")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<TokenResponse>

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<TokenResponse>

    // ─── Chat ───────────────────────────────────────────
    @POST("chat")
    suspend fun chat(@Body request: ChatRequest): Response<ChatResponse>

    // ─── Conversations ──────────────────────────────────
    @GET("conversations")
    suspend fun getConversations(): Response<List<Conversation>>

    @GET("conversations/{id}")
    suspend fun getConversationHistory(@Path("id") id: Int): Response<List<ChatMessage>>

    @DELETE("conversations/{id}")
    suspend fun deleteConversation(@Path("id") id: Int): Response<MessageResponse>

    // ─── Wishlist ───────────────────────────────────────
    @GET("wishlist")
    suspend fun getWishlist(): Response<List<WishlistItem>>

    @POST("wishlist")
    suspend fun addToWishlist(@Body item: WishlistItemRequest): Response<WishlistItem>

    @DELETE("wishlist/{id}")
    suspend fun removeFromWishlist(@Path("id") id: Int): Response<MessageResponse>

    // ─── Profile ────────────────────────────────────────
    @GET("me")
    suspend fun getProfile(): Response<UserProfile>

    @PUT("me/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<MessageResponse>

    @GET("me/stats")
    suspend fun getProfileStats(): Response<ProfileStats>

    // ─── Preferences ────────────────────────────────────
    @GET("me/preferences")
    suspend fun getPreferences(): Response<UserPreferences>

    @PUT("me/preferences")
    suspend fun updatePreferences(@Body prefs: UserPreferences): Response<UserPreferences>

    // ─── Share ──────────────────────────────────────────
    @POST("share")
    suspend fun shareResults(@Body request: ShareRequest): Response<MessageResponse>
}
