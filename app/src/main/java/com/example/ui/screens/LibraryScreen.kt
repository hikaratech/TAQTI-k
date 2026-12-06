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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arud.ArudTables
import com.example.arud.toArabicRamz
import com.example.ui.components.KufiCard
import com.example.ui.components.KufiGoldDivider
import com.example.ui.components.ResponsiveContentContainer
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.LocalTaqtiColors
import com.example.ui.theme.NotoKufiFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    onTryPreset: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val sections = listOf("16 Bahr", "Unsur (ا ه)", "Zihāf & ʿIllah", "Kitābah")

    ResponsiveContentContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "library_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pustaka Ilmu ʿArūḍ",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tc.accentBright
                    )
                    Text(
                        text = "Rujukan ringkas 16 Bahr, unsur tafʿīlah dengan ramz ا ه ا ه, daftar zihāf & ʿillah, serta kaidah kitābah ʿarūḍiyyah.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sections.forEachIndexed { idx, title ->
                            FilterChip(
                                selected = sectionIndex == idx,
                                onClick = { sectionIndex = idx },
                                label = { Text(title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tc.accent.copy(alpha = 0.22f),
                                    selectedLabelColor = tc.accentBright
                                ),
                                modifier = Modifier.testTag("library_tab_$idx")
                            )
                        }
                    }
                }
            }

            when (sectionIndex) {
                0 -> {
                    items(ArudTables.BAHRS.withIndex().toList(), key = { it.value.id }) { (idx, bahr) ->
                        val baseVariant = bahr.variants.first()
                        val tafString = baseVariant.feet.joinToString("  ") {
                            ArudTables.BASE_FEET[it]?.first ?: it
                        }
                        val preset = ArudTables.PRESETS.getOrNull(idx)
                        KufiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = bahr.ar,
                                        fontFamily = NotoKufiFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tc.accentBright
                                    )
                                    Text(
                                        text = bahr.translit,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                if (preset != null) {
                                    TextButton(
                                        onClick = { onTryPreset(idx) },
                                        modifier = Modifier.testTag("try_bahr_${bahr.id}")
                                    ) {
                                        Text("Uji Bait", color = tc.accentBright, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tafString,
                                fontFamily = AmiriFamily,
                                fontSize = 20.sp,
                                color = tc.accent,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Variasi: ${bahr.variants.joinToString(", ") { it.lab }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                1 -> {
                    item(key = "unsur_card") {
                        val unsurList = listOf(
                            Triple("Sabab Khafīf (سبب خفيف)", "ا ه", "Dua huruf: berharakat lalu sukun. Contoh: لُنْ / مَنْ."),
                            Triple("Sabab Thaqīl (سبب ثقيل)", "ا ا", "Dua huruf berharakat berturut-turut. Contoh: مُتَ (dalam مُتَفَاْعِلُنْ)."),
                            Triple("Watad Majmūʿ (وتد مجموع)", "ا ا ه", "Tiga huruf: dua berharakat lalu satu sukun. Contoh: فَعُوْ / عِلُنْ."),
                            Triple("Watad Mafrūq (وتد مفروق)", "ا ه ا", "Tiga huruf: berharakat, sukun, berharakat. Contoh: لَاْتُ / فَاْعِ."),
                            Triple("Fāṣilah Ṣughrā (فاصلة صغرى)", "ا ا ا ه", "Empat huruf: tiga berharakat lalu satu sukun. Contoh: مُتَفَاْ / عَلَتُنْ."),
                            Triple("Fāṣilah Kubrā (فاصلة كبرى)", "ا ا ا ا ه", "Lima huruf: empat berharakat lalu satu sukun. Contoh: فَعِلَتُنْ.")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            KufiCard(highlighted = true) {
                                Text(
                                    text = "Sistem Ramz Bahasa Arab (ا ه ا ه)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tc.accentBright
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Dalam aplikasi TAQTI', penulisan ramz menggunakan huruf Arab dan dibaca dari kanan ke kiri (RTL) agar selaras langsung di bawah huruf hijaiyah:",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SmallBadge("ا = Huruf Hidup (Mutaḥarrik)", tc.okFg, tc.okBg)
                                    SmallBadge("ه = Huruf Mati / Mad (Sākin)", tc.sababFg, tc.sababBg)
                                }
                            }
                            unsurList.forEach { (title, ramz, desc) ->
                                KufiCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(title, style = MaterialTheme.typography.titleMedium, color = tc.accentBright)
                                        Text(
                                            text = ramz,
                                            fontFamily = NotoKufiFamily,
                                            fontSize = 18.sp,
                                            color = tc.accent,
                                            style = TextStyle(textDirection = TextDirection.Rtl)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(desc, style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            KufiCard {
                                Text(
                                    text = "8 Tafʿīlah Dasar (Aṣl)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tc.accentBright
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                ArudTables.BASE_FEET.forEach { (key, pair) ->
                                    val compiled = ArudTables.buildForm(key, emptyList())
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = compiled?.bits?.toArabicRamz(true) ?: "",
                                            fontFamily = NotoKufiFamily,
                                            fontSize = 15.sp,
                                            color = tc.accent,
                                            style = TextStyle(textDirection = TextDirection.Rtl)
                                        )
                                        Text(
                                            text = pair.first,
                                            fontFamily = AmiriFamily,
                                            fontSize = 20.sp,
                                            style = TextStyle(textDirection = TextDirection.Rtl)
                                        )
                                    }
                                    KufiGoldDivider()
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val ops = ArudTables.OP_META.values.toList()
                    items(ops, key = { it.op }) { meta ->
                        val isIl = meta.kind == "علة"
                        val fg = if (isIl) tc.fasilahFg else tc.watadFg
                        val bg = if (isIl) tc.fasilahBg else tc.watadBg
                        KufiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = meta.op,
                                        fontFamily = NotoKufiFamily,
                                        fontSize = 19.sp,
                                        color = tc.accentBright
                                    )
                                    Text(
                                        text = "(${meta.pt})",
                                        fontFamily = AmiriFamily,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SmallBadge(
                                    text = if (isIl) "ʿIllah · ${meta.sub}" else "Zihāf · ${meta.sub}",
                                    fg = fg,
                                    bg = bg
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(meta.idDesc, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Contoh dasar: ${meta.base}",
                                fontFamily = AmiriFamily,
                                fontSize = 17.sp,
                                color = tc.accent
                            )
                        }
                    }
                }

                else -> {
                    item(key = "kitabah_rules") {
                        val rules = listOf(
                            "1. Prinsip Utama" to "Kullu mā yunṭaqu yuktab, wa kullu mā lā yunṭaqu lā yuktab — apa yang diucapkan ditulis, dan yang tidak diucapkan dibuang.",
                            "2. Huruf Bertasydid (ّ)" to "Dipecah menjadi dua huruf: huruf pertama sukun dan huruf kedua berharakat. Contoh: رَبَّ -> رَبْبَ.",
                            "3. Tanwīn (ً ٌ ٍ)" to "Ditulis sebagai nūn sākinah (نْ) di akhir kata. Contoh: عِلْمٌ -> عِلْمُنْ.",
                            "4. Alif Lām Syamsiyyah" to "Lām dibuang dan huruf syamsiyyah sesudahnya dipecah dua (sukun lalu berharakat). Contoh: الشَّمْسُ -> أَشْشَمْسُ.",
                            "5. Hamzah Waṣl" to "Jika berada di tengah bacaan (disambung dengan kata sebelumnya), hamzah waṣl dibuang.",
                            "6. Huruf Mad & Ṣilah Hāʾ Dhamīr" to "Harakat panjang ditulis dengan huruf mad sukun (اْ، وْ، يْ), dan hāʾ dhamīr (هُ/هِ) di antara dua huruf hidup dipanjangkan dengan وْ atau يْ."
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rules.forEach { (title, body) ->
                                KufiCard {
                                    Text(title, style = MaterialTheme.typography.titleMedium, color = tc.accentBright)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
