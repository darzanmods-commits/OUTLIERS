package com.outliers.multitools.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HistoryToggleOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.outliers.multitools.R
import com.outliers.multitools.data.Division
import com.outliers.multitools.data.ToolDefinition
import com.outliers.multitools.ui.components.KineticTachometerStrip
import com.outliers.multitools.ui.theme.LocalEraPalette
import com.outliers.multitools.ui.theme.tactileMangaClick
import kotlin.math.abs

@Composable
fun HomeScreen(
    tools: List<ToolDefinition>,
    selectedDivision: Division,
    onSelectDivision: (Division) -> Unit,
    onSelectTool: (ToolDefinition) -> Unit,
    onToggleEra: () -> Unit,
    rawPlaygroundContent: @Composable () -> Unit
) {
    val palette = LocalEraPalette.current
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val gridState = rememberLazyGridState()
    var prevOffset by remember { mutableIntStateOf(0) }
    val scrollEnergy by remember {
        derivedStateOf {
            val current = gridState.firstVisibleItemIndex * 220 + gridState.firstVisibleItemScrollOffset
            val delta = abs(current - prevOffset)
            prevOffset = current
            if (gridState.isScrollInProgress) (delta / 85f).coerceIn(0.25f, 1f) else 0f
        }
    }

    val filteredTools = remember(tools, selectedDivision, searchQuery) {
        tools.filter { tool ->
            val matchDiv = selectedDivision == Division.ALL || tool.division == selectedDivision
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                tool.title.lowercase().contains(q) ||
                tool.specTag.lowercase().contains(q) ||
                tool.variants.any { it.label.lowercase().contains(q) }
            matchDiv && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
    ) {
        // ==================== MINIMALIST EDITORIAL TOP BAR ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.brand_crest),
                    contentDescription = "Multi Tools",
                    modifier = Modifier
                        .size(36.dp)
                        .border(1.dp, palette.rule)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MULTI TOOLS",
                            color = palette.ink,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(palette.vermilion)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "東京萬",
                                color = palette.bg.takeIf { !palette.isLight } ?: palette.surface,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Right Minimal Actions: Search + Era Flip (05 / 17)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .tactileMangaClick(
                            fillColor = if (searchOpen) palette.vermilion else palette.surface,
                            borderColor = palette.rule,
                            shadowColor = palette.hardShadow,
                            cutDp = 7.dp,
                            maxOffset = 2.dp
                        ) {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = if (searchOpen) palette.surface else palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .tactileMangaClick(
                            fillColor = palette.surface,
                            borderColor = palette.rule,
                            shadowColor = palette.hardShadow,
                            accentCorner = palette.vermilion,
                            cutDp = 7.dp,
                            maxOffset = 2.dp,
                            onClick = onToggleEra
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HistoryToggleOff,
                        contentDescription = "Era",
                        tint = palette.vermilion,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "'${palette.eraCode}",
                        color = palette.ink,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // ==================== EXPANDABLE SEARCH BAR ====================
        AnimatedVisibility(
            visible = searchOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .background(palette.surface)
                    .border(1.25.dp, palette.ink)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "FILTER TOOL...",
                        color = palette.muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        letterSpacing = 1.5.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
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

        // ==================== DIVISION RAIL ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Division.entries.forEach { div ->
                val selected = div == selectedDivision
                Row(
                    modifier = Modifier
                        .tactileMangaClick(
                            fillColor = if (selected) palette.ink else palette.surface,
                            borderColor = if (selected) palette.ink else palette.rule,
                            shadowColor = if (selected) palette.vermilion else palette.hardShadow,
                            cutDp = 7.dp,
                            maxOffset = 2.dp
                        ) {
                            onSelectDivision(div)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = div.kanji,
                        color = if (selected) palette.vermilion else palette.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = div.shortTitle,
                        color = if (selected) palette.bg else palette.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // ==================== BODY: RAW PLAYGROUND OR MANGA TOOL GRID ====================
        if (selectedDivision == Division.RAW) {
            Box(modifier = Modifier.fillMaxSize()) {
                rawPlaygroundContent()
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(2) }) {
                    KineticTachometerStrip(
                        scrollEnergy = scrollEnergy,
                        divisionKanji = "${selectedDivision.kanji}隊",
                        divisionIndexLabel = "DIV // ${selectedDivision.code}",
                        toolCount = filteredTools.size
                    )
                }

                itemsIndexed(
                    items = filteredTools,
                    key = { _, t -> t.id }
                ) { index, tool ->
                    StaggeredMangaToolCard(
                        tool = tool,
                        columnParity = index % 2,
                        onClick = { onSelectTool(tool) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StaggeredMangaToolCard(
    tool: ToolDefinition,
    columnParity: Int,
    onClick: () -> Unit
) {
    val palette = LocalEraPalette.current
    val enterAnim = remember(tool.id) { Animatable(0f) }

    LaunchedEffect(tool.id) {
        enterAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.74f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val slideX = (1f - enterAnim.value) * if (columnParity == 0) -26f else 26f
    val slideY = (1f - enterAnim.value) * if (columnParity == 0) 18f else 32f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .graphicsLayer {
                alpha = enterAnim.value
                translationX = slideX
                translationY = slideY
            }
            .tactileMangaClick(
                fillColor = palette.surface,
                borderColor = palette.rule,
                shadowColor = palette.hardShadow,
                accentCorner = if (columnParity == 0) palette.vermilion else palette.brass,
                cutDp = 12.dp,
                maxOffset = 3.dp,
                halftone = true,
                onClick = onClick
            )
            .padding(13.dp)
    ) {
        // Cropped Oversized Background Kanji Stamp
        Text(
            text = tool.kanji,
            color = palette.ink.copy(alpha = if (palette.isLight) 0.06f else 0.055f),
            fontSize = 54.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = 10.dp)
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Index + Crisp Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tool.indexNum,
                    color = palette.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = if (columnParity == 0) palette.vermilion else palette.brass,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Bottom Minimal Title + Spec Tag (Zero Paragraph Clutter!)
            Column {
                Text(
                    text = tool.title,
                    color = palette.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tool.specTag,
                    color = palette.muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp,
                    maxLines = 1
                )
            }
        }
    }
}
