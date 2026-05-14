package com.cartlogai.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cartlogai.android.data.local.TokenManager
import com.cartlogai.android.data.network.RetrofitClient
import com.cartlogai.android.ui.navigation.AppNavigation
import com.cartlogai.android.ui.theme.CartlogAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tokenManager = TokenManager(applicationContext)
        val apiService = RetrofitClient.getApiService(tokenManager)

        setContent {
            CartlogAITheme {
                AppNavigation(
                    apiService = apiService,
                    tokenManager = tokenManager
                )
            }
        }
    }
}
