package com.outliers.multitools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.Coil
import coil.request.ImageRequest
import com.outliers.multitools.data.Division
import com.outliers.multitools.data.ToolDefinition
import com.outliers.multitools.data.ToolsRepository
import com.outliers.multitools.network.AppUpdateManager
import com.outliers.multitools.network.MultiToolsGateway
import com.outliers.multitools.network.UpdateGateState
import com.outliers.multitools.ui.components.DEV_BANNER_VIDEO_URL
import com.outliers.multitools.ui.components.DEV_PROFILE_IMAGE_URL
import com.outliers.multitools.ui.components.DeveloperProfileModal
import com.outliers.multitools.ui.components.IgnitionSplashOverlay
import com.outliers.multitools.ui.components.MandatoryUpdateScreen
import com.outliers.multitools.ui.components.VersionCheckFailedGate
import com.outliers.multitools.ui.components.VersionCheckingOverlay
import com.outliers.multitools.ui.screens.HomeScreen
import com.outliers.multitools.ui.screens.ToolDetailScreen
import com.outliers.multitools.ui.theme.MultiToolsTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MultiToolsRoot()
        }
    }
}

@Composable
private fun MultiToolsRoot() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var splashDone by rememberSaveable { mutableStateOf(false) }
    var selectedDivision by rememberSaveable { mutableStateOf(Division.ALL) }
    var activeToolId by rememberSaveable { mutableStateOf<String?>(null) }
    var devModalOpen by rememberSaveable { mutableStateOf(false) }

    var updateGateState by remember { mutableStateOf<UpdateGateState>(UpdateGateState.Checking) }
    var manualCheckNonce by remember { mutableIntStateOf(0) }

    // Initial & manual mandatory version check
    LaunchedEffect(manualCheckNonce) {
        if (updateGateState !is UpdateGateState.UpToDate) {
            updateGateState = UpdateGateState.Checking
        }
        val result = AppUpdateManager.checkForUpdate(context)
        if (updateGateState is UpdateGateState.UpToDate && result is UpdateGateState.CheckFailed) {
            // Keep already-verified session active on transient background blip unless an update was found
        } else {
            updateGateState = result
        }
    }

    // Periodic background check while app remains open so newly published releases immediately lock & notify
    LaunchedEffect(Unit) {
        while (true) {
            delay(4 * 60_000L)
            val result = AppUpdateManager.checkForUpdate(context)
            if (result is UpdateGateState.UpdateRequired || result is UpdateGateState.UpToDate) {
                updateGateState = result
            }
        }
    }

    // Re-check every time the user brings Multi Tools back to the foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val result = AppUpdateManager.checkForUpdate(context)
                    if (result is UpdateGateState.UpdateRequired || result is UpdateGateState.UpToDate) {
                        updateGateState = result
                    } else if (updateGateState !is UpdateGateState.UpToDate) {
                        updateGateState = result
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Pre-cache Ravvion banner MP4 & profile PNG silently in the background once version is verified
    LaunchedEffect(updateGateState is UpdateGateState.UpToDate) {
        if (updateGateState is UpdateGateState.UpToDate) {
            launch { MultiToolsGateway.getOrCacheVideo(context, DEV_BANNER_VIDEO_URL) }
            Coil.imageLoader(context).enqueue(
                ImageRequest.Builder(context)
                    .data(DEV_PROFILE_IMAGE_URL)
                    .addHeader(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0.0.0 Mobile Safari/537.36"
                    )
                    .build()
            )
        }
    }

    val activeTool: ToolDefinition? = remember(activeToolId) {
        activeToolId?.let { id -> ToolsRepository.tools.find { it.id == id } }
    }

    MultiToolsTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070707))
        ) {
            // Attached Tokyo Revengers Gangs Application Wallpaper
            Image(
                painter = painterResource(id = R.drawable.app_bg_gangs),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Balanced dark scrim so gang emblems remain clearly visible while UI stays readable
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x70050505))
            )

            when (val gate = updateGateState) {
                is UpdateGateState.UpToDate -> {
                    AnimatedContent(
                        targetState = activeTool,
                        transitionSpec = {
                            if (targetState != null) {
                                (slideInHorizontally(
                                    animationSpec = tween(290, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth -> fullWidth / 3 }
                                ) + fadeIn(tween(220))).togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                                        targetOffsetX = { fullWidth -> -fullWidth / 5 }
                                    ) + fadeOut(tween(180))
                                )
                            } else {
                                (slideInHorizontally(
                                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth -> -fullWidth / 4 }
                                ) + fadeIn(tween(220))).togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = tween(250, easing = FastOutSlowInEasing),
                                        targetOffsetX = { fullWidth -> fullWidth / 3 }
                                    ) + fadeOut(tween(180))
                                )
                            }
                        },
                        label = "screenNav"
                    ) { currentTool ->
                        if (currentTool != null) {
                            ToolDetailScreen(
                                tool = currentTool,
                                onBack = { activeToolId = null }
                            )
                        } else {
                            HomeScreen(
                                tools = ToolsRepository.tools,
                                selectedDivision = selectedDivision,
                                onSelectDivision = { selectedDivision = it },
                                onSelectTool = { activeToolId = it.id },
                                onOpenDeveloper = { devModalOpen = true }
                            )
                        }
                    }

                    DeveloperProfileModal(
                        visible = devModalOpen,
                        onDismiss = { devModalOpen = false }
                    )
                }

                is UpdateGateState.Checking -> {
                    if (splashDone) {
                        VersionCheckingOverlay()
                    }
                }

                is UpdateGateState.CheckFailed -> {
                    if (splashDone) {
                        VersionCheckFailedGate(
                            message = gate.message,
                            onRetry = { manualCheckNonce++ }
                        )
                    }
                }

                is UpdateGateState.UpdateRequired -> {
                    LaunchedEffect(gate.info.latestTag) {
                        devModalOpen = false
                    }
                    MandatoryUpdateScreen(
                        info = gate.info,
                        onRecheck = { manualCheckNonce++ }
                    )
                }
            }

            if (!splashDone) {
                IgnitionSplashOverlay(onFinished = { splashDone = true })
            }
        }
    }
}
