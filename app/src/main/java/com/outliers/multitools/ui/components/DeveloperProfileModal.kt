package com.outliers.multitools.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.outliers.multitools.BuildConfig
import com.outliers.multitools.network.MultiToolsGateway
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.mangaPanel
import com.outliers.multitools.ui.theme.rememberChamferShape
import com.outliers.multitools.ui.theme.tactileMangaClick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

const val DEV_NAME = "Ravvion"
const val DEV_BIO = "Thank you for your support!"
const val DEV_PROFILE_IMAGE_URL = "https://files.catbox.moe/7y49s3.png"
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
    val context = LocalContext.current

    var bannerSoundOn by remember { mutableStateOf(true) }
    var bannerAspect by remember { mutableFloatStateOf(16f / 9f) }

    LaunchedEffect(Unit) {
        val file = MultiToolsGateway.getOrCacheVideo(context, DEV_BANNER_VIDEO_URL)
        if (file != null && file.exists()) {
            val detected = withContext(Dispatchers.IO) { extractVideoAspectRatio(file) }
            if (detected != null && detected > 0.2f) {
                bannerAspect = detected.coerceIn(1.0f, 3.5f)
            }
        }
    }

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
                val cardCut = 14.dp
                val cardShape = rememberChamferShape(cardCut)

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
                            cutDp = cardCut,
                            shadowOffsetDp = 4.dp
                        )
                        .clip(cardShape)
                ) {
                    // ==================== VIDEO BANNER + OVERLAPPING PNG AVATAR ====================
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Banner sized strictly to the exact video aspect ratio + precision red border
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(bannerAspect)
                                    .drawWithContent {
                                        drawContent()
                                        val strokeW = 1.8.dp.toPx()
                                        val half = strokeW / 2f
                                        val cutPx = cardCut.toPx().coerceAtMost(size.minDimension * 0.35f)
                                        val borderPath = Path().apply {
                                            moveTo(half, half)
                                            lineTo(size.width - cutPx, half)
                                            lineTo(size.width - half, cutPx)
                                            lineTo(size.width - half, size.height - half)
                                            lineTo(half, size.height - half)
                                            close()
                                        }
                                        drawPath(
                                            path = borderPath,
                                            color = palette.vermilion,
                                            style = Stroke(width = strokeW)
                                        )
                                    }
                            ) {
                                LoopingBannerVideoBox(
                                    videoUrl = DEV_BANNER_VIDEO_URL,
                                    isMuted = !bannerSoundOn,
                                    onAspectDetected = { detected ->
                                        bannerAspect = detected.coerceIn(1.0f, 3.5f)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Top-left label
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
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

                                // Top-right Banner Audio On/Off Toggle (replaces X close button)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(34.dp)
                                        .tactileMangaClick(
                                            fillColor = if (bannerSoundOn) palette.vermilion else Color(0xD90E0E0E),
                                            borderColor = palette.ink,
                                            shadowColor = Color.Black,
                                            cutDp = 6.dp,
                                            maxOffset = 2.dp,
                                            onClick = { bannerSoundOn = !bannerSoundOn }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (bannerSoundOn) {
                                            Icons.AutoMirrored.Outlined.VolumeUp
                                        } else {
                                            Icons.AutoMirrored.Outlined.VolumeOff
                                        },
                                        contentDescription = "Toggle Banner Sound",
                                        tint = if (bannerSoundOn) palette.onAccent else palette.ink,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Lower overlap zone for the 88dp avatar
                            Spacer(modifier = Modifier.height(44.dp))
                        }

                        // Overlapping 88dp PNG Profile Avatar
                        val avatarShape = rememberChamferShape(10.dp)
                        val avatarRequest = remember(DEV_PROFILE_IMAGE_URL) {
                            ImageRequest.Builder(context)
                                .data(DEV_PROFILE_IMAGE_URL)
                                .addHeader(
                                    "User-Agent",
                                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0.0.0 Mobile Safari/537.36"
                                )
                                .crossfade(true)
                                .build()
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp)
                                .size(88.dp)
                                .background(Color(0xFF0B0B0B), avatarShape)
                                .padding(3.dp)
                                .border(1.8.dp, palette.vermilion, avatarShape)
                                .clip(avatarShape)
                        ) {
                            AsyncImage(
                                model = avatarRequest,
                                contentDescription = DEV_NAME,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF141414))
                            )
                        }
                    }

                    // ==================== DEVELOPER IDENTITY, BIO & SPECS ====================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = DEV_NAME,
                                color = palette.ink,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = DEV_BIO,
                                color = palette.brass,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Clean 2-Column Info Spec Row (Programming Language + App Version)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpecCell(
                                label = "PROGRAMMING LANGUAGE",
                                value = "Kotlin",
                                accent = palette.ink,
                                modifier = Modifier.weight(1.38f)
                            )
                            SpecCell(
                                label = "VERSION",
                                value = "v${BuildConfig.VERSION_NAME}",
                                accent = palette.vermilion,
                                modifier = Modifier.weight(0.82f)
                            )
                        }

                        // Main Close Button at Bottom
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
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = palette.muted,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Hardware-accelerated TextureView MP4 Banner player with local disk caching,
 * live sound mute/unmute toggle, native aspect-ratio detection, and CENTER_CROP Matrix scaling.
 */
@Composable
fun LoopingBannerVideoBox(
    videoUrl: String,
    isMuted: Boolean,
    onAspectDetected: (Float) -> Unit,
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
            val detectedAspect = withContext(Dispatchers.IO) {
                extractVideoAspectRatio(file)
            }
            if (detectedAspect != null && detectedAspect > 0.2f) {
                onAspectDetected(detectedAspect)
            }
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
                isMuted = isMuted,
                lifecycleOwner = lifecycleOwner,
                onVideoDimensions = { vw, vh ->
                    if (vw > 0 && vh > 0) {
                        onAspectDetected(vw.toFloat() / vh.toFloat())
                    }
                },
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

private fun extractVideoAspectRatio(file: File): Float? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: return null
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: return null
        val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (w <= 0 || h <= 0) return null
        if (rot == 90 || rot == 270) h.toFloat() / w.toFloat() else w.toFloat() / h.toFloat()
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

@Composable
private fun DisposableVideoTexture(
    videoFile: File,
    isMuted: Boolean,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onVideoDimensions: (Int, Int) -> Unit,
    onReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val controller = remember(videoFile.absolutePath) {
        VideoTextureController(
            file = videoFile,
            initialMuted = isMuted,
            onVideoDimensions = onVideoDimensions,
            onReady = onReady
        )
    }

    LaunchedEffect(controller, isMuted) {
        controller.setMuted(isMuted)
    }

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
            controller.setMuted(isMuted)
        }
    )
}

private class VideoTextureController(
    private val file: File,
    initialMuted: Boolean,
    private val onVideoDimensions: (Int, Int) -> Unit,
    private val onReady: () -> Unit
) {
    private var textureView: TextureView? = null
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var videoW: Int = 0
    private var videoH: Int = 0
    private var prepared: Boolean = false
    private var muted: Boolean = initialMuted

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        val vol = if (isMuted) 0f else 1f
        if (prepared) {
            runCatching { mediaPlayer?.setVolume(vol, vol) }
        }
    }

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
            val vol = if (muted) 0f else 1f
            mp.setVolume(vol, vol)
            mp.setOnVideoSizeChangedListener { _, vw, vh ->
                videoW = vw
                videoH = vh
                onVideoDimensions(vw, vh)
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
                val activeVol = if (muted) 0f else 1f
                player.setVolume(activeVol, activeVol)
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
                val vol = if (muted) 0f else 1f
                mediaPlayer?.setVolume(vol, vol)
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
