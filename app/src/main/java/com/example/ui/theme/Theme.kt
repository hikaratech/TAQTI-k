package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.PalettePreset
import com.example.data.local.ThemeMode

@Immutable
data class TaqtiColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val cardElevated: Color,
    val accent: Color,
    val accentBright: Color,
    val accentMuted: Color,
    val accentBorder: Color,
    val subtleBorder: Color,
    val bottomBarSolid: Color,
    val bottomBarCircle: Color,
    val bottomBarGlow: Color,
    val sababFg: Color,
    val sababBg: Color,
    val watadFg: Color,
    val watadBg: Color,
    val fasilahFg: Color,
    val fasilahBg: Color,
    val okFg: Color,
    val okBg: Color,
    val warnFg: Color,
    val warnBg: Color
)

val LocalTaqtiColors = staticCompositionLocalOf {
    TaqtiColors(
        isDark = true,
        bgTop = ObsidianDeep,
        bgMid = ObsidianMid,
        bgBottom = ObsidianElevated,
        cardBg = ObsidianCard,
        cardElevated = ObsidianSurfaceVariant,
        accent = GoldPrimary,
        accentBright = GoldBright,
        accentMuted = GoldMuted,
        accentBorder = GoldPrimary,
        subtleBorder = Color(0xFF2D303A),
        bottomBarSolid = Color(0xFF14151A),
        bottomBarCircle = GoldPrimary,
        bottomBarGlow = GoldGlow,
        sababFg = SababDarkFg,
        sababBg = SababDarkBg,
        watadFg = WatadDarkFg,
        watadBg = WatadDarkBg,
        fasilahFg = FasilahDarkFg,
        fasilahBg = FasilahDarkBg,
        okFg = OkDarkFg,
        okBg = OkDarkBg,
        warnFg = WarnDarkFg,
        warnBg = WarnDarkBg
    )
}

private val TaqtiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TaqtiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    palettePreset: PalettePreset = PalettePreset.OBSIDIAN_GOLD,
    customAccentArgb: Long = 0xFFD4AF37L,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val useDynamicSystem = palettePreset == PalettePreset.DYNAMIC_SYSTEM &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseAccent = when (palettePreset) {
        PalettePreset.CUSTOM -> Color(customAccentArgb)
        PalettePreset.DYNAMIC_SYSTEM -> {
            if (useDynamicSystem) {
                if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
            } else {
                GoldPrimary
            }
        }
        else -> Color(palettePreset.accentHex)
    }

    val brightAccent = when (palettePreset) {
        PalettePreset.CUSTOM -> lerp(baseAccent, Color.White, 0.35f)
        PalettePreset.DYNAMIC_SYSTEM -> lerp(baseAccent, Color.White, 0.25f)
        else -> Color(palettePreset.accentLightHex)
    }

    val effectiveAccent = if (isDark) baseAccent else lerp(baseAccent, Color.Black, 0.22f)
    val mutedAccent = if (isDark) lerp(baseAccent, Color.Black, 0.35f) else lerp(baseAccent, Color.White, 0.25f)

    val colorScheme = if (useDynamicSystem) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (isDark) {
        darkColorScheme(
            primary = effectiveAccent,
            onPrimary = Color(0xFF101014),
            primaryContainer = lerp(ObsidianElevated, effectiveAccent, 0.18f),
            onPrimaryContainer = brightAccent,
            secondary = brightAccent,
            onSecondary = Color(0xFF101014),
            secondaryContainer = ObsidianSurfaceVariant,
            onSecondaryContainer = Color(0xFFEAECEF),
            tertiary = WatadDarkFg,
            background = ObsidianDeep,
            onBackground = Color(0xFFF2F3F5),
            surface = ObsidianMid,
            onSurface = Color(0xFFF2F3F5),
            surfaceVariant = ObsidianSurfaceVariant,
            onSurfaceVariant = Color(0xFFA6AAB6),
            outline = Color(0xFF343844),
            outlineVariant = Color(0xFF252832),
            error = WarnDarkFg,
            onError = Color(0xFF1E0B05)
        )
    } else {
        lightColorScheme(
            primary = effectiveAccent,
            onPrimary = Color.White,
            primaryContainer = lerp(IvoryElevated, effectiveAccent, 0.14f),
            onPrimaryContainer = InkCharcoal,
            secondary = GoldLightModeBright,
            onSecondary = Color.White,
            secondaryContainer = IvorySurfaceVariant,
            onSecondaryContainer = InkCharcoal,
            tertiary = WatadLightFg,
            background = IvoryDeep,
            onBackground = InkCharcoal,
            surface = IvoryElevated,
            onSurface = InkCharcoal,
            surfaceVariant = IvorySurfaceVariant,
            onSurfaceVariant = InkMuted,
            outline = Color(0xFFC9C3B4),
            outlineVariant = Color(0xFFE0DACB),
            error = WarnLightFg,
            onError = Color.White
        )
    }

    val taqtiColors = if (isDark) {
        val tintTop = if (palettePreset == PalettePreset.OBSIDIAN_GOLD) ObsidianDeep else lerp(ObsidianDeep, effectiveAccent, 0.04f)
        val tintMid = if (palettePreset == PalettePreset.OBSIDIAN_GOLD) ObsidianMid else lerp(ObsidianMid, effectiveAccent, 0.05f)
        val tintBot = if (palettePreset == PalettePreset.OBSIDIAN_GOLD) ObsidianElevated else lerp(ObsidianElevated, effectiveAccent, 0.06f)
        TaqtiColors(
            isDark = true,
            bgTop = tintTop,
            bgMid = tintMid,
            bgBottom = tintBot,
            cardBg = ObsidianCard,
            cardElevated = ObsidianSurfaceVariant,
            accent = effectiveAccent,
            accentBright = brightAccent,
            accentMuted = mutedAccent,
            accentBorder = effectiveAccent.copy(alpha = 0.72f),
            subtleBorder = Color(0xFF2C303A),
            bottomBarSolid = Color(0xFF15171D),
            bottomBarCircle = effectiveAccent,
            bottomBarGlow = effectiveAccent.copy(alpha = 0.48f),
            sababFg = SababDarkFg,
            sababBg = SababDarkBg,
            watadFg = WatadDarkFg,
            watadBg = WatadDarkBg,
            fasilahFg = FasilahDarkFg,
            fasilahBg = FasilahDarkBg,
            okFg = OkDarkFg,
            okBg = OkDarkBg,
            warnFg = WarnDarkFg,
            warnBg = WarnDarkBg
        )
    } else {
        val tintTop = if (palettePreset == PalettePreset.OBSIDIAN_GOLD) IvoryDeep else lerp(IvoryDeep, effectiveAccent, 0.04f)
        val tintMid = if (palettePreset == PalettePreset.OBSIDIAN_GOLD) IvoryMid else lerp(IvoryMid, effectiveAccent, 0.05f)
        TaqtiColors(
            isDark = false,
            bgTop = tintTop,
            bgMid = tintMid,
            bgBottom = IvoryElevated,
            cardBg = IvoryCard,
            cardElevated = IvorySurfaceVariant,
            accent = effectiveAccent,
            accentBright = GoldLightModeBright,
            accentMuted = mutedAccent,
            accentBorder = effectiveAccent.copy(alpha = 0.78f),
            subtleBorder = Color(0xFFD5CFC0),
            bottomBarSolid = Color(0xFFFFFFFF),
            bottomBarCircle = effectiveAccent,
            bottomBarGlow = effectiveAccent.copy(alpha = 0.42f),
            sababFg = SababLightFg,
            sababBg = SababLightBg,
            watadFg = WatadLightFg,
            watadBg = WatadLightBg,
            fasilahFg = FasilahLightFg,
            fasilahBg = FasilahLightBg,
            okFg = OkLightFg,
            okBg = OkLightBg,
            warnFg = WarnLightFg,
            warnBg = WarnLightBg
        )
    }

    CompositionLocalProvider(LocalTaqtiColors provides taqtiColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TaqtiTypography,
            shapes = TaqtiShapes,
            content = content
        )
    }
}
