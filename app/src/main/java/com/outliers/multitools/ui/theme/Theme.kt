package com.outliers.multitools.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class EraPalette(
    val themeIndex: Int,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val muted: Color,
    val rule: Color,
    val hardShadow: Color,
    val vermilion: Color,
    val brass: Color,
    val onAccent: Color,
    val isLight: Boolean
)

/** 0: Initial Dark Theme — Toman Sumi Carbon & Vermilion */
val SumiDarkPalette = EraPalette(
    themeIndex = 0,
    bg = Color(0xFF090909),
    surface = Color(0xFF121212),
    surfaceAlt = Color(0xFF1A1918),
    ink = Color(0xFFF2EFE9),
    muted = Color(0xFF858075),
    rule = Color(0xFF2C2A27),
    hardShadow = Color(0xFF000000),
    vermilion = Color(0xFFD91E2A),
    brass = Color(0xFFC9A24B),
    onAccent = Color(0xFFFFF8F6),
    isLight = false
)

/** 1: Light Theme — Shibuya Manga Print Paper & Deep Ink */
val MangaLightPalette = EraPalette(
    themeIndex = 1,
    bg = Color(0xFFECE8DE),
    surface = Color(0xFFF7F4EC),
    surfaceAlt = Color(0xFFE2DDD1),
    ink = Color(0xFF0E0E0E),
    muted = Color(0xFF5E5A52),
    rule = Color(0xFF141414),
    hardShadow = Color(0xFF141414),
    vermilion = Color(0xFFC81924),
    brass = Color(0xFF8F6819),
    onAccent = Color(0xFFFDFBF7),
    isLight = true
)

/** 2: Tenjiku Theme — Yokohama Royal Burgundy & Imperial Gold */
val TenjikuCrimsonPalette = EraPalette(
    themeIndex = 2,
    bg = Color(0xFF12070B),
    surface = Color(0xFF1C0D13),
    surfaceAlt = Color(0xFF27121B),
    ink = Color(0xFFF9EEF2),
    muted = Color(0xFFA67F8D),
    rule = Color(0xFF421E2C),
    hardShadow = Color(0xFF060203),
    vermilion = Color(0xFFF43F5E),
    brass = Color(0xFFEAB308),
    onAccent = Color(0xFFFFF8FA),
    isLight = false
)

/** 3: Bonten Theme — Midnight Tokyo Slate & Tattoo Jade */
val BontenMidnightPalette = EraPalette(
    themeIndex = 3,
    bg = Color(0xFF071018),
    surface = Color(0xFF0E1B26),
    surfaceAlt = Color(0xFF152636),
    ink = Color(0xFFEAF4FA),
    muted = Color(0xFF7B96AD),
    rule = Color(0xFF21384C),
    hardShadow = Color(0xFF02060A),
    vermilion = Color(0xFF14B8A6),
    brass = Color(0xFF38BDF8),
    onAccent = Color(0xFF041312),
    isLight = false
)

val AllEraPalettes: List<EraPalette> = listOf(
    SumiDarkPalette,
    MangaLightPalette,
    TenjikuCrimsonPalette,
    BontenMidnightPalette
)

val LocalEraPalette = staticCompositionLocalOf { SumiDarkPalette }

fun chamferShape(cutPx: Float): Shape = GenericShape { size, _ ->
    val c = cutPx.coerceAtMost(size.minDimension * 0.35f)
    moveTo(0f, 0f)
    lineTo(size.width - c, 0f)
    lineTo(size.width, c)
    lineTo(size.width, size.height)
    lineTo(c, size.height)
    lineTo(0f, size.height - c)
    close()
}

@Composable
fun rememberChamferShape(cut: Dp = 12.dp): Shape {
    val density = LocalDensity.current
    return remember(cut, density) {
        chamferShape(with(density) { cut.toPx() })
    }
}

fun buildChamferPath(width: Float, height: Float, cut: Float, dx: Float = 0f, dy: Float = 0f): Path {
    val c = cut.coerceAtMost(minOf(width, height) * 0.35f)
    return Path().apply {
        moveTo(dx, dy)
        lineTo(dx + width - c, dy)
        lineTo(dx + width, dy + c)
        lineTo(dx + width, dy + height)
        lineTo(dx + c, dy + height)
        lineTo(dx, dy + height - c)
        close()
    }
}

/**
 * Brutalist Manga Panel surface:
 * Crisp diagonal chamfer + solid non-blurred offset block + razor 1.25dp rule + subtle corner screentone.
 */
fun Modifier.mangaPanel(
    fillColor: Color,
    borderColor: Color,
    shadowColor: Color,
    accentCorner: Color? = null,
    cutDp: Dp = 12.dp,
    shadowOffsetDp: Dp = 3.dp,
    halftone: Boolean = false
): Modifier = this.drawBehind {
    val cut = cutDp.toPx()
    val sh = shadowOffsetDp.toPx()

    if (sh > 0f) {
        val shadowPath = buildChamferPath(size.width, size.height, cut, sh, sh)
        drawPath(shadowPath, color = shadowColor)
    }

    val mainPath = buildChamferPath(size.width, size.height, cut, 0f, 0f)
    drawPath(mainPath, color = fillColor)

    if (halftone) {
        val step = 7.dp.toPx()
        val dotR = 0.9.dp.toPx()
        val startX = (size.width - 56.dp.toPx()).coerceAtLeast(0f)
        val endY = 48.dp.toPx().coerceAtMost(size.height)
        var x = startX
        while (x < size.width - cut * 0.5f) {
            var y = 6.dp.toPx()
            while (y < endY) {
                drawCircle(
                    color = borderColor.copy(alpha = 0.45f),
                    radius = dotR,
                    center = Offset(x, y)
                )
                y += step
            }
            x += step
        }
    }

    if (accentCorner != null) {
        val slash = Path().apply {
            moveTo(size.width - cut - 5.dp.toPx(), 0f)
            lineTo(size.width - cut, 0f)
            lineTo(size.width, cut)
            lineTo(size.width, cut + 5.dp.toPx())
            close()
        }
        drawPath(slash, color = accentCorner)
    }

    drawPath(
        path = mainPath,
        color = borderColor,
        style = Stroke(width = 1.35.dp.toPx())
    )
}

/**
 * Tactile spring depression button/card: physically shifts into its hard shadow when pressed.
 */
fun Modifier.tactileMangaClick(
    fillColor: Color,
    borderColor: Color,
    shadowColor: Color,
    accentCorner: Color? = null,
    cutDp: Dp = 11.dp,
    maxOffset: Dp = 3.dp,
    halftone: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val shift by animateDpAsState(
        targetValue = if (isPressed && enabled) maxOffset else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "tactileShift"
    )

    val remainingShadow = (maxOffset - shift).coerceAtLeast(0.dp)

    this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val px = shift.roundToPx()
            layout(placeable.width, placeable.height) {
                placeable.placeRelative(px, px)
            }
        }
        .mangaPanel(
            fillColor = fillColor,
            borderColor = borderColor,
            shadowColor = shadowColor,
            accentCorner = accentCorner,
            cutDp = cutDp,
            shadowOffsetDp = remainingShadow,
            halftone = halftone
        )
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

@Composable
fun MultiToolsTheme(
    themeIndex: Int,
    content: @Composable () -> Unit
) {
    val safeIndex = themeIndex.mod(AllEraPalettes.size)
    val target = AllEraPalettes[safeIndex]
    val animSpec = tween<Color>(durationMillis = 320)

    val bg by animateColorAsState(target.bg, animSpec, label = "bg")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val surfaceAlt by animateColorAsState(target.surfaceAlt, animSpec, label = "surfaceAlt")
    val ink by animateColorAsState(target.ink, animSpec, label = "ink")
    val muted by animateColorAsState(target.muted, animSpec, label = "muted")
    val rule by animateColorAsState(target.rule, animSpec, label = "rule")
    val hardShadow by animateColorAsState(target.hardShadow, animSpec, label = "shadow")
    val vermilion by animateColorAsState(target.vermilion, animSpec, label = "vermilion")
    val brass by animateColorAsState(target.brass, animSpec, label = "brass")
    val onAccent by animateColorAsState(target.onAccent, animSpec, label = "onAccent")

    val animatedPalette = EraPalette(
        themeIndex = target.themeIndex,
        bg = bg,
        surface = surface,
        surfaceAlt = surfaceAlt,
        ink = ink,
        muted = muted,
        rule = rule,
        hardShadow = hardShadow,
        vermilion = vermilion,
        brass = brass,
        onAccent = onAccent,
        isLight = target.isLight
    )

    val colorScheme = if (target.isLight) {
        lightColorScheme(
            background = bg,
            surface = surface,
            primary = vermilion,
            secondary = brass,
            onBackground = ink,
            onSurface = ink
        )
    } else {
        darkColorScheme(
            background = bg,
            surface = surface,
            primary = vermilion,
            secondary = brass,
            onBackground = ink,
            onSurface = ink
        )
    }

    CompositionLocalProvider(LocalEraPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
