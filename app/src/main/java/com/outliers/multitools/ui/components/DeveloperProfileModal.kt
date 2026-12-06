package com.outliers.multitools.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.outliers.multitools.BuildConfig
import com.outliers.multitools.network.MultiToolsGateway
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.mangaPanel
import com.outliers.multitools.ui.theme.rememberChamferShape
import com.outliers.multitools.ui.theme.tactileMangaClick
import java.io.File

const val DEV_NAME = "Ravvion"
const val DEV_PROFILE_VIDEO_URL = "https://files.catbox.moe/w5111v.mp4"
const val DEV_BANNER_VIDEO_URL = "https://files.catbox.moe/hxm25d.mp4"

@Composable
fun DeveloperProfileModal(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    val palette = LocalEraPalette.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(170))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xDB040404))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(180)),
                exit = scaleOut(targetScale = 0.93f, animationSpec = tween(150)) + fadeOut(tween(140))
            ) {
                val cardShape = rememberChamferShape(14.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .mangaPanel(
                            fillColor = Color(0xF70B0B0B),
                            borderColor = palette.rule,
                            shadowColor = Color.Black,
                            accentCorner = palette.vermilion,
                            cutDp = 14.dp,
                            shadowOffsetDp = 4.dp
                        )
                        .clip(cardShape)
                ) {
                    // ==================== VIDEO BANNER + OVERLAPPING VIDEO AVATAR ====================
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(204.dp)
                    ) {
                        // Top 158dp Banner MP4
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(158.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            MutedLoopingVideoBox(
                                videoUrl = DEV_BANNER_VIDEO_URL,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Subtle bottom vignette for crisp separation
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x55000000),
                                                Color.Transparent,
                                                Color(0xCC0B0B0B)
                                            )
                                        )
                                    )
                            )

                            //Vermilion bottom rule under banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(palette.vermilion)
                            )

                            // Top-left label
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .background(Color(0xCC080808))
                                    .border(1.dp, palette.rule)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "DEVELOPER",
                                    color = palette.ink,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                )
                            }

                            // Top-right Close button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp)
                                    .tactileMangaClick(
                                        fillColor = Color(0xD90E0E0E),
                                        borderColor = palette.ink,
                                        shadowColor = Color.Black,
                                        cutDp = 6.dp,
                                        maxOffset = 2.dp,
                                        onClick = onDismiss
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close",
                                    tint = palette.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Overlapping 88dp Profile MP4 Avatar (Left)
                        val avatarShape = rememberChamferShape(10.dp)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp)
                                .size(90.dp)
                                .background(Color(0xFF0B0B0B), avatarShape)
                                .padding(3.dp)
                                .border(1.8.dp, palette.vermilion, avatarShape)
                                .clip(avatarShape)
                        ) {
                            MutedLoopingVideoBox(
                                videoUrl = DEV_PROFILE_VIDEO_URL,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Right Stamp Seal
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 18.dp, bottom = 6.dp)
                                .background(palette.vermilion)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "創 AUTHOR",
                                color = palette.onAccent,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    // ==================== DEVELOPER IDENTITY & APP VERSION ====================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = DEV_NAME,
                                color = palette.ink,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = "MULTI TOOLS // ANDROID NATIVE",
                                color = palette.brass,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }

                        // Clean 2-Column Info Spec Row (Developer + App Version)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpecCell(
                                label = "AUTHOR",
                                value = DEV_NAME,
                                accent = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            SpecCell(
                                label = "VERSION",
                                value = "v${BuildConfig.VERSION_NAME}",
                                accent = palette.vermilion,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileMangaClick(
                                    fillColor = palette.surfaceAlt,
                                    borderColor = palette.rule,
                                    shadowColor = Color.Black,
                                    accentCorner = palette.brass,
                                    cutDp = 8.dp,
                                    maxOffset = 2.dp,
                                    onClick = onDismiss
                                )
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "CLOSE",
                                color = palette.ink,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalEraPalette.current
    Column(
        modifier = modifier
            .background(Color(0xFF131313), RectangleShape)
            .border(1.dp, palette.rule)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = palette.muted,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Text(
            text = value,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )
    }
}

/**
 * Hardware-accelerated TextureView MP4 player with local disk caching,
 * silent seamless looping, and exact CENTER_CROP Matrix scaling.
 */
@Composable
fun MutedLoopingVideoBox(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalEraPalette.current

    var cachedFile by remember(videoUrl) { mutableStateOf<File?>(null) }
    var loadFailed by remember(videoUrl) { mutableStateOf(false) }
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }

    LaunchedEffect(videoUrl) {
        loadFailed = false
        val file = MultiToolsGateway.getOrCacheVideo(context, videoUrl)
        if (file != null && file.exists()) {
            cachedFile = file
        } else {
            loadFailed = true
        }
    }

    Box(
        modifier = modifier.background(Color(0xFF0A0A0A)),
        contentAlignment = Alignment.Center
    ) {
        val readyFile = cachedFile
        if (readyFile != null) {
            DisposableVideoTexture(
                videoFile = readyFile,
                lifecycleOwner = lifecycleOwner,
                onReady = { isVideoReady = true },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isVideoReady && !loadFailed) {
            val inf = rememberInfiniteTransition(label = "vidScan")
            val scan by inf.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(950, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "scanPos"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height * scan
                drawLine(
                    color = palette.vermilion.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun DisposableVideoTexture(
    videoFile: File,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val controller = remember(videoFile.absolutePath) { VideoTextureController(videoFile, onReady) }

    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> controller.resume()
                Lifecycle.Event.ON_PAUSE -> controller.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                controller.attach(this)
            }
        },
        update = { tv ->
            controller.attach(tv)
        }
    )
}

private class VideoTextureController(
    private val file: File,
    private val onReady: () -> Unit
) {
    private var textureView: TextureView? = null
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var videoW: Int = 0
    private var videoH: Int = 0
    private var prepared: Boolean = false

    fun attach(tv: TextureView) {
        if (textureView === tv) return
        textureView = tv
        tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                startPlayback(st, width, height)
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                applyCenterCrop(width, height)
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                releasePlayerOnly()
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
        }

        if (tv.isAvailable && tv.surfaceTexture != null) {
            startPlayback(tv.surfaceTexture!!, tv.width, tv.height)
        }
    }

    private fun startPlayback(st: SurfaceTexture, viewW: Int, viewH: Int) {
        releasePlayerOnly()
        runCatching {
            val s = Surface(st)
            surface = s
            val mp = MediaPlayer()
            mediaPlayer = mp
            mp.setSurface(s)
            mp.setDataSource(file.absolutePath)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, vw, vh ->
                videoW = vw
                videoH = vh
                val tv = textureView
                if (tv != null) {
                    applyCenterCrop(tv.width, tv.height)
                } else {
                    applyCenterCrop(viewW, viewH)
                }
            }
            mp.setOnPreparedListener { player ->
                prepared = true
                player.isLooping = true
                player.setVolume(0f, 0f)
                val tv = textureView
                if (tv != null) applyCenterCrop(tv.width, tv.height)
                player.start()
                onReady()
            }
            mp.prepareAsync()
        }
    }

    private fun applyCenterCrop(viewW: Int, viewH: Int) {
        val tv = textureView ?: return
        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return

        val viewAspect = viewW.toFloat() / viewH.toFloat()
        val videoAspect = videoW.toFloat() / videoH.toFloat()

        val scaleX: Float
        val scaleY: Float
        if (videoAspect > viewAspect) {
            scaleX = videoAspect / viewAspect
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewAspect / videoAspect
        }

        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        tv.setTransform(matrix)
    }

    fun resume() {
        if (prepared) {
            runCatching {
                if (mediaPlayer?.isPlaying == false) mediaPlayer?.start()
            }
        }
    }

    fun pause() {
        if (prepared) {
            runCatching {
                if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
            }
        }
    }

    private fun releasePlayerOnly() {
        prepared = false
        mediaPlayer?.runCatching {
            stop()
            reset()
            release()
        }
        mediaPlayer = null
        surface?.runCatching { release() }
        surface = null
    }

    fun release() {
        releasePlayerOnly()
        textureView?.surfaceTextureListener = null
        textureView = null
    }
}
