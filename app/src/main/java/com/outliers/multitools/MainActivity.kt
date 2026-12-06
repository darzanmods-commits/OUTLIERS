package com.outliers.multitools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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
import com.outliers.multitools.network.ReleaseUpdateInfo
import com.outliers.multitools.ui.components.DEV_BANNER_VIDEO_URL
import com.outliers.multitools.ui.components.DEV_PROFILE_IMAGE_URL
import com.outliers.multitools.ui.components.DeveloperProfileModal
import com.outliers.multitools.ui.components.UpdatePopupModal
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

    var selectedDivision by rememberSaveable { mutableStateOf(Division.ALL) }
    var activeToolId by rememberSaveable { mutableStateOf<String?>(null) }
    var devModalOpen by rememberSaveable { mutableStateOf(false) }

    var activeUpdateInfo by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }

    // Pre-cache Ravvion banner MP4 & profile PNG silently in the background
    LaunchedEffect(Unit) {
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

    // Enter app normally first, then silently check for update and pop up centered modal with blurred background
    LaunchedEffect(Unit) {
        delay(380)
        val persisted = AppUpdateManager.getPersistedLockIfAny(context)
        if (persisted != null) {
            devModalOpen = false
            activeUpdateInfo = persisted
        }
        val remote = AppUpdateManager.checkForUpdate(context)
        if (remote != null) {
            devModalOpen = false
            activeUpdateInfo = remote
        } else {
            activeUpdateInfo = null
        }
    }

    // Periodic silent check while the app remains open (only when no popup is already shown)
    LaunchedEffect(Unit) {
        while (true) {
            delay(4 * 60_000L)
            if (activeUpdateInfo == null) {
                val found = AppUpdateManager.checkForUpdate(context)
                if (found != null) {
                    devModalOpen = false
                    activeUpdateInfo = found
                }
            }
        }
    }

    // Silent check ONLY after actually returning from background (ON_STOP -> ON_RESUME) while unlocked
    DisposableEffect(lifecycleOwner) {
        var wasInBackground = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wasInBackground = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (wasInBackground) {
                        wasInBackground = false
                        if (activeUpdateInfo == null) {
                            scope.launch {
                                val found = AppUpdateManager.checkForUpdate(context)
                                if (found != null) {
                                    devModalOpen = false
                                    activeUpdateInfo = found
                                }
                            }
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

    val activeTool: ToolDefinition? = remember(activeToolId) {
        activeToolId?.let { id -> ToolsRepository.tools.find { it.id == id } }
    }

    val blurRadius by animateDpAsState(
        targetValue = if (activeUpdateInfo != null) 18.dp else 0.dp,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "updateBgBlur"
    )

    MultiToolsTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070707))
        ) {
            // ==================== MAIN APP LAYER (BLURS WHEN UPDATE POPUP APPEARS) ====================
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (blurRadius > 0.1.dp) {
                            Modifier.blur(
                                radius = blurRadius,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle
                            )
                        } else {
                            Modifier
                        }
                    )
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
                    visible = devModalOpen && activeUpdateInfo == null,
                    onDismiss = { devModalOpen = false }
                )
            }

            // ==================== CENTERED MANDATORY UPDATE POP-UP OVER BLURRED APP ====================
            UpdatePopupModal(
                visible = activeUpdateInfo != null,
                info = activeUpdateInfo
            )
        }
    }
}
