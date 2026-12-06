package com.outliers.multitools.ui.components

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/**
 * Non-dismissible centered Mandatory Update Pop-Up Modal rendered over the blurred app content.
 * Zero "checking" states and zero lifecycle recheck loops — stable and immediately clickable.
 */
@Composable
fun UpdatePopupModal(
    visible: Boolean,
    info: ReleaseUpdateInfo?
) {
    if (visible) {
        BackHandler(enabled = true) { /* Cannot dismiss mandatory update popup */ }
    }

    var retainedInfo by remember { mutableStateOf(info) }
    if (info != null) {
        retainedInfo = info
    }
    val displayInfo = retainedInfo ?: return

    val palette = LocalEraPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember(displayInfo.latestTag) { mutableStateOf(false) }
    var downloadedBytes by remember(displayInfo.latestTag) { mutableLongStateOf(0L) }
    var totalBytes by remember(displayInfo.latestTag) { mutableLongStateOf(displayInfo.apkSizeBytes) }
    var readyApkFile by remember(displayInfo.latestTag) {
        mutableStateOf<File?>(AppUpdateManager.getCachedApkIfReady(context, displayInfo))
    }
    var statusNotice by remember(displayInfo.latestTag) { mutableStateOf<String?>(null) }
    var isErrorNotice by remember(displayInfo.latestTag) { mutableStateOf(false) }
    var waitingForInstallPermission by remember(displayInfo.latestTag) { mutableStateOf(false) }

    fun triggerInstallOrPermission(apk: File) {
        if (!AppUpdateManager.canInstallPackages(context)) {
            waitingForInstallPermission = true
            isErrorNotice = false
            statusNotice = "Aktifkan izin instalasi pada pengaturan, lalu kembali untuk memasang update."
            AppUpdateManager.openInstallPermissionSettings(context)
        } else {
            waitingForInstallPermission = false
            val launched = AppUpdateManager.launchApkInstaller(context, apk)
            if (launched) {
                isErrorNotice = false
                statusNotice = "Installer dibuka. Pasang ${displayInfo.latestTag} untuk masuk ke aplikasi."
            } else {
                isErrorNotice = true
                statusNotice = "Gagal membuka installer otomatis. Gunakan tombol VIA BROWSER."
            }
        }
    }

    // Only resumes APK installation if the user actually went to Settings (ON_STOP -> ON_RESUME)
    DisposableEffect(lifecycleOwner, readyApkFile, waitingForInstallPermission) {
        var leftApp = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    leftApp = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (leftApp && waitingForInstallPermission) {
                        leftApp = false
                        val apk = readyApkFile
                        if (apk != null && AppUpdateManager.canInstallPackages(context)) {
                            waitingForInstallPermission = false
                            AppUpdateManager.launchApkInstaller(context, apk)
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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

    // Lighter backdrop on Android 12+ so the real GPU-blurred HomeScreen behind the popup remains visible
    val backdropColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Color(0x78040404)
    } else {
        Color(0xCC050505)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* Eat all touches so background cannot be clicked */ }
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(200)),
                exit = scaleOut(targetScale = 0.92f, animationSpec = tween(150)) + fadeOut(tween(140))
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
                            fillColor = Color(0xFA0B0B0B),
                            borderColor = palette.vermilion,
                            shadowColor = Color.Black,
                            cutDp = cardCut,
                            shadowOffsetDp = 5.dp,
                            halftone = true
                        )
                        .clip(cardShape)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Angled vermilion hazard top stripe
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(Color(0xFF170809))
                    ) {
                        val stripeW = 12.dp.toPx()
                        val gap = 12.dp.toPx()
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
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        // Notification Header Badge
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
                                        imageVector = Icons.Outlined.NotificationsActive,
                                        contentDescription = null,
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = "PEMBARUAN APLIKASI",
                                    color = palette.vermilion,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.4.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF171412))
                                    .border(1.dp, palette.rule)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "WAJIB",
                                    color = palette.brass,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                )
                            }
                        }

                        // Title & Description
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Versi Baru Tersedia",
                                color = palette.ink,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp
                            )
                            Text(
                                text = "Silakan unduh pembaruan ${displayInfo.latestTag} untuk dapat masuk dan menggunakan aplikasi.",
                                color = palette.muted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                        }

                        // Compact Version Comparison Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VersionSpecBox(
                                label = "SAAT INI",
                                value = "v${displayInfo.currentVersion}",
                                valueColor = palette.muted,
                                borderColor = palette.rule,
                                modifier = Modifier.weight(1f)
                            )
                            VersionSpecBox(
                                label = "TERBARU",
                                value = displayInfo.latestTag,
                                valueColor = palette.vermilion,
                                borderColor = palette.vermilion,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Optional Concise Release Notes
                        if (displayInfo.releaseNotes.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF111111))
                                    .border(1.dp, palette.rule)
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "APA YANG BARU",
                                    color = palette.brass,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.1.sp
                                )
                                Text(
                                    text = displayInfo.releaseNotes,
                                    color = palette.ink.copy(alpha = 0.90f),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Live Download Progress Bar
                        if (isDownloading || readyApkFile != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF121110))
                                    .border(1.dp, palette.rule)
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (readyApkFile != null && !isDownloading) {
                                            "SIAP DIPASANG"
                                        } else {
                                            "MENGUNDUH..."
                                        },
                                        color = if (readyApkFile != null && !isDownloading) palette.brass else palette.ink,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = if (totalBytes > 0L) {
                                            "${formatMegabytes(if (readyApkFile != null) readyApkFile!!.length() else downloadedBytes)} / ${formatMegabytes(totalBytes)} ($progressPercent%)"
                                        } else {
                                            "$progressPercent%"
                                        },
                                        color = palette.vermilion,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .background(Color(0xFF22201E))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(smoothProgress.coerceIn(0.03f, 1f))
                                            .height(7.dp)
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

                        // Status / Error Notice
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
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = statusNotice.orEmpty(),
                                    color = if (isErrorNotice) palette.vermilion else palette.ink,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        // Primary Download / Install Action Button
                        val primaryLabel = when {
                            isDownloading -> "MENGUNDUH... $progressPercent%"
                            readyApkFile != null && !AppUpdateManager.canInstallPackages(context) ->
                                "IZINKAN & PASANG"
                            readyApkFile != null -> "PASANG SEKARANG"
                            else -> "UNDUH UPDATE (${displayInfo.latestTag})"
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileMangaClick(
                                    fillColor = if (isDownloading) Color(0xFF6E161C) else palette.vermilion,
                                    borderColor = palette.ink,
                                    shadowColor = Color.Black,
                                    accentCorner = palette.brass,
                                    cutDp = 9.dp,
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
                                                    info = displayInfo,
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
                                                        "${err.localizedMessage ?: "Unduhan gagal"}. Gunakan tombol VIA BROWSER di bawah."
                                                }
                                            }
                                        }
                                    }
                                )
                                .padding(vertical = 13.dp),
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
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = primaryLabel,
                                    color = palette.onAccent,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Secondary Row: Browser Download + Exit App
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1.4f)
                                    .tactileMangaClick(
                                        fillColor = palette.surfaceAlt,
                                        borderColor = palette.rule,
                                        shadowColor = Color.Black,
                                        cutDp = 8.dp,
                                        maxOffset = 2.dp,
                                        onClick = {
                                            AppUpdateManager.openBrowserDownload(
                                                context,
                                                displayInfo.apkDownloadUrl
                                            )
                                        }
                                    )
                                    .padding(vertical = 10.dp),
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
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "VIA BROWSER",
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
                                    .weight(0.8f)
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
                                    .padding(vertical = 10.dp),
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
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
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
            fontSize = 14.sp,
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
