package com.outliers.multitools.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.outliers.multitools.R
import com.outliers.multitools.ui.theme.AllEraPalettes
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.mangaPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * 1. Crisp 0.9s Split-Blade Manga Ignition Curtain on App Launch
 */
@Composable
fun IgnitionSplashOverlay(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(true) }
    val splitProgress = remember { Animatable(0f) }
    val crestScale = remember { Animatable(0.78f) }

    LaunchedEffect(Unit) {
        crestScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
        )
        delay(320)
        splitProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
        )
        visible = false
        onFinished()
    }

    AnimatedVisibility(visible = visible, exit = fadeOut(tween(120))) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = splitProgress.value
                val shift = size.height * 0.62f * p

                // Upper diagonal ink shutter
                val topBlade = Path().apply {
                    moveTo(0f, -shift)
                    lineTo(size.width, -shift)
                    lineTo(size.width, size.height * 0.54f - shift)
                    lineTo(0f, size.height * 0.46f - shift)
                    close()
                }
                drawPath(topBlade, Color(0xFF080808))

                // Lower diagonal ink shutter
                val bottomBlade = Path().apply {
                    moveTo(0f, size.height * 0.46f + shift)
                    lineTo(size.width, size.height * 0.54f + shift)
                    lineTo(size.width, size.height + shift)
                    lineTo(0f, size.height + shift)
                    close()
                }
                drawPath(bottomBlade, Color(0xFF0A0A0A))

                // Vermilion slash seam
                if (p < 0.85f) {
                    drawLine(
                        color = Color(0xFFD91E2A).copy(alpha = 1f - p),
                        start = Offset(0f, size.height * 0.46f),
                        end = Offset(size.width, size.height * 0.54f),
                        strokeWidth = 3.dp.toPx()
                    )
                }
            }

            if (splitProgress.value < 0.45f) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .scale(crestScale.value),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.brand_crest),
                        contentDescription = null,
                        modifier = Modifier.size(88.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "MULTI TOOLS",
                        color = Color(0xFFF2EFE9),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 5.sp
                    )
                }
            }
        }
    }
}

/**
 * 2. Circular Clockwork Iris Wipe when cycling themes (0 -> 1 -> 2 -> 3)
 */
@Composable
fun TimeLeapIrisOverlay(
    triggerCount: Int,
    themeIndex: Int
) {
    if (triggerCount == 0) return

    val targetPalette = AllEraPalettes[themeIndex.mod(AllEraPalettes.size)]
    val progress = remember(triggerCount) { Animatable(0f) }
    LaunchedEffect(triggerCount) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
    }

    if (progress.value < 1f) {
        val ringColor = if (targetPalette.isLight) Color(0xFF111111) else targetPalette.brass
        val accent = targetPalette.vermilion

        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            val maxR = maxOf(size.width, size.height) * 0.85f
            val r = maxR * p
            val alpha = (1f - p).coerceIn(0f, 1f)
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = ringColor.copy(alpha = alpha * 0.55f),
                radius = r,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = accent.copy(alpha = alpha * 0.8f),
                radius = r * 0.72f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 12 rotating clockwork ticks
            val spinDeg = if (triggerCount % 2 == 0) p * 240f else -p * 240f
            rotate(degrees = spinDeg, pivot = center) {
                val dialR = 68.dp.toPx() * (0.6f + p * 0.6f)
                for (i in 0 until 12) {
                    val rad = Math.toRadians((i * 30).toDouble())
                    val inner = dialR * 0.82f
                    drawLine(
                        color = ringColor.copy(alpha = alpha),
                        start = Offset(
                            center.x + (cos(rad) * inner).toFloat(),
                            center.y + (sin(rad) * inner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(rad) * dialR).toFloat(),
                            center.y + (sin(rad) * dialR).toFloat()
                        ),
                        strokeWidth = if (i % 3 == 0) 3.dp.toPx() else 1.5.dp.toPx()
                    )
                }
            }
        }
    }
}

/**
 * 3. Scroll-Coupled & Tap-Reactive CB250T Mechanical Tachometer Strip (Minimalist, Zero Bloat)
 */
@Composable
fun KineticTachometerStrip(
    scrollEnergy: Float,
    divisionKanji: String,
    divisionIndexLabel: String,
    toolCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalEraPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val manualBoost = remember { Animatable(0f) }

    val needleTarget = (0.24f + (scrollEnergy * 0.65f) + manualBoost.value).coerceIn(0.18f, 0.98f)
    val smoothNeedle by animateFloatAsState(
        targetValue = needleTarget,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "rpmNeedle"
    )

    val inf = rememberInfiniteTransition(label = "speedlines")
    val slashPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slashPhase"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .mangaPanel(
                fillColor = palette.surface,
                borderColor = palette.rule,
                shadowColor = palette.hardShadow,
                accentCorner = palette.vermilion,
                cutDp = 12.dp,
                shadowOffsetDp = 3.dp
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    manualBoost.snapTo(0.68f)
                    manualBoost.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 180f))
                }
            }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Rotary Dial Gauge Canvas
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val strokeW = 3.2.dp.toPx()
                val arcPadding = 4.dp.toPx()
                val arcSize = Size(size.width - arcPadding * 2, size.height - arcPadding * 2)

                drawArc(
                    color = palette.rule,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(arcPadding, arcPadding),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = palette.vermilion,
                    startAngle = 330f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(arcPadding, arcPadding),
                    size = arcSize,
                    style = Stroke(width = strokeW + 1.dp.toPx(), cap = StrokeCap.Butt)
                )

                val angleDeg = 140f + smoothNeedle * 260f
                val rad = Math.toRadians(angleDeg.toDouble())
                val center = Offset(size.width / 2f, size.height / 2f)
                val needleLen = size.minDimension * 0.37f

                drawLine(
                    color = if (smoothNeedle > 0.72f) palette.vermilion else palette.brass,
                    start = center,
                    end = Offset(
                        center.x + (cos(rad) * needleLen).toFloat(),
                        center.y + (sin(rad) * needleLen).toFloat()
                    ),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = palette.ink, radius = 3.dp.toPx(), center = center)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = divisionIndexLabel,
                    color = palette.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "$toolCount TOOLS",
                    color = palette.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        // Right: Kinetic Speed-Lines + Bold Kanji Seal
        Box(contentAlignment = Alignment.CenterEnd) {
            Canvas(modifier = Modifier.size(width = 110.dp, height = 38.dp)) {
                for (i in 0 until 5) {
                    val y = (size.height / 5f) * i + 4.dp.toPx()
                    val offset = ((slashPhase + i * 0.21f) % 1f) * size.width
                    val lineLen = (18.dp.toPx() + smoothNeedle * 28.dp.toPx())
                    drawLine(
                        color = palette.rule,
                        start = Offset(size.width - offset, y),
                        end = Offset((size.width - offset - lineLen).coerceAtLeast(0f), y),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
            }

            Text(
                text = divisionKanji,
                color = palette.vermilion,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
        }
    }
}

/**
 * 4. Dual Counter-Rotating Mechanical Gear Canvas Loader (Replaces generic spinner!)
 */
@Composable
fun MechanicalGearLoader(
    modifier: Modifier = Modifier
) {
    val palette = LocalEraPalette.current
    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val t0 = System.currentTimeMillis()
        while (true) {
            elapsedMs = System.currentTimeMillis() - t0
            delay(36)
        }
    }

    val infinite = rememberInfiniteTransition(label = "gears")
    val deg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gearAngle"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .mangaPanel(
                fillColor = palette.surface,
                borderColor = palette.rule,
                shadowColor = palette.hardShadow,
                accentCorner = palette.vermilion
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(54.dp)) {
            val g1Center = Offset(size.width * 0.38f, size.height * 0.44f)
            val g2Center = Offset(size.width * 0.72f, size.height * 0.66f)

            // Primary Brass Gear (10 teeth)
            rotate(degrees = deg, pivot = g1Center) {
                val r = 13.dp.toPx()
                drawCircle(palette.brass, radius = r, center = g1Center, style = Stroke(3.dp.toPx()))
                for (i in 0 until 10) {
                    val rad = Math.toRadians((i * 36).toDouble())
                    drawLine(
                        color = palette.brass,
                        start = Offset(
                            g1Center.x + (cos(rad) * r).toFloat(),
                            g1Center.y + (sin(rad) * r).toFloat()
                        ),
                        end = Offset(
                            g1Center.x + (cos(rad) * (r + 4.dp.toPx())).toFloat(),
                            g1Center.y + (sin(rad) * (r + 4.dp.toPx())).toFloat()
                        ),
                        strokeWidth = 2.6.dp.toPx()
                    )
                }
            }

            // Secondary Vermilion Gear (8 teeth, counter-rotating)
            rotate(degrees = -deg * 1.25f, pivot = g2Center) {
                val r2 = 9.dp.toPx()
                drawCircle(palette.vermilion, radius = r2, center = g2Center, style = Stroke(2.5.dp.toPx()))
                for (i in 0 until 8) {
                    val rad = Math.toRadians((i * 45).toDouble())
                    drawLine(
                        color = palette.vermilion,
                        start = Offset(
                            g2Center.x + (cos(rad) * r2).toFloat(),
                            g2Center.y + (sin(rad) * r2).toFloat()
                        ),
                        end = Offset(
                            g2Center.x + (cos(rad) * (r2 + 3.5.dp.toPx())).toFloat(),
                            g2Center.y + (sin(rad) * (r2 + 3.5.dp.toPx())).toFloat()
                        ),
                        strokeWidth = 2.2.dp.toPx()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
            Text(
                text = "EXECUTING",
                color = palette.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${elapsedMs} ms",
                color = palette.vermilion,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * 5. Japanese Vermilion Hanko Seal Stamp ("済") when copying
 */
@Composable
fun HankoStampSeal(visible: Boolean) {
    val palette = LocalEraPalette.current
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 2.1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "hankoScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(180),
        label = "hankoAlpha"
    )

    if (alpha > 0.01f) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = -12f
                    this.alpha = alpha
                }
                .background(palette.vermilion)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "済 COPIED",
                color = palette.onAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        }
    }
}
