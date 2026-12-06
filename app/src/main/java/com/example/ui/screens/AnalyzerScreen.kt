package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arud.ArudTables
import com.example.arud.BaytAnalysisResult
import com.example.arud.CandidateView
import com.example.arud.ComponentCategory
import com.example.arud.FootView
import com.example.arud.ShatrView
import com.example.data.local.ThemeMode
import com.example.ui.AiHarakatState
import com.example.ui.AnalyzerUiState
import com.example.ui.components.KufiCard
import com.example.ui.components.KufiGoldDivider
import com.example.ui.components.ResponsiveContentContainer
import com.example.ui.components.TaqtiLogo
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.LocalTaqtiColors
import com.example.ui.theme.NotoKufiFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyzerScreen(
    state: AnalyzerUiState,
    themeMode: ThemeMode,
    isOfflineEffective: Boolean,
    onInputChange: (String) -> Unit,
    onPresetSelected: (Int) -> Unit,
    onModeChange: (String) -> Unit,
    onIsKitabahChange: (Boolean) -> Unit,
    onAnalyzeClick: () -> Unit,
    onAiHarakatClick: () -> Unit,
    onDismissAiNotice: () -> Unit,
    onClearClick: () -> Unit,
    onSelectAlternative: (baytIdx: Int, candIdx: Int) -> Unit,
    onReanalyzeManual: (baytIdx: Int, lines: List<String>) -> Unit,
    onResetManual: (baytIdx: Int) -> Unit,
    onToggleThemeQuick: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    val clipboard = LocalClipboardManager.current

    ResponsiveContentContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header with Kufi Murabba' Logo + Title + Quick Status
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TaqtiLogo(size = 46.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "TAQTI'",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = tc.accentBright,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تَقْطِيْع",
                                    fontFamily = NotoKufiFamily,
                                    fontSize = 16.sp,
                                    color = tc.accent,
                                    style = TextStyle(textDirection = TextDirection.Rtl)
                                )
                            }
                            Text(
                                text = "Mīzān ʿArūḍ · Ramz ا ه ا ه",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isOfflineEffective) tc.warnBg else tc.okBg,
                            border = BorderStroke(1.dp, if (isOfflineEffective) tc.warnFg.copy(0.4f) else tc.okFg.copy(0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOfflineEffective) Icons.Filled.CloudOff else Icons.Filled.Wifi,
                                    contentDescription = if (isOfflineEffective) "Mode Offline" else "Online",
                                    tint = if (isOfflineEffective) tc.warnFg else tc.okFg,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isOfflineEffective) "Offline" else "Online",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOfflineEffective) tc.warnFg else tc.okFg
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleThemeQuick,
                            modifier = Modifier.testTag("quick_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (tc.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Ganti mode terang atau gelap",
                                tint = tc.accent
                            )
                        }
                    }
                }
            }

            // 2. Input Card
            item(key = "input_panel") {
                KufiCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Syair Arab",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.accentBright
                        )
                        Text(
                            text = "Pisahkan ṣadr & ʿajuz dengan *",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.inputText,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verse_input"),
                        minLines = 3,
                        maxLines = 6,
                        textStyle = TextStyle(
                            fontFamily = AmiriFamily,
                            fontSize = 22.sp,
                            lineHeight = 36.sp,
                            textDirection = TextDirection.Rtl,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        placeholder = {
                            Text(
                                text = "أدخل البيت الشعري هنا... مثال:\nقفا نبك من ذكرى حبيب ومنزل * بسقط اللوى بين الدخول فحومل",
                                fontFamily = AmiriFamily,
                                fontSize = 18.sp,
                                lineHeight = 30.sp,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tc.accent,
                            unfocusedBorderColor = tc.subtleBorder,
                            focusedContainerColor = if (tc.isDark) Color(0xFF0E1014) else Color.White,
                            unfocusedContainerColor = if (tc.isDark) Color(0xFF0E1014) else Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // AI Harakat Banner or Status
                    AnimatedVisibility(visible = state.needsHarakatWarning && state.aiHarakatState !is AiHarakatState.Loading) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = tc.warnBg,
                            border = BorderStroke(1.dp, tc.warnFg.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = tc.warnFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Input belum berharakat lengkap. Gunakan Harakat AI agar taqṭīʿ akurat.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tc.warnFg
                                    )
                                }
                                TextButton(
                                    onClick = onAiHarakatClick,
                                    modifier = Modifier.testTag("banner_ai_harakat_btn")
                                ) {
                                    Text("Lengkapi", color = tc.accentBright, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    when (val aiState = state.aiHarakatState) {
                        is AiHarakatState.Loading -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = tc.cardElevated,
                                border = BorderStroke(1.dp, tc.accentBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = tc.accent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "AI sedang memberi harakat sesuai kaidah Nahwu & ʿArūḍ...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        is AiHarakatState.Success -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = tc.okBg,
                                border = BorderStroke(1.dp, tc.okFg.copy(0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, null, tint = tc.okFg, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = aiState.note,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tc.okFg
                                        )
                                    }
                                    IconButton(onClick = onDismissAiNotice, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Clear, "Tutup", tint = tc.okFg, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        is AiHarakatState.Error -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = tc.warnBg,
                                border = BorderStroke(1.dp, tc.warnFg.copy(0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = aiState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tc.warnFg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissAiNotice, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Clear, "Tutup", tint = tc.warnFg, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        AiHarakatState.Idle -> Unit
                    }

                    // Primary Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onAnalyzeClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("analyze_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tc.accent,
                                contentColor = if (tc.isDark) Color(0xFF0E0F12) else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analisis", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onAiHarakatClick,
                            enabled = state.aiHarakatState !is AiHarakatState.Loading,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_harakat_button"),
                            border = BorderStroke(1.2.dp, tc.accentBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = tc.accentBright),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Harakat AI", fontWeight = FontWeight.SemiBold)
                        }

                        IconButton(
                            onClick = onClearClick,
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.dp, tc.subtleBorder, RoundedCornerShape(12.dp))
                                .testTag("clear_button")
                        ) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = "Kosongkan input",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    KufiGoldDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    // Mode & Options
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = state.mode == "bayt",
                            onClick = { onModeChange("bayt") },
                            label = { Text("Bait Lengkap") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tc.accent.copy(alpha = 0.2f),
                                selectedLabelColor = tc.accentBright
                            ),
                            modifier = Modifier.testTag("mode_bayt_chip")
                        )
                        FilterChip(
                            selected = state.mode == "shatr",
                            onClick = { onModeChange("shatr") },
                            label = { Text("Satu Syatar") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tc.accent.copy(alpha = 0.2f),
                                selectedLabelColor = tc.accentBright
                            ),
                            modifier = Modifier.testTag("mode_shatr_chip")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onIsKitabahChange(!state.isKitabahInput) }
                                .padding(end = 6.dp)
                        ) {
                            Checkbox(
                                checked = state.isKitabahInput,
                                onCheckedChange = onIsKitabahChange,
                                modifier = Modifier.testTag("checkbox_is_kitabah")
                            )
                            Text("Kitābah", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Contoh 16 Bahr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // Preset chips in RTL order
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArudTables.PRESETS.forEachIndexed { idx, preset ->
                                val selected = state.selectedPresetIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) tc.accent else tc.cardElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) tc.accentBright else tc.subtleBorder
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onPresetSelected(idx) }
                                        .testTag("preset_$idx")
                                ) {
                                    Text(
                                        text = preset.bahrArabic,
                                        fontFamily = AmiriFamily,
                                        fontSize = 16.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) {
                                            if (tc.isDark) Color(0xFF0E0F12) else Color.White
                                        } else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Summary & Ramz Legend
            if (state.results.isNotEmpty()) {
                item(key = "summary_bar") {
                    val matched = state.results.filter { it.selectedCandidate != null }
                    val tally = matched.groupingBy { it.selectedCandidate!!.bahr.ar }.eachCount()

                    KufiCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.results.size} bait dianalisis",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tc.accentBright
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 6.dp)
                                ) {
                                    tally.forEach { (bahrAr, count) ->
                                        SmallBadge(text = "$bahrAr × $count", fg = tc.accentBright, bg = tc.cardElevated)
                                    }
                                    val unmatched = state.results.size - matched.size
                                    if (unmatched > 0) {
                                        SmallBadge(text = "$unmatched belum cocok", fg = tc.warnFg, bg = tc.warnBg)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val fullCopy = buildCopyAllText(state.results)
                                    clipboard.setText(AnnotatedString(fullCopy))
                                    onShowToast("Semua hasil taqṭīʿ disalin")
                                },
                                border = BorderStroke(1.dp, tc.accentBorder),
                                modifier = Modifier.testTag("copy_all_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(15.dp), tint = tc.accent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Salin Semua", fontSize = 12.sp, color = tc.accentBright)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        KufiGoldDivider()
                        Spacer(modifier = Modifier.height(10.dp))

                        // Ramz ا ه ا ه RTL Legend + Sabab/Watad/Fasilah Legend
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LegendDot("Sabab", tc.sababBg, tc.sababFg)
                            LegendDot("Watad", tc.watadBg, tc.watadFg)
                            LegendDot("Fāṣilah", tc.fasilahBg, tc.fasilahFg)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ramz dibaca dari kanan (RTL):  ا  = huruf hidup (mutaḥarrik)  ·  ه  = huruf mati / mad (sākin)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Bayt Analysis Cards
            itemsIndexed(state.results, key = { idx, item -> "bayt_${idx}_${item.lines.hashCode()}" }) { index, res ->
                BaytResultCard(
                    baytIndex = index,
                    result = res,
                    onSelectAlternative = { candIdx -> onSelectAlternative(index, candIdx) },
                    onReanalyzeManual = { lines -> onReanalyzeManual(index, lines) },
                    onResetManual = { onResetManual(index) },
                    onCopyBayt = {
                        clipboard.setText(AnnotatedString(buildBaytCopyText(index, res)))
                        onShowToast("Hasil bait ${index + 1} disalin")
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaytResultCard(
    baytIndex: Int,
    result: BaytAnalysisResult,
    onSelectAlternative: (Int) -> Unit,
    onReanalyzeManual: (List<String>) -> Unit,
    onResetManual: () -> Unit,
    onCopyBayt: () -> Unit
) {
    val tc = LocalTaqtiColors.current
    val cand = result.selectedCandidate
    var showManualEdit by remember { mutableStateOf(false) }

    KufiCard(highlighted = cand != null) {
        if (cand == null) {
            // Unmatched View
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "؟",
                        fontFamily = NotoKufiFamily,
                        fontSize = 26.sp,
                        color = tc.warnFg
                    )
                    Text(
                        text = "Bait ${baytIndex + 1} · belum cocok",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                SmallBadge("Periksa Harakat", tc.warnFg, tc.warnBg)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.warnBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tidak ada bahr yang cocok persis. Gunakan Harakat AI atau ubah kitābah di bawah.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tc.warnFg,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            result.defaultKitabah.forEachIndexed { idx, kit ->
                val ramz = result.defaultRamzArabic.getOrNull(idx) ?: ""
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.cardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (result.defaultKitabah.size > 1) "Kitābah ${idx + 1}" else "Kitābah",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = kit,
                            fontFamily = AmiriFamily,
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            style = TextStyle(textDirection = TextDirection.Rtl),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ramz (dari kanan)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ramz,
                            fontFamily = NotoKufiFamily,
                            fontSize = 18.sp,
                            color = tc.accentBright,
                            style = TextStyle(textDirection = TextDirection.Rtl),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            if (result.nearestMatches.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Bahr terdekat:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                result.nearestMatches.forEach { near ->
                    Text(
                        text = "• ${near.bahr.ar} (${near.variant.lab}) — selisih ${near.distance} dari ${near.totalLength} huruf",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        } else {
            // Matched Bahr View
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = cand.bahr.ar,
                            fontFamily = NotoKufiFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = tc.accentBright,
                            style = TextStyle(textDirection = TextDirection.Rtl)
                        )
                        Text(
                            text = "${cand.bahr.translit} · ${cand.variant.lab}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (cand.isShatr) "Satu syatar" else "Bait ${baytIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (cand.cost >= 4.0) {
                        SmallBadge("Banyak variasi", tc.warnFg, tc.warnBg)
                    } else {
                        SmallBadge("Cocok", tc.okFg, tc.okBg)
                    }
                    SmallBadge("${cand.salimCount} sālim", MaterialTheme.colorScheme.onSurface, tc.cardElevated)
                    if (cand.zihafCount > 0) SmallBadge("${cand.zihafCount} zihāf", tc.watadFg, tc.watadBg)
                    if (cand.illahCount > 0) SmallBadge("${cand.illahCount} ʿillah", tc.fasilahFg, tc.fasilahBg)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            KufiGoldDivider()
            Spacer(modifier = Modifier.height(12.dp))

            cand.sides.forEachIndexed { sIdx, side ->
                ShatrSection(side = side)
                if (sIdx < cand.sides.lastIndex) {
                    Spacer(modifier = Modifier.height(14.dp))
                    KufiGoldDivider()
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            if (cand.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Pembacaan: ${cand.notes.joinToString("; ")}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            cand.qafiyah?.let { q ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.cardElevated,
                    border = BorderStroke(1.dp, tc.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Qāfiyah", fontWeight = FontWeight.Bold, color = tc.accentBright, style = MaterialTheme.typography.bodyMedium)
                        Text("Rawī: ${q.rawi}", fontFamily = AmiriFamily, fontSize = 17.sp)
                        q.wasl?.let { Text("Waṣl: $it", fontFamily = AmiriFamily, fontSize = 17.sp) }
                        q.rdf?.let { Text("Ridf: $it", fontFamily = AmiriFamily, fontSize = 17.sp) }
                        q.tas?.let { Text("Taʾsīs: ada", style = MaterialTheme.typography.bodyMedium) }
                        Text(q.type, fontFamily = AmiriFamily, fontSize = 17.sp, color = tc.accent)
                    }
                }
            }

            if (result.candidates.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Alternatif wazan:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    result.candidates.forEachIndexed { idx, alt ->
                        if (idx != result.selectedIndex) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tc.cardElevated,
                                border = BorderStroke(1.dp, tc.accentBorder.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSelectAlternative(idx) }
                                    .testTag("alt_${baytIndex}_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(alt.bahr.ar, fontFamily = AmiriFamily, fontSize = 16.sp, color = tc.accentBright)
                                    Text(alt.variant.lab, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom actions & manual Kitabah editor
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onCopyBayt,
                modifier = Modifier.testTag("copy_bayt_$baytIndex")
            ) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp), tint = tc.accent)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Salin Hasil Bait", color = tc.accentBright)
            }

            TextButton(
                onClick = { showManualEdit = !showManualEdit },
                modifier = Modifier.testTag("toggle_manual_kitabah_$baytIndex")
            ) {
                Icon(Icons.Filled.Edit, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Kitābah Manual", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(
                    if (showManualEdit) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = showManualEdit) {
            val initialLines = remember(cand, result.defaultKitabah) {
                cand?.sides?.map { it.kitabahText } ?: result.defaultKitabah
            }
            val editLines = remember(initialLines) {
                mutableStateListOf<String>().apply { addAll(initialLines) }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                editLines.forEachIndexed { lineIdx, textVal ->
                    OutlinedTextField(
                        value = textVal,
                        onValueChange = { editLines[lineIdx] = it },
                        label = { Text("Kitābah syatar ${lineIdx + 1}") },
                        textStyle = TextStyle(
                            fontFamily = AmiriFamily,
                            fontSize = 19.sp,
                            textDirection = TextDirection.Rtl
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Button(
                        onClick = { onReanalyzeManual(editLines.toList()) },
                        colors = ButtonDefaults.buttonColors(containerColor = tc.accent)
                    ) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analisis Ulang")
                    }
                    if (result.fromManualKitabah) {
                        OutlinedButton(onClick = onResetManual) {
                            Text("Kembali ke Teks Asli")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShatrSection(side: ShatrView) {
    val tc = LocalTaqtiColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = side.title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tc.accent,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Summary box: Kitabah, Arabic RTL Ramz (ا ه ا ه), Taf'ilah
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.cardElevated,
            border = BorderStroke(1.dp, tc.subtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RtlSummaryRow(label = "Kitābah", arabicValue = side.kitabahText, fontSize = 20.sp, useKufi = false, valueColor = MaterialTheme.colorScheme.onSurface)
                RtlSummaryRow(label = "Ramz (→←)", arabicValue = side.ramzArabic, fontSize = 18.sp, useKufi = true, valueColor = tc.accentBright)
                RtlSummaryRow(label = "Tafʿīlah", arabicValue = side.tafilahText, fontSize = 19.sp, useKufi = false, valueColor = tc.accent)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Feet Cards laid out Right-to-Left (First foot on the Right, Arud/Darb on the Left)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = when {
                    maxWidth >= 700.dp -> 4
                    maxWidth >= 430.dp -> 2
                    else -> 1
                }
                val rows = side.feet.withIndex().chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { (idx, foot) ->
                                FootCard(
                                    foot = foot,
                                    index = idx,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RtlSummaryRow(
    label: String,
    arabicValue: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    useKufi: Boolean,
    valueColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = arabicValue,
            fontFamily = if (useKufi) NotoKufiFamily else AmiriFamily,
            fontSize = fontSize,
            lineHeight = fontSize * 1.55f,
            color = valueColor,
            style = TextStyle(textDirection = TextDirection.Rtl),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FootCard(
    foot: FootView,
    index: Int,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    val hasIllah = foot.illa
    val hasOps = foot.ops.isNotEmpty()
    val borderColor = when {
        hasIllah -> tc.fasilahFg.copy(alpha = 0.7f)
        hasOps -> tc.watadFg.copy(alpha = 0.7f)
        else -> tc.subtleBorder
    }

    // Switch back to LTR inside card headers while keeping Arabic texts RTL
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = if (tc.isDark) Color(0xFF101216) else Color.White,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    foot.roleLabel?.let { role ->
                        SmallBadge(text = role, fg = tc.accentBright, bg = tc.accent.copy(alpha = 0.16f))
                    }
                }

                Text(
                    text = foot.name,
                    fontFamily = AmiriFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = foot.text,
                    fontFamily = AmiriFamily,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )

                // Arabic RTL Ramz (ا ه ا ه)
                Text(
                    text = foot.ramzArabic,
                    fontFamily = NotoKufiFamily,
                    fontSize = 15.sp,
                    color = tc.accentBright,
                    textAlign = TextAlign.Center,
                    style = TextStyle(textDirection = TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )

                if (hasOps) {
                    Text(
                        text = "Aṣl: ${foot.asl}",
                        fontFamily = AmiriFamily,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Sabab / Watad / Fasilah Component Breakdown
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    foot.comps.forEach { comp ->
                        val (fg, bg) = when (comp.category) {
                            ComponentCategory.SABAB -> tc.sababFg to tc.sababBg
                            ComponentCategory.WATAD -> tc.watadFg to tc.watadBg
                            ComponentCategory.FASILAH -> tc.fasilahFg to tc.fasilahBg
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = bg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = comp.labelIndo,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg
                                    )
                                    Text(
                                        text = comp.ramzArabic,
                                        fontFamily = NotoKufiFamily,
                                        fontSize = 11.sp,
                                        color = fg,
                                        style = TextStyle(textDirection = TextDirection.Rtl)
                                    )
                                }
                                Text(
                                    text = comp.text,
                                    fontFamily = AmiriFamily,
                                    fontSize = 17.sp,
                                    color = fg,
                                    style = TextStyle(textDirection = TextDirection.Rtl)
                                )
                            }
                        }
                    }
                }

                if (foot.ops.isEmpty()) {
                    SmallBadge("Sālim (tanpa perubahan)", tc.okFg, tc.okBg, modifier = Modifier.fillMaxWidth())
                } else {
                    foot.ops.forEach { op ->
                        val isIl = op.kind == "علة"
                        val fg = if (isIl) tc.fasilahFg else tc.watadFg
                        val bg = if (isIl) tc.fasilahBg else tc.watadBg
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SmallBadge("${op.op} · ${if (isIl) "ʿillah" else "zihāf"}", fg, bg)
                            Text(
                                text = op.idDesc,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallBadge(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun LegendDot(label: String, bg: Color, fg: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(bg, RoundedCornerShape(3.dp))
                .border(1.dp, fg.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = fg, fontWeight = FontWeight.Medium)
    }
}

private fun buildBaytCopyText(index: Int, res: BaytAnalysisResult): String {
    val c = res.selectedCandidate ?: return res.lines.joinToString(" * ")
    val head = "${c.bahr.ar} (${c.variant.lab}) | العروض: ${c.arudName ?: "-"} | الضرب: ${c.darbName ?: "-"}"
    val rows = c.sides.joinToString("\n") { s ->
        "Kitābah: ${s.kitabahText}\nRamz (RTL): ${s.ramzArabic}\nTafʿīlah: ${s.tafilahText}"
    }
    return "Bait ${index + 1}\nBahr: $head\n$rows\n"
}

private fun buildCopyAllText(results: List<BaytAnalysisResult>): String =
    results.mapIndexed { idx, r -> buildBaytCopyText(idx, r) }.joinToString("\n")
