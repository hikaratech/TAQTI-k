package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AnalysisEntity
import com.example.data.local.SyncState
import com.example.ui.CloudSyncUiState
import com.example.ui.components.KufiCard
import com.example.ui.components.KufiGoldDivider
import com.example.ui.components.ResponsiveContentContainer
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.LocalTaqtiColors
import com.example.ui.theme.NotoKufiFamily
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    historyItems: List<AnalysisEntity>,
    searchQuery: String,
    favoritesOnly: Boolean,
    currentUser: FirebaseUser?,
    isOfflineEffective: Boolean,
    cloudSyncState: CloudSyncUiState,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onLoadItem: (AnalysisEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSyncNow: () -> Unit,
    onGoToAuthSettings: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    val clipboard = LocalClipboardManager.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }

    val filtered = remember(historyItems, searchQuery, favoritesOnly) {
        historyItems.filter { item ->
            val matchFav = !favoritesOnly || item.favorite
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                item.inputText.contains(q, ignoreCase = true) ||
                item.harakatText.contains(q, ignoreCase = true) ||
                item.bahrArabic.contains(q, ignoreCase = true) ||
                item.bahrTranslit.contains(q, ignoreCase = true)
            matchFav && matchQuery
        }
    }

    val pendingCount = remember(historyItems) {
        historyItems.count { it.syncState == SyncState.LOCAL_ONLY || it.syncState == SyncState.PENDING_SYNC }
    }

    ResponsiveContentContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "history_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Riwayat Aktivitas",
                                style = MaterialTheme.typography.headlineSmall,
                                color = tc.accentBright
                            )
                            Text(
                                text = "Tersimpan lokal (Room) & sinkronisasi Cloud",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SmallBadge(
                            text = "${historyItems.size} catatan",
                            fg = tc.accentBright,
                            bg = tc.cardElevated
                        )
                    }

                    // Cloud Sync Banner Card
                    KufiCard(highlighted = currentUser != null && !isOfflineEffective) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when {
                                    currentUser == null -> Icon(Icons.Filled.CloudOff, null, tint = tc.warnFg)
                                    isOfflineEffective -> Icon(Icons.Filled.CloudOff, null, tint = tc.warnFg)
                                    cloudSyncState is CloudSyncUiState.Syncing -> CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = tc.accent
                                    )
                                    else -> Icon(Icons.Filled.CloudDone, null, tint = tc.okFg)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = when {
                                            currentUser == null -> "Belum terhubung ke Cloud"
                                            isOfflineEffective -> "Sinkronisasi dijeda (Mode Offline)"
                                            cloudSyncState is CloudSyncUiState.Syncing -> "Menyinkronkan data ke Cloud..."
                                            cloudSyncState is CloudSyncUiState.Error -> "Gangguan sinkronisasi"
                                            else -> "Cloud Sync Aktif · ${currentUser.email ?: "Google"}"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = when {
                                            currentUser == null -> "Masuk dengan Google di Pengaturan untuk mencadangkan $pendingCount data."
                                            pendingCount > 0 -> "$pendingCount catatan lokal menunggu unggahan."
                                            cloudSyncState is CloudSyncUiState.Error -> cloudSyncState.message
                                            cloudSyncState is CloudSyncUiState.Synced -> cloudSyncState.message
                                            else -> "Semua riwayat lokal aman di cloud."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (currentUser == null) {
                                Button(
                                    onClick = onGoToAuthSettings,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tc.accent,
                                        contentColor = if (tc.isDark) Color(0xFF0E0F12) else Color.White
                                    ),
                                    modifier = Modifier.testTag("history_signin_nav_button")
                                ) {
                                    Text("Masuk")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onSyncNow,
                                    enabled = !isOfflineEffective && cloudSyncState !is CloudSyncUiState.Syncing,
                                    border = BorderStroke(1.dp, tc.accentBorder),
                                    modifier = Modifier.testTag("sync_now_button")
                                ) {
                                    Icon(Icons.Filled.Sync, null, modifier = Modifier.size(16.dp), tint = tc.accent)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sync", color = tc.accentBright)
                                }
                            }
                        }
                    }

                    // Search & Filter Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Cari syair atau bahr...") },
                            leadingIcon = { Icon(Icons.Filled.Search, null, tint = tc.accent) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tc.accent,
                                unfocusedBorderColor = tc.subtleBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_search_input")
                        )

                        FilterChip(
                            selected = favoritesOnly,
                            onClick = onToggleFavoritesFilter,
                            label = { Text("Favorit") },
                            leadingIcon = {
                                Icon(
                                    if (favoritesOnly) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tc.accent.copy(alpha = 0.22f),
                                selectedLabelColor = tc.accentBright,
                                selectedLeadingIconColor = tc.accentBright
                            ),
                            modifier = Modifier.testTag("history_filter_favorites")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "history_empty") {
                    KufiCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.History,
                                contentDescription = null,
                                tint = tc.accent,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (historyItems.isEmpty()) "Belum ada riwayat analisis" else "Tidak ada hasil yang cocok",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Setiap syair yang Anda analisis di tab Taqti' otomatis tersimpan di Room Database dan disinkronkan saat online.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val syncBadgeText = when (item.syncState) {
                        SyncState.SYNCED -> "Cloud"
                        SyncState.PENDING_SYNC -> "Menunggu"
                        else -> "Lokal"
                    }
                    val syncFg = when (item.syncState) {
                        SyncState.SYNCED -> tc.okFg
                        SyncState.PENDING_SYNC -> tc.watadFg
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val syncBg = when (item.syncState) {
                        SyncState.SYNCED -> tc.okBg
                        SyncState.PENDING_SYNC -> tc.watadBg
                        else -> tc.cardElevated
                    }

                    KufiCard(
                        onClick = { onLoadItem(item) },
                        highlighted = item.favorite,
                        modifier = Modifier.testTag("history_card_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.bahrArabic,
                                    fontFamily = NotoKufiFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tc.accentBright
                                )
                                Text(
                                    text = "${item.bahrTranslit} · ${item.variantLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (item.aiHarakatUsed) {
                                    SmallBadge("AI Harakat", tc.sababFg, tc.sababBg)
                                }
                                SmallBadge(syncBadgeText, syncFg, syncBg)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = item.harakatText,
                            fontFamily = AmiriFamily,
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(textDirection = TextDirection.Rtl),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = item.ramzSummary,
                            fontFamily = NotoKufiFamily,
                            fontSize = 14.sp,
                            color = tc.accent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(textDirection = TextDirection.Rtl),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (item.tafilahSummary != "-") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.tafilahSummary,
                                fontFamily = AmiriFamily,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        KufiGoldDivider()
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFormatter.format(Date(item.createdAtMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row {
                                IconButton(
                                    onClick = { onToggleFavorite(item.id) },
                                    modifier = Modifier.testTag("fav_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (item.favorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Favorit",
                                        tint = if (item.favorite) tc.accentBright else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(
                                            AnnotatedString("${item.harakatText}\nBahr: ${item.bahrArabic}\nRamz: ${item.ramzSummary}\nTafʿīlah: ${item.tafilahSummary}")
                                        )
                                        onShowToast("Disalin ke clipboard")
                                    },
                                    modifier = Modifier.testTag("copy_hist_${item.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.ContentCopy,
                                        contentDescription = "Salin",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteItem(item.id) },
                                    modifier = Modifier.testTag("delete_hist_${item.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Hapus",
                                        tint = tc.warnFg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
