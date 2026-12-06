package com.outliers.multitools.ui.screens

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.outliers.multitools.data.EngineVariant
import com.outliers.multitools.data.OutputKind
import com.outliers.multitools.data.ToolDefinition
import com.outliers.multitools.network.ApiCallResult
import com.outliers.multitools.network.PrexzyApiClient
import com.outliers.multitools.ui.components.HankoStampSeal
import com.outliers.multitools.ui.components.MechanicalGearLoader
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.mangaPanel
import com.outliers.multitools.ui.theme.tactileMangaClick
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.sin

private data class ChatEntry(
    val isUser: Boolean,
    val text: String,
    val meta: String
)

@Composable
fun ToolDetailScreen(
    tool: ToolDefinition,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val palette = LocalEraPalette.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var activeVariant by remember(tool.id) { mutableStateOf(tool.variants.first()) }
    val fieldValues = remember(tool.id) {
        mutableStateMapOf<String, String>().apply {
            tool.inputs.forEach { put(it.key, it.defaultValue) }
        }
    }

    var loading by remember(tool.id) { mutableStateOf(false) }
    var result by remember(tool.id) { mutableStateOf<ApiCallResult?>(null) }
    var showRawJson by remember(tool.id) { mutableStateOf(false) }
    var copiedSeal by remember { mutableStateOf(false) }

    val chatHistory = remember(tool.id) { mutableStateListOf<ChatEntry>() }
    var chatDraft by remember(tool.id) { mutableStateOf("") }

    fun copyWithStamp(txt: String) {
        clipboard.setText(AnnotatedString(txt))
        copiedSeal = true
        scope.launch {
            delay(1100)
            copiedSeal = false
        }
    }

    fun openExternal(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun executeTool(variant: EngineVariant = activeVariant) {
        scope.launch {
            loading = true
            result = null
            val queryMap = LinkedHashMap<String, String>()
            queryMap.putAll(variant.staticParams)
            if (variant.paramMap.isNotEmpty()) {
                variant.paramMap.forEach { (inputKey, apiParam) ->
                    val v = fieldValues[inputKey].orEmpty()
                    if (v.isNotBlank()) queryMap[apiParam] = v
                }
            }
            result = PrexzyApiClient.execute(
                path = variant.path,
                method = "GET",
                params = queryMap,
                directMediaHint = variant.directMedia
            )
            loading = false
        }
    }

    fun sendChat(messageText: String) {
        val msg = messageText.trim()
        if (msg.isEmpty() || loading) return
        chatHistory.add(ChatEntry(isUser = true, text = msg, meta = "YOU"))
        chatDraft = ""
        scope.launch {
            loading = true
            val paramKey = activeVariant.paramMap["prompt"] ?: "prompt"
            val res = PrexzyApiClient.execute(
                path = activeVariant.path,
                method = "GET",
                params = mapOf(paramKey to msg)
            )
            loading = false
            val reply = res.json?.let { j ->
                j.optString("response").takeIf { it.isNotBlank() }
                    ?: j.optString("result").takeIf { it.isNotBlank() }
                    ?: j.optString("answer").takeIf { it.isNotBlank() }
            } ?: res.errorMessage ?: "No response."
            chatHistory.add(
                ChatEntry(
                    isUser = false,
                    text = reply,
                    meta = "${activeVariant.label.uppercase()} · ${res.latencyMs}ms"
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ==================== TOP BAR ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .tactileMangaClick(
                            fillColor = palette.surface,
                            borderColor = palette.rule,
                            shadowColor = palette.hardShadow,
                            cutDp = 7.dp,
                            maxOffset = 2.dp,
                            onClick = onBack
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "${tool.indexNum} // ${tool.division.shortTitle}",
                        color = palette.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tool.title,
                        color = palette.ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HankoStampSeal(visible = copiedSeal)

                if (result?.rawText?.isNotBlank() == true) {
                    Box(
                        modifier = Modifier
                            .tactileMangaClick(
                                fillColor = if (showRawJson) palette.vermilion else palette.surface,
                                borderColor = palette.rule,
                                shadowColor = palette.hardShadow,
                                cutDp = 6.dp,
                                maxOffset = 2.dp
                            ) {
                                showRawJson = !showRawJson
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (showRawJson) "VISUAL" else "JSON",
                            color = if (showRawJson) palette.onAccent else palette.ink,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ==================== ENGINE VARIANT RAIL ====================
        if (tool.variants.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tool.variants.forEach { v ->
                    val selected = v.id == activeVariant.id
                    Box(
                        modifier = Modifier
                            .tactileMangaClick(
                                fillColor = if (selected) palette.ink else palette.surface,
                                borderColor = if (selected) palette.ink else palette.rule,
                                shadowColor = if (selected) palette.vermilion else palette.hardShadow,
                                cutDp = 6.dp,
                                maxOffset = 2.dp
                            ) {
                                activeVariant = v
                                result = null
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = v.label.uppercase(),
                            color = if (selected) palette.bg else palette.ink,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }

        // ==================== DEDICATED MULTI-TURN CHAT OR FORM + OUTPUT ====================
        if (tool.outputKind == OutputKind.CHAT) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Quick Presets Row
                if (tool.presets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tool.presets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .tactileMangaClick(
                                        fillColor = palette.surfaceAlt,
                                        borderColor = palette.rule,
                                        shadowColor = palette.hardShadow,
                                        cutDp = 5.dp,
                                        maxOffset = 2.dp
                                    ) {
                                        preset.values["prompt"]?.let { sendChat(it) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    color = palette.ink,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Messages Scroll Area
                val chatScroll = rememberScrollState()
                LaunchedEffect(chatHistory.size, loading) {
                    chatScroll.animateScrollTo(chatScroll.maxValue)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(chatScroll)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (chatHistory.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeVariant.label.uppercase(),
                                color = palette.muted.copy(alpha = 0.45f),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp
                            )
                        }
                    }

                    chatHistory.forEach { entry ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (entry.isUser) Alignment.End else Alignment.Start
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .mangaPanel(
                                        fillColor = if (entry.isUser) palette.surfaceAlt else palette.surface,
                                        borderColor = if (entry.isUser) palette.vermilion else palette.rule,
                                        shadowColor = palette.hardShadow,
                                        cutDp = 9.dp,
                                        shadowOffsetDp = 2.dp
                                    )
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.meta,
                                        color = if (entry.isUser) palette.vermilion else palette.brass,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!entry.isUser) {
                                        Box(
                                            modifier = Modifier
                                                .tactileMangaClick(
                                                    fillColor = palette.bg,
                                                    borderColor = palette.rule,
                                                    shadowColor = palette.hardShadow,
                                                    cutDp = 4.dp,
                                                    maxOffset = 1.dp
                                                ) {
                                                    copyWithStamp(entry.text)
                                                }
                                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "COPY",
                                                color = palette.ink,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = entry.text,
                                    color = palette.ink,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }

                    if (loading) {
                        MechanicalGearLoader()
                    }
                }

                // Bottom Chat Composer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .border(1.dp, palette.rule)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(palette.bg)
                            .border(1.dp, palette.rule)
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        if (chatDraft.isEmpty()) {
                            Text(
                                text = "MESSAGE...",
                                color = palette.muted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                        BasicTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it },
                            maxLines = 4,
                            cursorBrush = SolidColor(palette.vermilion),
                            textStyle = TextStyle(color = palette.ink, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .tactileMangaClick(
                                fillColor = palette.vermilion,
                                borderColor = palette.ink,
                                shadowColor = palette.hardShadow,
                                cutDp = 7.dp,
                                maxOffset = 2.dp,
                                enabled = !loading && chatDraft.isNotBlank()
                            ) {
                                sendChat(chatDraft)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send",
                            tint = palette.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            // ==================== STANDARD TOOL EXECUTION SCROLL ====================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Input Panel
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
                    // Quick Preset Chips
                    if (tool.presets.isNotEmpty() && activeVariant.paramMap.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tool.presets.forEach { p ->
                                Box(
                                    modifier = Modifier
                                        .tactileMangaClick(
                                            fillColor = palette.surfaceAlt,
                                            borderColor = palette.rule,
                                            shadowColor = palette.hardShadow,
                                            cutDp = 5.dp,
                                            maxOffset = 2.dp
                                        ) {
                                            p.values.forEach { (k, v) -> fieldValues[k] = v }
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = p.label,
                                        color = palette.ink,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    // Input Fields (Hidden automatically if variant requires zero query params, e.g. Live Scores)
                    if (activeVariant.paramMap.isNotEmpty()) {
                        tool.inputs.forEach { spec ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = spec.label,
                                    color = palette.muted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = if (spec.multiline) 88.dp else 42.dp)
                                        .background(palette.bg)
                                        .border(1.dp, palette.rule)
                                        .padding(10.dp)
                                ) {
                                    val cur = fieldValues[spec.key].orEmpty()
                                    if (cur.isEmpty()) {
                                        Text(
                                            text = spec.hint,
                                            color = palette.muted.copy(alpha = 0.6f),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = cur,
                                        onValueChange = { fieldValues[spec.key] = it },
                                        singleLine = !spec.multiline,
                                        cursorBrush = SolidColor(palette.vermilion),
                                        textStyle = TextStyle(
                                            color = palette.ink,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 13.sp
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Execute Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .tactileMangaClick(
                                    fillColor = palette.vermilion,
                                    borderColor = palette.ink,
                                    shadowColor = palette.hardShadow,
                                    cutDp = 8.dp,
                                    maxOffset = 3.dp,
                                    enabled = !loading
                                ) {
                                    executeTool()
                                }
                                .padding(horizontal = 24.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "RUN",
                                color = palette.onAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }

                if (loading) {
                    MechanicalGearLoader()
                }

                result?.let { res ->
                    ToolOutputSection(
                        tool = tool,
                        variant = activeVariant,
                        res = res,
                        showRawJson = showRawJson,
                        onCopy = ::copyWithStamp,
                        onOpenUrl = ::openExternal
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ToolOutputSection(
    tool: ToolDefinition,
    variant: EngineVariant,
    res: ApiCallResult,
    showRawJson: Boolean,
    onCopy: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalEraPalette.current

    if (!res.ok) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .mangaPanel(
                    fillColor = palette.surface,
                    borderColor = palette.vermilion,
                    shadowColor = palette.hardShadow
                )
                .padding(14.dp)
        ) {
            Text(
                text = res.errorMessage ?: "Request failed",
                color = palette.vermilion,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        return
    }

    if (showRawJson && res.rawText.isNotBlank()) {
        RawTerminalCard(
            header = "HTTP ${res.statusCode} · ${res.latencyMs}ms",
            body = res.rawText,
            onCopy = onCopy
        )
        return
    }

    val json = res.json

    // 1. Direct Image / AI Art / Card Lab / QR / Emoji Mashup
    val imageTarget = if (
        res.contentType.startsWith("image/") ||
        tool.outputKind == OutputKind.IMAGE ||
        tool.outputKind == OutputKind.EMOJI_FUSION ||
        (tool.outputKind == OutputKind.LOGO_GRID && variant.id != "pack24")
    ) {
        res.mediaUrl ?: res.finalUrl
    } else null

    if (imageTarget != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .mangaPanel(
                    fillColor = palette.surface,
                    borderColor = palette.rule,
                    shadowColor = palette.hardShadow,
                    accentCorner = palette.brass
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${res.latencyMs}ms",
                color = palette.muted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            AsyncImage(
                model = imageTarget,
                contentDescription = tool.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(palette.bg)
                    .border(1.dp, palette.rule)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionChip("COPY URL") { onCopy(imageTarget) }
                Spacer(modifier = Modifier.width(8.dp))
                ActionChip("OPEN / SAVE", primary = true) { onOpenUrl(imageTarget) }
            }
        }
        return
    }

    // 2. Native Audio Player + Canvas Equalizer (TTS)
    if (tool.outputKind == OutputKind.AUDIO) {
        val streamUrl = res.mediaUrl ?: res.finalUrl
        NativeAudioPlayerCard(
            streamUrl = streamUrl,
            latencyMs = res.latencyMs,
            onOpenUrl = onOpenUrl
        )
        return
    }

    // 3. 24x Flaming Logo Grid
    if (tool.outputKind == OutputKind.LOGO_GRID && json != null) {
        val items = PrexzyApiClient.jsonArrayToList(json.optJSONArray("data"))
        if (items.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            val img = item.optString("image")
                            val title = item.optString("title")
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .tactileMangaClick(
                                        fillColor = palette.surface,
                                        borderColor = palette.rule,
                                        shadowColor = palette.hardShadow,
                                        cutDp = 8.dp,
                                        maxOffset = 2.dp
                                    ) {
                                        if (img.isNotBlank()) onOpenUrl(img)
                                    }
                                    .padding(8.dp)
                            ) {
                                AsyncImage(
                                    model = img,
                                    contentDescription = title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp)
                                        .background(palette.bg)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = title,
                                    color = palette.ink,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            return
        }
    }

    // 4. 35+ Unicode Font Wall
    if (tool.outputKind == OutputKind.FONT_WALL && json != null) {
        val styles = PrexzyApiClient.jsonArrayToList(json.optJSONArray("styles"))
        if (styles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                styles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { st ->
                            val styled = st.optString("styled_text")
                            val name = st.optString("style_name")
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .tactileMangaClick(
                                        fillColor = palette.surface,
                                        borderColor = palette.rule,
                                        shadowColor = palette.hardShadow,
                                        cutDp = 7.dp,
                                        maxOffset = 2.dp
                                    ) {
                                        onCopy(styled)
                                    }
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = name.uppercase(),
                                    color = palette.muted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = styled,
                                    color = palette.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            return
        }
    }

    // 5. Downloader (YouTube / TikTok / GitHub ZIP)
    if (tool.outputKind == OutputKind.DOWNLOADER && json != null) {
        val info = json.optJSONObject("info") ?: json.optJSONObject("data") ?: JSONObject()
        val title = info.optString("title").ifBlank { json.optString("title", "STREAM READY") }
        val thumb = info.optString("thumbnail").ifBlank { info.optString("cover") }
        val dlUrl = json.optString("download_url")
            .ifBlank { info.optString("play") }
            .ifBlank { info.optString("hdplay") }
            .ifBlank { res.mediaUrl.orEmpty() }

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
            if (thumb.isNotBlank()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .border(1.dp, palette.rule)
                )
            }
            Text(
                text = title,
                color = palette.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
            if (dlUrl.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChip("DOWNLOAD", primary = true) { onOpenUrl(dlUrl) }
                    ActionChip("COPY LINK") { onCopy(dlUrl) }
                }
            }
        }
        return
    }

    // 6. Translator & Shortener
    if ((tool.outputKind == OutputKind.TRANSLATION || tool.outputKind == OutputKind.SHORTENER) && json != null) {
        val mainOut = json.optString("translated_text")
            .ifBlank { json.optString("short_url") }
            .ifBlank { json.optString("detected_language") }
            .ifBlank { json.optString("language") }

        if (mainOut.isNotBlank()) {
            RawTerminalCard(
                header = "${variant.label.uppercase()} · ${res.latencyMs}ms",
                body = mainOut,
                onCopy = onCopy,
                openUrl = mainOut.takeIf { it.startsWith("http") }?.let { { onOpenUrl(it) } }
            )
            return
        }
    }

    // 7. Compiler / Code Sensei / Obfuscator
    if (tool.outputKind == OutputKind.TERMINAL && json != null) {
        val codeOut = json.optString("output")
            .ifBlank { json.optString("explanation") }
            .ifBlank { json.optString("result") }
            .ifBlank { json.optString("response") }

        if (codeOut.isNotBlank()) {
            RawTerminalCard(
                header = "${variant.label.uppercase()} · ${res.latencyMs}ms",
                body = codeOut,
                onCopy = onCopy
            )
            return
        }
    }

    // 8. Stalker (GitHub / TikTok)
    if (tool.outputKind == OutputKind.STALKER && json != null) {
        val dataObj = json.optJSONObject("data")
        val ghProfile = dataObj?.optJSONObject("profile")
        if (ghProfile != null) {
            val repos = PrexzyApiClient.jsonArrayToList(dataObj.optJSONArray("pinnedRepos"))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .mangaPanel(palette.surface, palette.rule, palette.hardShadow, palette.brass)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = ghProfile.optString("avatar"),
                        contentDescription = null,
                        modifier = Modifier
                            .size(58.dp)
                            .border(1.5.dp, palette.ink)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = ghProfile.optString("name").ifBlank { ghProfile.optString("username") },
                            color = palette.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        val stats = ghProfile.optJSONObject("stats")
                        Text(
                            text = "${stats?.optInt("followers") ?: 0} FLW · ${stats?.optInt("publicRepos") ?: 0} REPOS",
                            color = palette.vermilion,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                repos.take(4).forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bg)
                            .border(1.dp, palette.rule)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = r.optString("name"),
                                color = palette.ink,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = r.optString("description"),
                                color = palette.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "★ ${r.optInt("stars")}",
                            color = palette.brass,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            return
        } else if (dataObj != null && dataObj.has("username")) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .mangaPanel(palette.surface, palette.rule, palette.hardShadow, palette.vermilion)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "@${dataObj.optString("username")}",
                    color = palette.ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${dataObj.optLong("followers")} FOLLOWERS · ${dataObj.optLong("likes")} LIKES",
                    color = palette.vermilion,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                val bio = dataObj.optString("bio")
                if (bio.isNotBlank()) {
                    Text(text = bio, color = palette.muted, fontSize = 12.sp)
                }
            }
            return
        }
    }

    // 9. Manga / YT Search / Lyrics / PlayStore
    if (tool.outputKind == OutputKind.MANGA_LIST && json != null) {
        val lyrObj = json.optJSONObject("data")?.takeIf { it.has("lyrics") }
        if (lyrObj != null) {
            RawTerminalCard(
                header = "${lyrObj.optString("title")} · ${lyrObj.optString("artist")}",
                body = lyrObj.optString("syncedLyrics").ifBlank { lyrObj.optString("lyrics") },
                onCopy = onCopy
            )
            return
        }

        val arr = PrexzyApiClient.jsonArrayToList(json.optJSONArray("data"))
        if (arr.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                arr.take(10).forEach { item ->
                    val title = item.optString("title")
                    val sub = item.optString("latestChapterTitle")
                        .ifBlank { item.optString("channel") }
                        .ifBlank { item.optString("dev") }
                    val link = item.optString("link")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileMangaClick(
                                fillColor = palette.surface,
                                borderColor = palette.rule,
                                shadowColor = palette.hardShadow,
                                cutDp = 7.dp,
                                maxOffset = 2.dp
                            ) {
                                if (link.startsWith("http")) onOpenUrl(link) else onCopy(title)
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = palette.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2
                            )
                            if (sub.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = sub,
                                    color = palette.vermilion,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        if (link.startsWith("http")) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = palette.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            return
        }
    }

    // 10. Weather / Live Football / Free Games
    if (tool.outputKind == OutputKind.WEATHER_SPORTS && json != null) {
        val w = json.optJSONObject("data")?.takeIf { it.has("currentTemp") }
        if (w != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .mangaPanel(palette.surface, palette.rule, palette.hardShadow, palette.brass)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${w.optString("location").uppercase()} · ${w.optString("country")}",
                    color = palette.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Text(
                    text = w.optString("currentTemp"),
                    color = palette.ink,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${w.optString("weather").uppercase()} · HUM ${w.optString("humidity")} · WIND ${w.optString("windSpeed")}",
                    color = palette.vermilion,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            return
        }

        val leagues = PrexzyApiClient.jsonArrayToList(json.optJSONArray("data"))
        if (leagues.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                leagues.take(5).forEach { comp ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mangaPanel(palette.surface, palette.rule, palette.hardShadow)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = comp.optString("competition").uppercase(),
                            color = palette.vermilion,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        val matches = PrexzyApiClient.jsonArrayToList(comp.optJSONArray("matches"))
                        matches.take(4).forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${m.optString("homeTeam")} vs ${m.optString("awayTeam")}",
                                    color = palette.ink,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val hs = m.opt("homeScore")?.takeIf { it != JSONObject.NULL } ?: "-"
                                val ascore = m.opt("awayScore")?.takeIf { it != JSONObject.NULL } ?: "-"
                                Text(
                                    text = "$hs : $ascore",
                                    color = palette.brass,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            return
        }
    }

    // Fallback Formatted Output
    RawTerminalCard(
        header = "HTTP ${res.statusCode} · ${res.latencyMs}ms",
        body = res.rawText,
        onCopy = onCopy
    )
}

@Composable
private fun NativeAudioPlayerCard(
    streamUrl: String,
    latencyMs: Long,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalEraPalette.current
    var isPlaying by remember(streamUrl) { mutableStateOf(false) }
    val playerRef = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(streamUrl) {
        onDispose {
            playerRef.value?.runCatching {
                stop()
                release()
            }
            playerRef.value = null
        }
    }

    fun toggleAudio() {
        if (isPlaying) {
            playerRef.value?.runCatching { pause() }
            isPlaying = false
        } else {
            runCatching {
                val mp = playerRef.value ?: MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(streamUrl)
                    setOnPreparedListener {
                        it.start()
                        isPlaying = true
                    }
                    setOnCompletionListener {
                        isPlaying = false
                    }
                    prepareAsync()
                }
                if (playerRef.value != null) {
                    mp.start()
                    isPlaying = true
                } else {
                    playerRef.value = mp
                }
            }.onFailure {
                onOpenUrl(streamUrl)
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "eq")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .mangaPanel(palette.surface, palette.rule, palette.hardShadow, palette.vermilion)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .tactileMangaClick(
                            fillColor = palette.vermilion,
                            borderColor = palette.ink,
                            shadowColor = palette.hardShadow,
                            cutDp = 7.dp,
                            maxOffset = 2.dp,
                            onClick = ::toggleAudio
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = "Play",
                        tint = palette.onAccent
                    )
                }

                Canvas(modifier = Modifier.size(width = 130.dp, height = 32.dp)) {
                    val bars = 14
                    val barW = size.width / (bars * 1.6f)
                    for (i in 0 until bars) {
                        val amp = if (isPlaying) {
                            0.25f + 0.72f * kotlin.math.abs(sin(phase + i * 0.55f))
                        } else {
                            0.22f
                        }
                        val h = size.height * amp
                        drawRect(
                            color = if (i % 3 == 0) palette.vermilion else palette.ink,
                            topLeft = Offset(i * barW * 1.6f, size.height - h),
                            size = Size(barW, h)
                        )
                    }
                }
            }

            ActionChip("SAVE") { onOpenUrl(streamUrl) }
        }

        Text(
            text = "VOICE STREAM · ${latencyMs}ms",
            color = palette.muted,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun RawTerminalCard(
    header: String,
    body: String,
    onCopy: (String) -> Unit,
    openUrl: (() -> Unit)? = null
) {
    val palette = LocalEraPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .mangaPanel(palette.surface, palette.rule, palette.hardShadow, palette.brass)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = header,
                color = palette.brass,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (openUrl != null) {
                    ActionChip("OPEN", primary = true, onClick = openUrl)
                }
                ActionChip("COPY") { onCopy(body) }
            }
        }
        Text(
            text = body,
            color = palette.ink,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bg)
                .border(1.dp, palette.rule)
                .padding(12.dp)
        )
    }
}

@Composable
private fun ActionChip(
    label: String,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalEraPalette.current
    Box(
        modifier = Modifier
            .tactileMangaClick(
                fillColor = if (primary) palette.ink else palette.surfaceAlt,
                borderColor = palette.rule,
                shadowColor = if (primary) palette.vermilion else palette.hardShadow,
                cutDp = 5.dp,
                maxOffset = 2.dp,
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (primary) palette.bg else palette.ink,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}
