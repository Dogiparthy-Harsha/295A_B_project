package com.cartlogai.android.ui.navigation

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cartlogai.android.data.local.TokenManager
import com.cartlogai.android.data.network.ApiService
import com.cartlogai.android.ui.auth.AuthScreen
import com.cartlogai.android.ui.auth.AuthViewModel
import com.cartlogai.android.ui.camera.CameraScreen
import com.cartlogai.android.ui.camera.CameraViewModel
import com.cartlogai.android.ui.history.HistoryScreen
import com.cartlogai.android.ui.history.HistoryViewModel
import com.cartlogai.android.ui.profile.ProfileScreen
import com.cartlogai.android.ui.profile.ProfileViewModel
import com.cartlogai.android.ui.wishlist.WishlistScreen
import com.cartlogai.android.ui.wishlist.WishlistViewModel
import com.cartlogai.android.ui.theme.*

enum class Screen {
    Camera, History, Wishlist, Profile
}

data class NavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String,
    val activeColor: Color
)

@Composable
fun AppNavigation(apiService: ApiService, tokenManager: TokenManager) {
    val authViewModel = remember { AuthViewModel(apiService, tokenManager) }
    val authState by authViewModel.uiState.collectAsState()

    if (!authState.isAuthenticated) {
        AuthScreen(viewModel = authViewModel)
        return
    }

    // ─── Main App (authenticated) ───
    var currentScreen by remember { mutableStateOf(Screen.Camera) }

    // Create ViewModels (re-created when screen changes to refresh data)
    val cameraViewModel = remember { CameraViewModel(apiService) }

    val navItems = listOf(
        NavItem(Screen.Camera, Icons.Default.CameraAlt, "Camera", Color.White),
        NavItem(Screen.History, Icons.Default.ShoppingBag, "History", VioletPrimary),
        NavItem(Screen.Wishlist, Icons.Default.Favorite, "Wishlist", FuchsiaAccent),
        NavItem(Screen.Profile, Icons.Default.Person, "Profile", SkyAccent)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Screen content
        when (currentScreen) {
            Screen.Camera -> CameraScreen(viewModel = cameraViewModel)
            Screen.History -> {
                val vm = remember { HistoryViewModel(apiService) }
                HistoryScreen(viewModel = vm)
            }
            Screen.Wishlist -> {
                val vm = remember { WishlistViewModel(apiService) }
                WishlistScreen(viewModel = vm)
            }
            Screen.Profile -> {
                val vm = remember { ProfileViewModel(apiService) }
                ProfileScreen(
                    viewModel = vm,
                    onLogout = {
                        authViewModel.logout()
                    }
                )
            }
        }

        // ─── Bottom Navigation Dock ───
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.6f),
            shadowElevation = 16.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp, start = 24.dp, end = 24.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                navItems.forEach { item ->
                    val isSelected = currentScreen == item.screen
                    IconButton(
                        onClick = { currentScreen = item.screen },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) item.activeColor.copy(alpha = 0.15f)
                                else Color.Transparent
                            )
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) item.activeColor else Color.White.copy(0.4f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
