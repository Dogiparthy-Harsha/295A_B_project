package com.cartlogai.android.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartlogai.android.ui.theme.*

@Composable
fun ProfileScreen(viewModel: ProfileViewModel, onLogout: () -> Unit) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SurfaceDark, Color(0xFF090B14)))
            )
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 100.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VioletPrimary)
            }
            return@Column
        }

        // ─── Hero Card ───
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(0.04f),
            border = ButtonDefaults.outlinedButtonBorder.copy(
                brush = Brush.linearGradient(listOf(VioletPrimary.copy(0.15f), Color.White.copy(0.03f)))
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Avatar
                    Surface(
                        shape = CircleShape,
                        color = VioletPrimary.copy(0.2f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                (state.profile?.username?.firstOrNull()?.uppercase() ?: "?"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = VioletPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            state.profile?.username ?: "—",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = VioletPrimary.copy(0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Star, null, tint = VioletPrimary, modifier = Modifier.size(12.dp))
                                    Text("Member", fontSize = 10.sp, color = VioletPrimary.copy(0.9f), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Contact info
                InfoRow(Icons.Default.Email, "Email", state.profile?.email ?: "Not set")
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow(Icons.Default.Phone, "Phone", state.profile?.phone_number ?: "Not set")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Stats Grid ───
        state.stats?.let { stats ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard("Searches", "${stats.total_searches}", Icons.Default.Search, VioletPrimary, Modifier.weight(1f))
                StatCard("Saved", "${stats.wishlist_count}", Icons.Default.Favorite, FuchsiaAccent, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard("Sessions", "${stats.total_conversations}", Icons.Default.ShoppingBag, SkyAccent, Modifier.weight(1f))
                StatCard("Top Source", stats.favorite_platform?.replaceFirstChar { it.uppercase() } ?: "—", Icons.Default.TrendingUp, EmeraldSuccess, Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Shopping Preferences ───
        SectionHeader(Icons.Default.Settings, "Shopping Preferences")
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(0.04f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                state.prefMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.prefIsError) RoseError.copy(0.1f) else EmeraldSuccess.copy(0.1f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Text(
                            msg,
                            color = if (state.prefIsError) RoseError else EmeraldSuccess,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Preference dropdowns
                val prefs = state.preferences
                PrefDropdown("Device / OS", prefs.device_os ?: "", listOf("" to "Select...", "ios" to "iOS", "android" to "Android", "windows" to "Windows", "macos" to "macOS")) {
                    viewModel.updatePreference("device_os", it)
                }
                PrefDropdown("Gender", prefs.gender ?: "", listOf("" to "Select...", "male" to "Male", "female" to "Female", "non-binary" to "Non-binary", "prefer-not-to-say" to "Prefer not to say")) {
                    viewModel.updatePreference("gender", it)
                }
                PrefDropdown("Clothing Size", prefs.clothing_size ?: "", listOf("" to "Select...", "XS" to "XS", "S" to "S", "M" to "M", "L" to "L", "XL" to "XL", "XXL" to "XXL")) {
                    viewModel.updatePreference("clothing_size", it)
                }
                PrefInput("Shoe Size", prefs.shoe_size ?: "", "e.g. 10, EU 44") {
                    viewModel.updatePreference("shoe_size", it)
                }
                PrefInput("Favorite Color", prefs.favorite_color ?: "", "e.g. Black, Navy") {
                    viewModel.updatePreference("favorite_color", it)
                }
                PrefDropdown("Condition", prefs.condition_preference ?: "", listOf("" to "Select...", "new" to "New", "used" to "Used", "refurbished" to "Refurbished", "any" to "Any")) {
                    viewModel.updatePreference("condition_preference", it)
                }
                PrefDropdown("Budget Range", prefs.budget_range ?: "", listOf("" to "Select...", "budget" to "Budget-friendly", "mid-range" to "Mid-range", "premium" to "Premium", "no-limit" to "No limit")) {
                    viewModel.updatePreference("budget_range", it)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.savePreferences() },
                    enabled = !state.prefSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    if (state.prefSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Preferences", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Change Password ───
        SectionHeader(Icons.Default.Shield, "Change Password")
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(0.04f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                state.pwMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.pwIsError) RoseError.copy(0.1f) else EmeraldSuccess.copy(0.1f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Text(
                            msg,
                            color = if (state.pwIsError) RoseError else EmeraldSuccess,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                PasswordField("Current Password", state.currentPassword) { viewModel.onCurrentPasswordChange(it) }
                Spacer(modifier = Modifier.height(10.dp))
                PasswordField("New Password", state.newPassword) { viewModel.onNewPasswordChange(it) }
                Spacer(modifier = Modifier.height(10.dp))
                PasswordField("Confirm New Password", state.confirmPassword) { viewModel.onConfirmPasswordChange(it) }
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.changePassword() },
                    enabled = !state.pwLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    if (state.pwLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Default.Lock, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Password", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Logout ───
        Button(
            onClick = onLogout,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoseError.copy(0.15f), contentColor = RoseError),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Log Out", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ─── Helper Composables ───

@Composable
fun SectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = VioletPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            title.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextTertiary,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(0.04f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = SkyAccent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(label.uppercase(), fontSize = 9.sp, color = TextTertiary, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
                Text(value, fontSize = 13.sp, color = Color.White.copy(0.9f), fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(0.04f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = color.copy(0.12f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label.uppercase(), fontSize = 9.sp, color = TextTertiary, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrefDropdown(label: String, value: String, options: List<Pair<String, String>>, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(label.uppercase(), fontSize = 9.sp, color = TextTertiary, letterSpacing = 1.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = options.find { it.first == value }?.second ?: "Select...",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.White.copy(0.05f),
                    focusedBorderColor = VioletPrimary.copy(0.3f),
                    unfocusedContainerColor = Color.White.copy(0.03f)
                ),
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Color.White.copy(0.8f))
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, display) ->
                    DropdownMenuItem(
                        text = { Text(display, fontSize = 13.sp) },
                        onClick = {
                            onChange(key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PrefInput(label: String, value: String, placeholder: String, onChange: (String) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(label.uppercase(), fontSize = 9.sp, color = TextTertiary, letterSpacing = 1.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(placeholder, color = Color.White.copy(0.2f), fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.White.copy(0.05f),
                focusedBorderColor = VioletPrimary.copy(0.3f),
                unfocusedContainerColor = Color.White.copy(0.03f),
                cursorColor = VioletPrimary
            ),
            modifier = Modifier.fillMaxWidth(),
            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Color.White.copy(0.8f))
        )
    }
}

@Composable
fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    Column {
        Text(label.uppercase(), fontSize = 9.sp, color = TextTertiary, letterSpacing = 1.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        null, tint = TextTertiary, modifier = Modifier.size(18.dp)
                    )
                }
            },
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.White.copy(0.05f),
                focusedBorderColor = VioletPrimary.copy(0.3f),
                unfocusedContainerColor = Color.White.copy(0.03f),
                cursorColor = VioletPrimary
            ),
            modifier = Modifier.fillMaxWidth(),
            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Color.White.copy(0.8f))
        )
    }
}
