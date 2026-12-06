package com.outliers.multitools.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.outliers.multitools.network.AppUpdateManager
import com.outliers.multitools.network.ReleaseUpdateInfo
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.mangaPanel
import com.outliers.multitools.ui.theme.rememberChamferShape
import com.outliers.multitools.ui.theme.tactileMangaClick
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun VersionCheckingOverlay() {
    BackHandler(enabled = true) { /* Locked during version check */ }

    val palette = LocalEraPalette.current
    val infinite = rememberInfiniteTransition(label = "checkSweep")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepX"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050505))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .mangaPanel(
                    fillColor = Color(0xF50B0B0B),
                    borderColor = palette.rule,
                    shadowColor = Color.Black,
                    accentCorner = palette.vermilion,
                    cutDp = 12.dp,
                    shadowOffsetDp = 4.dp
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "MEMERIKSA PEMBARUAN...",
                color = palette.ink,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color(0xFF1A1918))
            ) {
                val barW = size.width * 0.34f
                val startX = (size.width + barW) * sweep - barW
                val clampedStart = startX.coerceAtLeast(0f)
                val clampedEnd = (startX + barW).coerceAtMost(size.width)
                if (clampedEnd > clampedStart) {
                    drawRect(
                        color = palette.vermilion,
                        topLeft = Offset(clampedStart, 0f),
                        size = Size(clampedEnd - clampedStart, size.height)
                    )
                }
            }
        }
    }
}

@Composable
fun VersionCheckFailedGate(
    message: String,
    onRetry: () -> Unit
) {
    BackHandler(enabled = true) { /* Block entry without version verification */ }

    val palette = LocalEraPalette.current
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDE050505))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .mangaPanel(
                    fillColor = Color(0xF70B0B0B),
                    borderColor = palette.vermilion,
                    shadowColor = Color.Black,
                    accentCorner = palette.vermilion,
                    cutDp = 14.dp,
                    shadowOffsetDp = 4.dp
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(palette.vermilion),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WifiOff,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "VERIFIKASI VERSI WAJIB",
                        color = palette.vermilion,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "KONEKSI DIPERLUKAN",
                        color = palette.ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Text(
                text = message,
                color = palette.muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .tactileMangaClick(
                            fillColor = palette.vermilion,
                            borderColor = palette.ink,
                            shadowColor = Color.Black,
                            cutDp = 9.dp,
                            maxOffset = 3.dp,
                            onClick = onRetry
                        )
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = palette.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CEK ULANG",
                            color = palette.onAccent,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.4.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .tactileMangaClick(
                            fillColor = palette.surfaceAlt,
                            borderColor = palette.rule,
                            shadowColor = Color.Black,
                            cutDp = 9.dp,
                            maxOffset = 2.dp,
                            onClick = { (context as? Activity)?.finishAffinity() }
                        )
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "KELUAR",
                        color = palette.ink,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MandatoryUpdateScreen(
    info: ReleaseUpdateInfo,
    onRecheck: () -> Unit
) {
    // Hard-block system Back navigation so user cannot dismiss or enter the app without updating
    BackHandler(enabled = true) { /* Mandatory update gate cannot be dismissed */ }

    val palette = LocalEraPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var bannerVisible by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(info.apkSizeBytes) }
    var readyApkFile by remember(info.latestTag) {
        mutableStateOf<File?>(AppUpdateManager.getCachedApkIfReady(context, info))
    }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var isErrorNotice by remember { mutableStateOf(false) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        bannerVisible = true
    }

    fun triggerInstallOrPermission(apk: File) {
        if (!AppUpdateManager.canInstallPackages(context)) {
            waitingForInstallPermission = true
            isErrorNotice = false
            statusNotice = "Aktifkan izin 'Instal aplikasi tidak dikenal' lalu kembali untuk memasang update."
            AppUpdateManager.openInstallPermissionSettings(context)
        } else {
            waitingForInstallPermission = false
            val launched = AppUpdateManager.launchApkInstaller(context, apk)
            if (launched) {
                isErrorNotice = false
                statusNotice = "Panel instalasi dibuka. Selesaikan pemasangan ${info.latestTag} untuk masuk."
            } else {
                isErrorNotice = true
                statusNotice = "Gagal membuka installer otomatis. Gunakan tombol UNDUH VIA BROWSER."
            }
        }
    }

    DisposableEffect(lifecycleOwner, readyApkFile, waitingForInstallPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRecheck()
                val apk = readyApkFile
                if (waitingForInstallPermission && apk != null &&
                    AppUpdateManager.canInstallPackages(context)
                ) {
                    waitingForInstallPermission = false
                    AppUpdateManager.launchApkInstaller(context, apk)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val infinite = rememberInfiniteTransition(label = "updatePulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseDot"
    )

    val rawProgress = remember(downloadedBytes, totalBytes, readyApkFile) {
        when {
            readyApkFile != null -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
    }
    val smoothProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "dlBar"
    )
    val progressPercent = (rawProgress * 100f).toInt().coerceIn(0, 100)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE3040404))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ==================== 1. TOP IN-APP UPDATE NOTIFICATION BANNER ====================
        AnimatedVisibility(
            visible = bannerVisible,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(220)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .mangaPanel(
                        fillColor = Color(0xFA12090A),
                        borderColor = palette.vermilion,
                        shadowColor = Color.Black,
                        accentCorner = palette.brass,
                        cutDp = 10.dp,
                        shadowOffsetDp = 3.dp
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(palette.vermilion),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(palette.vermilion.copy(alpha = pulseAlpha))
                        )
                        Text(
                            text = "NOTIFIKASI UPDATE • ${info.latestTag.uppercase(Locale.ROOT)}",
                            color = palette.brass,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Pembaruan versi terbaru tersedia! Wajib unduh untuk dapat masuk.",
                        color = palette.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ==================== 2. CENTER MANDATORY UPDATE GATE CARD ====================
        val cardCut = 15.dp
        val cardShape = rememberChamferShape(cardCut)

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 18.dp, vertical = 76.dp)
                .fillMaxWidth()
                .mangaPanel(
                    fillColor = Color(0xF80B0B0B),
                    borderColor = palette.vermilion,
                    shadowColor = Color.Black,
                    cutDp = cardCut,
                    shadowOffsetDp = 5.dp,
                    halftone = true
                )
                .clip(cardShape)
                .verticalScroll(rememberScrollState())
        ) {
            // Brutalist angled vermilion-ink caution header strip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color(0xFF160809))
            ) {
                val stripeW = 14.dp.toPx()
                val gap = 14.dp.toPx()
                var x = -size.height
                while (x < size.width + size.height) {
                    val p = Path().apply {
                        moveTo(x, size.height)
                        lineTo(x + stripeW, size.height)
                        lineTo(x + stripeW + size.height, 0f)
                        lineTo(x + size.height, 0f)
                        close()
                    }
                    drawPath(p, color = palette.vermilion)
                    x += stripeW + gap
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Lock Badge + Status Tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(palette.vermilion),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "PEMBARUAN WAJIB",
                            color = palette.vermilion,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(Color(0xFF171412))
                            .border(1.dp, palette.rule)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "TERKUNCI",
                            color = palette.brass,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                // Headline & Concise Explanation
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "VERSI BARU TERSEDIA",
                        color = palette.ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Aplikasi tidak dapat dimasuki menggunakan versi lama. Silakan unduh dan pasang versi terbaru di bawah ini untuk melanjutkan.",
                        color = palette.muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }

                // Current vs Latest Version Comparison Cells
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VersionSpecBox(
                        label = "VERSI SAAT INI",
                        value = "v${info.currentVersion}",
                        valueColor = palette.muted,
                        borderColor = palette.rule,
                        modifier = Modifier.weight(1f)
                    )
                    VersionSpecBox(
                        label = "VERSI TERBARU",
                        value = info.latestTag,
                        valueColor = palette.vermilion,
                        borderColor = palette.vermilion,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Release Notes (if available)
                if (info.releaseNotes.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF111111))
                            .border(1.dp, palette.rule)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CATATAN PEMBARUAN",
                            color = palette.brass,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = info.releaseNotes,
                            color = palette.ink.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Live Download Progress Section
                if (isDownloading || readyApkFile != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF121110))
                            .border(1.dp, palette.rule)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (readyApkFile != null && !isDownloading) {
                                    "PAKET UPDATE SIAP DIPASANG"
                                } else {
                                    "MENGUNDUH APK..."
                                },
                                color = if (readyApkFile != null && !isDownloading) palette.brass else palette.ink,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (totalBytes > 0L) {
                                    "${formatMegabytes(if (readyApkFile != null) readyApkFile!!.length() else downloadedBytes)} / ${formatMegabytes(totalBytes)} ($progressPercent%)"
                                } else if (downloadedBytes > 0L) {
                                    formatMegabytes(downloadedBytes)
                                } else {
                                    "$progressPercent%"
                                },
                                color = palette.vermilion,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(Color(0xFF22201E))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(smoothProgress.coerceIn(0.03f, 1f))
                                    .height(8.dp)
                                    .background(
                                        if (readyApkFile != null && !isDownloading) {
                                            palette.brass
                                        } else {
                                            palette.vermilion
                                        }
                                    )
                            )
                        }
                    }
                }

                // Status / Guidance Banner
                if (!statusNotice.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isErrorNotice) Color(0xFF210B0D) else Color(0xFF141310)
                            )
                            .border(
                                1.dp,
                                if (isErrorNotice) palette.vermilion else palette.brass
                            )
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = statusNotice.orEmpty(),
                            color = if (isErrorNotice) palette.vermilion else palette.ink,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                // ==================== PRIMARY MANDATORY DOWNLOAD / INSTALL BUTTON ====================
                val primaryLabel = when {
                    isDownloading -> "MENGUNDUH UPDATE... $progressPercent%"
                    readyApkFile != null && !AppUpdateManager.canInstallPackages(context) ->
                        "IZINKAN & PASANG UPDATE"
                    readyApkFile != null -> "PASANG UPDATE SEKARANG"
                    else -> "UNDUH VERSI TERBARU (${info.latestTag})"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileMangaClick(
                            fillColor = if (isDownloading) Color(0xFF6E161C) else palette.vermilion,
                            borderColor = palette.ink,
                            shadowColor = Color.Black,
                            accentCorner = palette.brass,
                            cutDp = 10.dp,
                            maxOffset = 3.dp,
                            enabled = !isDownloading,
                            onClick = {
                                val existingApk = readyApkFile
                                if (existingApk != null && existingApk.exists()) {
                                    triggerInstallOrPermission(existingApk)
                                } else {
                                    isDownloading = true
                                    isErrorNotice = false
                                    statusNotice = null
                                    downloadedBytes = 0L
                                    scope.launch {
                                        val result = AppUpdateManager.downloadUpdateApk(
                                            context = context,
                                            info = info,
                                            onProgress = { down, total ->
                                                downloadedBytes = down
                                                if (total > 0L) totalBytes = total
                                            }
                                        )
                                        isDownloading = false
                                        result.onSuccess { apkFile ->
                                            readyApkFile = apkFile
                                            totalBytes = apkFile.length()
                                            downloadedBytes = apkFile.length()
                                            triggerInstallOrPermission(apkFile)
                                        }.onFailure { err ->
                                            isErrorNotice = true
                                            statusNotice =
                                                "${err.localizedMessage ?: "Unduhan gagal"}. Anda juga bisa mengunduh lewat tombol Browser di bawah."
                                        }
                                    }
                                }
                            }
                        )
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = null,
                            tint = palette.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = primaryLabel,
                            color = palette.onAccent,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // ==================== SECONDARY ACTIONS (BROWSER DOWNLOAD + EXIT) ====================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.45f)
                            .tactileMangaClick(
                                fillColor = palette.surfaceAlt,
                                borderColor = palette.rule,
                                shadowColor = Color.Black,
                                cutDp = 8.dp,
                                maxOffset = 2.dp,
                                onClick = {
                                    AppUpdateManager.openBrowserDownload(context, info.apkDownloadUrl)
                                }
                            )
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = palette.brass,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "UNDUH VIA BROWSER",
                                color = palette.ink,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.75f)
                            .tactileMangaClick(
                                fillColor = Color(0xFF121212),
                                borderColor = palette.rule,
                                shadowColor = Color.Black,
                                cutDp = 8.dp,
                                maxOffset = 2.dp,
                                onClick = {
                                    (context as? Activity)?.finishAffinity()
                                }
                            )
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "KELUAR",
                            color = palette.muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionSpecBox(
    label: String,
    value: String,
    valueColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalEraPalette.current
    Column(
        modifier = modifier
            .background(Color(0xFF121212))
            .border(1.dp, borderColor)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = palette.muted,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
