package com.cartlogai.android.data.network

import com.cartlogai.android.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Singleton that provides the configured Retrofit instance.
 *
 * BASE_URL points to:
 * - 10.0.2.2:8000 for Android Emulator (alias for host machine localhost)
 * - Change to your Mac's Wi-Fi IP for physical device testing
 */
object RetrofitClient {

    // For emulator: 10.0.2.2 maps to host machine's localhost
    // For physical device with ADB reverse: localhost
    private const val BASE_URL = "http://192.168.1.233:8000/"

    private var apiService: ApiService? = null
    private var currentBaseUrl: String = BASE_URL

    fun getApiService(tokenManager: TokenManager, baseUrl: String = BASE_URL): ApiService {
        if (apiService == null || currentBaseUrl != baseUrl) {
            currentBaseUrl = baseUrl

            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor(tokenManager))
                .addInterceptor(loggingInterceptor)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS) // Longer timeout for AI responses
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(currentBaseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            apiService = retrofit.create(ApiService::class.java)
        }
        return apiService!!
    }
}
