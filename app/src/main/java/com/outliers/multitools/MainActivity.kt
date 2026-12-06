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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.outliers.multitools.data.Division
import com.outliers.multitools.data.ToolDefinition
import com.outliers.multitools.data.ToolsRepository
import com.outliers.multitools.ui.components.IgnitionSplashOverlay
import com.outliers.multitools.ui.components.TimeLeapIrisOverlay
import com.outliers.multitools.ui.screens.HomeScreen
import com.outliers.multitools.ui.screens.RawPlaygroundScreen
import com.outliers.multitools.ui.screens.ToolDetailScreen
import com.outliers.multitools.ui.theme.AllEraPalettes
import com.outliers.multitools.ui.theme.MultiToolsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            var themeIndex by rememberSaveable { mutableIntStateOf(0) }
            val currentPalette = AllEraPalettes[themeIndex.mod(AllEraPalettes.size)]

            LaunchedEffect(currentPalette.isLight) {
                if (currentPalette.isLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                }
            }

            MultiToolsRoot(
                themeIndex = themeIndex,
                onCycleTheme = {
                    themeIndex = (themeIndex + 1) % AllEraPalettes.size
                }
            )
        }
    }
}

@Composable
private fun MultiToolsRoot(
    themeIndex: Int,
    onCycleTheme: () -> Unit
) {
    var splashDone by rememberSaveable { mutableStateOf(false) }
    var leapCounter by remember { mutableIntStateOf(0) }
    var selectedDivision by rememberSaveable { mutableStateOf(Division.ALL) }
    var activeToolId by rememberSaveable { mutableStateOf<String?>(null) }

    val activeTool: ToolDefinition? = remember(activeToolId) {
        activeToolId?.let { id -> ToolsRepository.tools.find { it.id == id } }
    }

    MultiToolsTheme(themeIndex = themeIndex) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                        onToggleEra = {
                            leapCounter += 1
                            onCycleTheme()
                        },
                        rawPlaygroundContent = {
                            RawPlaygroundScreen()
                        }
                    )
                }
            }

            TimeLeapIrisOverlay(
                triggerCount = leapCounter,
                themeIndex = themeIndex
            )

            if (!splashDone) {
                IgnitionSplashOverlay(onFinished = { splashDone = true })
            }
        }
    }
}
