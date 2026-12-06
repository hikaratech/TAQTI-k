package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.theme.LocalTaqtiColors

/**
 * Modern minimalist Kufi Murabba' monogram combining letters ت، ا، ه
 * with black-to-gray gradient fill and gold gradient border edges.
 */
@Composable
fun TaqtiLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val tc = LocalTaqtiColors.current
    val goldBrush = remember(tc.accent, tc.accentBright, tc.accentMuted) {
        Brush.linearGradient(
            colors = listOf(tc.accentBright, tc.accent, tc.accentMuted)
        )
    }
    val stoneBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF3A3D45), Color(0xFF1A1C21), Color(0xFF0A0B0D))
        )
    }
    val frameBgBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF24262C), Color(0xFF101114), Color(0xFF060608))
        )
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.05f
        val innerW = w - pad * 2f

        // Outer Obsidian square with gold gradient border
        drawRoundRect(
            brush = frameBgBrush,
            topLeft = Offset(pad, pad),
            size = Size(innerW, innerW),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        drawRoundRect(
            brush = goldBrush,
            topLeft = Offset(pad, pad),
            size = Size(innerW, innerW),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = Stroke(width = w * 0.045f)
        )

        val strokeW = w * 0.026f
        val unit = w / 100f

        // Letter ت (Right side)
        val taPath = Path().apply {
            moveTo(69f * unit, 44f * unit)
            lineTo(78f * unit, 44f * unit)
            lineTo(78f * unit, 70f * unit)
            lineTo(54f * unit, 70f * unit)
            lineTo(54f * unit, 44f * unit)
            lineTo(62f * unit, 44f * unit)
            lineTo(62f * unit, 62f * unit)
            lineTo(69f * unit, 62f * unit)
            close()
        }
        drawPath(taPath, brush = stoneBrush)
        drawPath(taPath, brush = goldBrush, style = Stroke(width = strokeW, join = StrokeJoin.Miter))

        // Dots for ت
        val dotSize = Size(6.5f * unit, 6.5f * unit)
        val dot1 = Offset(58f * unit, 32f * unit)
        val dot2 = Offset(68f * unit, 32f * unit)
        drawRect(brush = stoneBrush, topLeft = dot1, size = dotSize)
        drawRect(brush = goldBrush, topLeft = dot1, size = dotSize, style = Stroke(width = strokeW * 0.85f))
        drawRect(brush = stoneBrush, topLeft = dot2, size = dotSize)
        drawRect(brush = goldBrush, topLeft = dot2, size = dotSize, style = Stroke(width = strokeW * 0.85f))

        // Letter ا (Center tall Kufi pillar)
        val alifTopLeft = Offset(42.5f * unit, 23f * unit)
        val alifSize = Size(7.5f * unit, 47f * unit)
        drawRect(brush = stoneBrush, topLeft = alifTopLeft, size = alifSize)
        drawRect(brush = goldBrush, topLeft = alifTopLeft, size = alifSize, style = Stroke(width = strokeW))

        // Letter ه (Left square Kufi loop)
        val haOuter = Path().apply {
            moveTo(21f * unit, 42f * unit)
            lineTo(37.5f * unit, 42f * unit)
            lineTo(37.5f * unit, 70f * unit)
            lineTo(21f * unit, 70f * unit)
            close()
        }
        val haHole = Offset(26.5f * unit, 49f * unit)
        val haHoleSize = Size(5.5f * unit, 13.5f * unit)
        drawPath(haOuter, brush = stoneBrush)
        drawPath(haOuter, brush = goldBrush, style = Stroke(width = strokeW, join = StrokeJoin.Miter))
        drawRect(brush = frameBgBrush, topLeft = haHole, size = haHoleSize)
        drawRect(brush = goldBrush, topLeft = haHole, size = haHoleSize, style = Stroke(width = strokeW * 0.75f))

        // Gold Kufi baseline bar
        drawRect(
            brush = goldBrush,
            topLeft = Offset(21f * unit, 77f * unit),
            size = Size(57f * unit, 3.6f * unit)
        )
    }
}

@Composable
fun KufiScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tc = LocalTaqtiColors.current
    val bgBrush = remember(tc.bgTop, tc.bgMid, tc.bgBottom) {
        Brush.verticalGradient(
            colors = listOf(tc.bgTop, tc.bgMid, tc.bgBottom)
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawBehind {
                drawMinimalistKufiAccents(tc.accent.copy(alpha = if (tc.isDark) 0.08f else 0.10f))
            }
    ) {
        content()
    }
}

private fun DrawScope.drawMinimalistKufiAccents(lineColor: Color) {
    val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Square)
    val len = 34.dp.toPx()
    val inset = 14.dp.toPx()
    val step = 10.dp.toPx()

    // Top-right Kufi Murabba' stepped corner motif
    val tr = Path().apply {
        moveTo(size.width - inset - len, inset)
        lineTo(size.width - inset, inset)
        lineTo(size.width - inset, inset + len)
        moveTo(size.width - inset - len * 0.65f, inset + step)
        lineTo(size.width - inset - step, inset + step)
        lineTo(size.width - inset - step, inset + len * 0.65f)
    }
    drawPath(tr, color = lineColor, style = stroke)

    // Top-left mirror motif
    val tl = Path().apply {
        moveTo(inset + len, inset)
        lineTo(inset, inset)
        lineTo(inset, inset + len)
        moveTo(inset + len * 0.65f, inset + step)
        lineTo(inset + step, inset + step)
        lineTo(inset + step, inset + len * 0.65f)
    }
    drawPath(tl, color = lineColor, style = stroke)
}

@Composable
fun KufiCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tc = LocalTaqtiColors.current
    val borderBrush = Brush.linearGradient(
        colors = if (highlighted) {
            listOf(tc.accentBright, tc.accent, tc.accentMuted)
        } else {
            listOf(tc.accentBorder.copy(alpha = 0.45f), tc.subtleBorder, tc.accentBorder.copy(alpha = 0.35f))
        }
    )
    val cardGradient = remember(tc.cardBg, tc.cardElevated, tc.isDark) {
        Brush.linearGradient(
            colors = if (tc.isDark) {
                listOf(tc.cardElevated.copy(alpha = 0.72f), tc.cardBg)
            } else {
                listOf(Color.White, tc.cardBg)
            }
        )
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .border(
                width = if (highlighted) 1.4.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            ),
        shape = shape,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(cardGradient)
                .drawBehind {
                    // Subtle Kufi corner tick marks
                    val tick = 10.dp.toPx()
                    val pad = 8.dp.toPx()
                    val c = tc.accent.copy(alpha = if (highlighted) 0.45f else 0.22f)
                    val sw = 1.dp.toPx()
                    drawLine(c, Offset(pad, pad), Offset(pad + tick, pad), strokeWidth = sw)
                    drawLine(c, Offset(pad, pad), Offset(pad, pad + tick), strokeWidth = sw)
                    drawLine(c, Offset(size.width - pad - tick, size.height - pad), Offset(size.width - pad, size.height - pad), strokeWidth = sw)
                    drawLine(c, Offset(size.width - pad, size.height - pad - tick), Offset(size.width - pad, size.height - pad), strokeWidth = sw)
                }
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun KufiGoldDivider(modifier: Modifier = Modifier) {
    val tc = LocalTaqtiColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        tc.accent.copy(alpha = 0.6f),
                        tc.accentBright.copy(alpha = 0.85f),
                        tc.accent.copy(alpha = 0.6f),
                        Color.Transparent
                    )
                )
            )
    )
}

/**
 * iOS-style solid bottom tab bar (no glassmorphism for lightweight rendering)
 * featuring a solid circular indicator on the active tab with a soft radial light glow behind the circle.
 */
@Composable
fun IosSolidBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            tc.subtleBorder,
                            tc.accent.copy(alpha = 0.55f),
                            tc.subtleBorder
                        )
                    )
                ),
                shape = shape
            ),
        shape = shape,
        color = tc.bottomBarSolid,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tabScale"
                )
                val circleSize by animateDpAsState(
                    targetValue = if (isSelected) 42.dp else 36.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "circleSize"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (tc.isDark) Color(0xFF101114) else Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "iconTint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) tc.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "labelColor"
                )
                val icon = when (tab) {
                    AppTab.ANALYZER -> if (isSelected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                    AppTab.HISTORY -> if (isSelected) Icons.Filled.History else Icons.Outlined.History
                    AppTab.LIBRARY -> if (isSelected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
                    AppTab.SETTINGS -> if (isSelected) Icons.Filled.Settings else Icons.Outlined.Settings
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = tc.accent),
                            role = Role.Tab,
                            onClick = { onSelectTab(tab) }
                        )
                        .testTag("tab_${tab.name.lowercase()}")
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .scale(scale),
                        contentAlignment = Alignment.Center
                    ) {
                        // Radial light behind the solid circle indicator
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                tc.bottomBarGlow,
                                                tc.bottomBarGlow.copy(alpha = 0.16f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )
                        }
                        // Solid circular indicator for selected tab
                        Box(
                            modifier = Modifier
                                .size(circleSize)
                                .clip(CircleShape)
                                .background(
                                    color = if (isSelected) tc.bottomBarCircle else Color.Transparent,
                                    shape = CircleShape
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = tc.accentBright.copy(alpha = 0.7f),
                                            shape = CircleShape
                                        )
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun TaqtiNavigationRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTaqtiColors.current
    NavigationRail(
        modifier = modifier.border(BorderStroke(1.dp, tc.subtleBorder)),
        containerColor = tc.bottomBarSolid,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                TaqtiLogo(size = 42.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "TAQTI'",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        AppTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val icon = when (tab) {
                AppTab.ANALYZER -> if (isSelected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                AppTab.HISTORY -> if (isSelected) Icons.Filled.History else Icons.Outlined.History
                AppTab.LIBRARY -> if (isSelected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
                AppTab.SETTINGS -> if (isSelected) Icons.Filled.Settings else Icons.Outlined.Settings
            }
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(tc.bottomBarGlow, Color.Transparent)
                                        ),
                                        CircleShape
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(tc.bottomBarCircle, CircleShape)
                            )
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) {
                                if (tc.isDark) Color(0xFF101114) else Color.White
                            } else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedTextColor = tc.accent
                ),
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
fun ResponsiveContentContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()) {
            content()
        }
    }
}
