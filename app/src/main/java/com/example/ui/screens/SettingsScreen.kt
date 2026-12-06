package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.AuthHelper
import com.example.data.local.PalettePreset
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.ui.components.KufiCard
import com.example.ui.components.KufiGoldDivider
import com.example.ui.components.ResponsiveContentContainer
import com.example.ui.components.TaqtiLogo
import com.example.ui.theme.LocalTaqtiColors
import com.google.firebase.auth.FirebaseUser

private val CUSTOM_COLOR_SWATCHES = listOf(
    0xFFD4AF37L, // Classic Gold
    0xFFE5A93CL, // Amber Brass
    0xFF2EA87EL, // Emerald
    0xFF289DA8L, // Teal Kufi
    0xFF4F8FF7L, // Sapphire
    0xFF9C7CF4L, // Amethyst
    0xFFD96459L, // Damascus Crimson
    0xFFE07A5FL  // Terracotta Bronze
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    isNetworkConnected: Boolean,
    currentUser: FirebaseUser?,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPalettePresetChange: (PalettePreset) -> Unit,
    onCustomAccentChange: (Long) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onRelaxedZihafChange: (Boolean) -> Unit,
    onSilahHaChange: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    ResponsiveContentContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TaqtiLogo(size = 44.dp)
                    Column {
                        Text(
                            text = "Pengaturan & Tema",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.accentBright
                        )
                        Text(
                            text = "Kustomisasi visual dinamis, mode offline, & akun Cloud",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Light / Dark Mode Selector
            item(key = "theme_mode_card") {
                KufiCard(highlighted = true) {
                    Text(
                        text = "Mode Terang / Gelap",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.accentBright
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sesuaikan pencahayaan layar untuk kenyamanan membaca syair.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                                ThemeMode.DARK -> Icons.Filled.DarkMode
                                ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                            }
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tc.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = tc.accentBright,
                                    selectedLeadingIconColor = tc.accentBright
                                ),
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 2. Dynamic Color Palette Customization
            item(key = "palette_card") {
                KufiCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, null, tint = tc.accent)
                        Text(
                            text = "Palet Warna Dinamis",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.accentBright
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Dasar gradien hitam-abu dengan garis aksen gold, atau pilih tema warna kustom sesuai selera.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PalettePreset.entries.filter { it != PalettePreset.CUSTOM }.forEach { preset ->
                            val selected = prefs.palettePreset == preset
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) tc.accent.copy(alpha = 0.14f) else tc.cardElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) tc.accent else tc.subtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPalettePresetChange(preset) }
                                    .testTag("palette_${preset.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.accentHex))
                                                .border(1.5.dp, Color(preset.accentLightHex), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF101114),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(preset.displayName, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                preset.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    KufiGoldDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Atau pilih warna aksen kustom:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CUSTOM_COLOR_SWATCHES.forEachIndexed { idx, argb ->
                            val isChosen = prefs.palettePreset == PalettePreset.CUSTOM && prefs.customAccentArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.onSurface else tc.subtleBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { onCustomAccentChange(argb) }
                                    .testTag("custom_swatch_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    Icon(Icons.Filled.Check, "Dipilih", tint = Color(0xFF101114), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Offline Mode & Arud Rules
            item(key = "offline_and_rules_card") {
                KufiCard {
                    Text(
                        text = "Mode Offline & Kaidah ʿArūḍ",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.accentBright
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingToggleRow(
                        title = "Mode Offline",
                        subtitle = if (prefs.offlineMode) {
                            "Aktif — analisis & riwayat lokal Room berjalan penuh tanpa jaringan."
                        } else if (!isNetworkConnected) {
                            "Perangkat sedang offline — menggunakan penyimpanan lokal otomatis."
                        } else {
                            "Nonaktif — Cloud Sync & Harakat AI siap digunakan."
                        },
                        checked = prefs.offlineMode,
                        onCheckedChange = onOfflineModeChange,
                        testTag = "switch_offline_mode"
                    )

                    KufiGoldDivider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingToggleRow(
                        title = "Izinkan Zihāf pada ʿArūḍ & Ḍarb",
                        subtitle = "Memperluas pencocokan wazan saat ujung syatar mengalami variasi zihāf.",
                        checked = prefs.relaxedZihaf,
                        onCheckedChange = onRelaxedZihafChange,
                        testTag = "switch_relaxed_zihaf"
                    )

                    KufiGoldDivider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingToggleRow(
                        title = "Panjangkan Hāʾ Dhamīr (Ṣilah)",
                        subtitle = "Membaca mad opsional pada هُ / هِ di antara dua huruf berharakat.",
                        checked = prefs.silahHa,
                        onCheckedChange = onSilahHaChange,
                        testTag = "switch_silah_ha"
                    )
                }
            }

            // 4. Google Account & Cloud Sync
            item(key = "cloud_account_card") {
                KufiCard(highlighted = currentUser != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = if (currentUser != null) tc.okFg else tc.accent
                        )
                        Text(
                            text = "Akun Google & Cloud Sync",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.accentBright
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    if (currentUser == null) {
                        Text(
                            text = "Masuk dengan akun Google untuk mencadangkan dan menyinkronkan riwayat analisis Room Anda ke Cloud Firestore secara aman.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                isSigningIn = true
                                AuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onShowToast("Berhasil masuk dengan Google")
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        onShowToast(msg)
                                    },
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            },
                            enabled = !isSigningIn,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tc.accent,
                                contentColor = if (tc.isDark) Color(0xFF0E0F12) else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("google_signin_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = if (tc.isDark) Color(0xFF0E0F12) else Color.White
                                )
                            } else {
                                Text("Sign in with Google", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text(
                            text = currentUser.displayName ?: "Pengguna Google",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = currentUser.email ?: currentUser.uid,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !prefs.offlineMode && isNetworkConnected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tc.accent,
                                    contentColor = if (tc.isDark) Color(0xFF0E0F12) else Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_sync_button")
                            ) {
                                Icon(Icons.Filled.Sync, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sinkronkan", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    AuthHelper.signOut(credentialManager, scope) {
                                        onShowToast("Keluar dari akun Google")
                                    }
                                },
                                border = BorderStroke(1.dp, tc.warnFg.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("google_signout_button")
                            ) {
                                Icon(Icons.Filled.Logout, null, modifier = Modifier.size(18.dp), tint = tc.warnFg)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Keluar", color = tc.warnFg)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tc = LocalTaqtiColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (tc.isDark) Color(0xFF101114) else Color.White,
                checkedTrackColor = tc.accent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
