package com.outliers.multitools.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.outliers.multitools.data.ToolsRepository
import com.outliers.multitools.network.ApiCallResult
import com.outliers.multitools.network.PrexzyApiClient
import com.outliers.multitools.ui.components.HankoStampSeal
import com.outliers.multitools.ui.components.MechanicalGearLoader
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.mangaPanel
import com.outliers.multitools.ui.theme.tactileMangaClick
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RawPlaygroundScreen() {
    val palette = LocalEraPalette.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var method by remember { mutableStateOf("GET") }
    var path by remember { mutableStateOf("/tools/allstyles") }
    val params = remember { mutableStateListOf("text" to "Toman") }

    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ApiCallResult?>(null) }
    var copiedSeal by remember { mutableStateOf(false) }

    fun triggerCopy(txt: String) {
        clipboard.setText(AnnotatedString(txt))
        copiedSeal = true
        scope.launch {
            delay(1100)
            copiedSeal = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Sample Rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolsRepository.rawSamples.forEach { sample ->
                Box(
                    modifier = Modifier
                        .tactileMangaClick(
                            fillColor = if (path == sample.path) palette.ink else palette.surface,
                            borderColor = palette.rule,
                            shadowColor = palette.hardShadow,
                            cutDp = 6.dp,
                            maxOffset = 2.dp
                        ) {
                            path = sample.path
                            params.clear()
                            if (sample.params.isEmpty()) {
                                params.add("" to "")
                            } else {
                                sample.params.forEach { (k, v) -> params.add(k to v) }
                            }
                            result = null
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${sample.tag} · ${sample.label}",
                        color = if (path == sample.path) palette.bg else palette.ink,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Endpoint Builder Box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .mangaPanel(
                    fillColor = palette.surface,
                    borderColor = palette.rule,
                    shadowColor = palette.hardShadow,
                    accentCorner = palette.vermilion
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .tactileMangaClick(
                            fillColor = palette.vermilion,
                            borderColor = palette.ink,
                            shadowColor = palette.hardShadow,
                            cutDp = 5.dp,
                            maxOffset = 2.dp
                        ) {
                            method = if (method == "GET") "POST" else "GET"
                        }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = method,
                        color = palette.onAccent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(palette.bg)
                        .border(1.dp, palette.rule)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = path,
                        onValueChange = { path = it },
                        singleLine = true,
                        cursorBrush = SolidColor(palette.vermilion),
                        textStyle = TextStyle(
                            color = palette.ink,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Key-Value Parameter Rows
            params.forEachIndexed { idx, pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.38f)
                            .background(palette.bg)
                            .border(1.dp, palette.rule)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        if (pair.first.isEmpty()) {
                            Text("key", color = palette.muted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                        BasicTextField(
                            value = pair.first,
                            onValueChange = { params[idx] = it to pair.second },
                            singleLine = true,
                            cursorBrush = SolidColor(palette.brass),
                            textStyle = TextStyle(
                                color = palette.brass,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.62f)
                            .background(palette.bg)
                            .border(1.dp, palette.rule)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        if (pair.second.isEmpty()) {
                            Text("value", color = palette.muted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                        BasicTextField(
                            value = pair.second,
                            onValueChange = { params[idx] = pair.first to it },
                            singleLine = true,
                            cursorBrush = SolidColor(palette.vermilion),
                            textStyle = TextStyle(
                                color = palette.ink,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .tactileMangaClick(
                                fillColor = palette.surfaceAlt,
                                borderColor = palette.rule,
                                shadowColor = palette.hardShadow,
                                cutDp = 5.dp,
                                maxOffset = 2.dp
                            ) {
                                params.add("" to "")
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text("+ PARAM", color = palette.ink, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }

                    Box(
                        modifier = Modifier
                            .tactileMangaClick(
                                fillColor = palette.surfaceAlt,
                                borderColor = palette.rule,
                                shadowColor = palette.hardShadow,
                                cutDp = 5.dp,
                                maxOffset = 2.dp
                            ) {
                                val map = params.toMap().filterKeys { it.isNotBlank() }
                                val built = PrexzyApiClient.buildUrl(path, map)
                                triggerCopy("curl -X $method \"$built\"")
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text("CURL", color = palette.ink, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .tactileMangaClick(
                            fillColor = palette.ink,
                            borderColor = palette.ink,
                            shadowColor = palette.vermilion,
                            cutDp = 7.dp,
                            maxOffset = 3.dp,
                            enabled = !loading
                        ) {
                            scope.launch {
                                loading = true
                                result = null
                                val cleanParams = params
                                    .filter { it.first.isNotBlank() }
                                    .associate { it.first.trim() to it.second }
                                result = PrexzyApiClient.execute(
                                    path = path,
                                    method = method,
                                    params = cleanParams
                                )
                                loading = false
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "SEND",
                        color = palette.bg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }

        if (loading) {
            MechanicalGearLoader()
        }

        result?.let { res ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .mangaPanel(
                        fillColor = palette.surface,
                        borderColor = palette.rule,
                        shadowColor = palette.hardShadow
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HTTP ${res.statusCode} · ${res.latencyMs}ms",
                        color = if (res.ok) palette.brass else palette.vermilion,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HankoStampSeal(visible = copiedSeal)
                        Spacer(modifier = Modifier.width(6.dp))
                        if (res.rawText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .tactileMangaClick(
                                        fillColor = palette.surfaceAlt,
                                        borderColor = palette.rule,
                                        shadowColor = palette.hardShadow,
                                        cutDp = 5.dp,
                                        maxOffset = 2.dp
                                    ) {
                                        triggerCopy(res.rawText)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text("COPY", color = palette.ink, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                            }
                        }
                    }
                }

                if (res.contentType.startsWith("image/") || (res.mediaUrl != null && res.rawText.isBlank())) {
                    AsyncImage(
                        model = res.mediaUrl ?: res.finalUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(palette.bg)
                    )
                } else {
                    Text(
                        text = res.rawText.ifBlank { res.errorMessage ?: "Empty response" },
                        color = palette.ink,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bg)
                            .border(1.dp, palette.rule)
                            .padding(10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
