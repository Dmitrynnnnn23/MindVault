package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicType
import com.example.data.local.TopicWithCounts
import com.example.ui.components.DifficultyMeter
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.TechCard
import com.example.ui.components.TopicTypeBadge
import com.example.ui.components.buttonDepthShadow
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhiteAccent
import com.example.ui.theme.topicTypeColor
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun KnowledgeGraphScreen(
    topics: List<TopicWithCounts>,
    links: List<TopicLinkEntity>,
    isLlmConfigured: Boolean,
    isAutoGraphBusy: Boolean,
    stoicMusicEnabled: Boolean,
    onAutoBuildGraph: (force: Boolean) -> Unit,
    onOpenMusicDialog: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onCreateLink: (sourceId: Long, targetId: Long, label: String) -> Unit,
    onDeleteLink: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterType by remember { mutableStateOf<TopicType?>(null) }
    var selectedTopicId by remember { mutableStateOf<Long?>(null) }
    var showCreateLinkDialogFor by remember { mutableStateOf<Long?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Automatically build knowledge graph edges via LLM whenever LLM is connected
    LaunchedEffect(isLlmConfigured, topics.size) {
        if (isLlmConfigured && topics.size >= 2) {
            onAutoBuildGraph(false)
        }
    }

    val visibleTopics = remember(topics, filterType) {
        if (filterType == null) topics else topics.filter { it.topic.type == filterType }
    }
    val visibleTopicIds = remember(visibleTopics) { visibleTopics.map { it.topic.id }.toSet() }
    val visibleLinks = remember(links, visibleTopicIds) {
        links.filter { it.sourceTopicId in visibleTopicIds && it.targetTopicId in visibleTopicIds }
    }

    val nodePositions = remember { mutableStateMapOf<Long, Offset>() }

    // Compute clean force-directed layout whenever topics/links/size change
    LaunchedEffect(visibleTopics.map { it.topic.id }, visibleLinks.map { it.id }, canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0 || visibleTopics.isEmpty()) return@LaunchedEffect

        val cx = canvasSize.width / 2f
        val cy = canvasSize.height / 2f
        val baseRadius = min(canvasSize.width, canvasSize.height) * 0.30f

        val positions = HashMap<Long, Offset>()
        visibleTopics.forEachIndexed { idx, item ->
            val existing = nodePositions[item.topic.id]
            if (existing != null) {
                positions[item.topic.id] = existing
            } else {
                val angle = (2.0 * Math.PI * idx / visibleTopics.size.coerceAtLeast(1)) - Math.PI / 2.0
                val ring = if (visibleTopics.size == 1) 0f else baseRadius
                positions[item.topic.id] = Offset(
                    x = cx + (ring * cos(angle)).toFloat(),
                    y = cy + (ring * sin(angle)).toFloat()
                )
            }
        }

        // Run lightweight deterministic relaxation iterations
        val ids = visibleTopics.map { it.topic.id }
        val repulsion = 18000f
        val springLength = min(canvasSize.width, canvasSize.height) * 0.26f
        val springStrength = 0.045f
        val gravity = 0.02f

        repeat(45) {
            val forces = ids.associateWith { Offset.Zero }.toMutableMap()
            for (i in ids.indices) {
                for (j in i + 1 until ids.size) {
                    val idA = ids[i]
                    val idB = ids[j]
                    val posA = positions[idA] ?: continue
                    val posB = positions[idB] ?: continue
                    val dx = posA.x - posB.x
                    val dy = posA.y - posB.y
                    val dist = hypot(dx, dy).coerceAtLeast(28f)
                    val force = repulsion / (dist * dist)
                    val fx = (dx / dist) * force
                    val fy = (dy / dist) * force
                    forces[idA] = (forces[idA] ?: Offset.Zero) + Offset(fx, fy)
                    forces[idB] = (forces[idB] ?: Offset.Zero) - Offset(fx, fy)
                }
            }

            for (link in visibleLinks) {
                val posA = positions[link.sourceTopicId] ?: continue
                val posB = positions[link.targetTopicId] ?: continue
                val dx = posB.x - posA.x
                val dy = posB.y - posA.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val delta = (dist - springLength) * springStrength
                val fx = (dx / dist) * delta
                val fy = (dy / dist) * delta
                forces[link.sourceTopicId] = (forces[link.sourceTopicId] ?: Offset.Zero) + Offset(fx, fy)
                forces[link.targetTopicId] = (forces[link.targetTopicId] ?: Offset.Zero) - Offset(fx, fy)
            }

            for (id in ids) {
                val p = positions[id] ?: continue
                val f = (forces[id] ?: Offset.Zero) + Offset((cx - p.x) * gravity, (cy - p.y) * gravity)
                val stepX = f.x.coerceIn(-24f, 24f)
                val stepY = f.y.coerceIn(-24f, 24f)
                positions[id] = Offset(
                    x = (p.x + stepX).coerceIn(72f, (canvasSize.width - 72f).coerceAtLeast(73f)),
                    y = (p.y + stepY).coerceIn(110f, (canvasSize.height - 140f).coerceAtLeast(111f))
                )
            }
        }

        nodePositions.clear()
        nodePositions.putAll(positions)
    }

    val pulseTransition = rememberInfiniteTransition(label = "gap_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val context = LocalContext.current
    val monoTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE
    }
    val labelPaint = remember(monoTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TextPrimary.toArgb()
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
        }
    }
    val edgeLabelPaint = remember(monoTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TextSecondary.toArgb()
            textSize = 23f
            textAlign = Paint.Align.CENTER
            typeface = monoTypeface
        }
    }

    val selectedItem = visibleTopics.firstOrNull { it.topic.id == selectedTopicId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (visibleTopics.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = IndigoAccent.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 48.dp,
                            iconSize = 24.dp
                        )
                        Text(
                            text = if (topics.isEmpty()) "Граф знаний пока пуст" else "Нет узлов для этого фильтра",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Добавьте учебные темы во вкладке «Темы» и соедините их смысловыми связями — здесь появится интерактивная карта ваших знаний.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("knowledge_graph_canvas")
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.55f, 2.5f)
                            panOffset += pan
                        }
                    }
                    .pointerInput(visibleTopics, zoom, panOffset) {
                        detectTapGestures { tapOffset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val graphTap = Offset(
                                x = (tapOffset.x - panOffset.x - cx) / zoom + cx,
                                y = (tapOffset.y - panOffset.y - cy) / zoom + cy
                            )
                            val hit = visibleTopics.minByOrNull { item ->
                                val pos = nodePositions[item.topic.id] ?: Offset(-10000f, -10000f)
                                hypot(pos.x - graphTap.x, pos.y - graphTap.y)
                            }
                            if (hit != null) {
                                val pos = nodePositions[hit.topic.id]
                                val radius = (34f + hit.topic.difficulty * 6f) + 28f
                                if (pos != null && hypot(pos.x - graphTap.x, pos.y - graphTap.y) <= radius) {
                                    selectedTopicId = hit.topic.id
                                } else {
                                    selectedTopicId = null
                                }
                            }
                        }
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                fun toScreen(graphPos: Offset): Offset = Offset(
                    x = (graphPos.x - cx) * zoom + cx + panOffset.x,
                    y = (graphPos.y - cy) * zoom + cy + panOffset.y
                )

                // Engineering background grid
                val gridStep = 64f * zoom
                if (gridStep >= 24f) {
                    val startX = (panOffset.x % gridStep)
                    var gx = startX
                    while (gx < size.width) {
                        drawLine(
                            color = BorderSubtle.copy(alpha = 0.25f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 1f
                        )
                        gx += gridStep
                    }
                    val startY = (panOffset.y % gridStep)
                    var gy = startY
                    while (gy < size.height) {
                        drawLine(
                            color = BorderSubtle.copy(alpha = 0.25f),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1f
                        )
                        gy += gridStep
                    }
                }

                // Draw edges
                visibleLinks.forEach { link ->
                    val pA = nodePositions[link.sourceTopicId] ?: return@forEach
                    val pB = nodePositions[link.targetTopicId] ?: return@forEach
                    val sA = toScreen(pA)
                    val sB = toScreen(pB)
                    val isHighlighted = selectedTopicId == link.sourceTopicId || selectedTopicId == link.targetTopicId
                    val edgeColor = if (isHighlighted) CyanAccent else IndigoAccent.copy(alpha = 0.55f)

                    drawLine(
                        color = edgeColor,
                        start = sA,
                        end = sB,
                        strokeWidth = if (isHighlighted) 3.5f else 2f
                    )

                    // Arrowhead near target node
                    val angle = atan2(sB.y - sA.y, sB.x - sA.x)
                    val arrowOffset = 46f * zoom
                    val tip = Offset(
                        x = sB.x - cos(angle) * arrowOffset,
                        y = sB.y - sin(angle) * arrowOffset
                    )
                    val arrowSize = 14f * zoom.coerceIn(0.8f, 1.4f)
                    val arrowPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(
                            tip.x - arrowSize * cos(angle - 0.45f),
                            tip.y - arrowSize * sin(angle - 0.45f)
                        )
                        lineTo(
                            tip.x - arrowSize * cos(angle + 0.45f),
                            tip.y - arrowSize * sin(angle + 0.45f)
                        )
                        close()
                    }
                    drawPath(arrowPath, color = edgeColor)

                    if (link.relationLabel.isNotBlank() && zoom >= 0.75f) {
                        val mid = Offset((sA.x + sB.x) / 2f, (sA.y + sB.y) / 2f - 8f)
                        drawContext.canvas.nativeCanvas.drawText(
                            link.relationLabel.take(18),
                            mid.x,
                            mid.y,
                            edgeLabelPaint
                        )
                    }
                }

                // Draw nodes
                visibleTopics.forEach { item ->
                    val graphPos = nodePositions[item.topic.id] ?: return@forEach
                    val center = toScreen(graphPos)
                    val baseR = (28f + item.topic.difficulty * 5.5f) * zoom
                    val accent = topicTypeColor(item.topic.type)
                    val isSelected = item.topic.id == selectedTopicId

                    // Pulsating ring if topic has unresolved knowledge gaps
                    if (item.openGapsCount > 0) {
                        drawCircle(
                            color = CoralRedAccent.copy(alpha = 0.24f),
                            radius = baseR * pulseScale,
                            center = center
                        )
                        drawCircle(
                            color = AmberAccent.copy(alpha = 0.85f),
                            radius = baseR + 5f * zoom,
                            center = center,
                            style = Stroke(width = 2.5f)
                        )
                    }

                    // Selection glow
                    if (isSelected) {
                        drawCircle(
                            color = accent.copy(alpha = 0.30f),
                            radius = baseR + 14f * zoom,
                            center = center
                        )
                    }

                    // Node body
                    drawCircle(
                        color = SurfaceElevated,
                        radius = baseR,
                        center = center
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = baseR,
                        center = center
                    )
                    drawCircle(
                        color = if (isSelected) TextPrimary else accent,
                        radius = baseR,
                        center = center,
                        style = Stroke(width = if (isSelected) 4f else 2.5f)
                    )

                    // Difficulty center dot
                    drawCircle(
                        color = accent,
                        radius = (6f + item.topic.difficulty * 1.2f) * zoom,
                        center = center
                    )

                    // Node label
                    val label = if (item.topic.title.length > 20) {
                        item.topic.title.take(19) + "…"
                    } else {
                        item.topic.title
                    }
                    labelPaint.textSize = (28f * zoom).coerceIn(18f, 38f)
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        center.x,
                        center.y + baseR + 30f * zoom,
                        labelPaint
                    )
                }
            }
        }

        // Top overlay: Header + Type filter chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 10.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard.copy(alpha = 0.94f),
                    border = BorderStroke(0.5.dp, DividerHairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 26.dp,
                            iconSize = 14.dp
                        )
                        Text(
                            text = "${visibleTopics.size} узлов · ${visibleLinks.size} связей",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard.copy(alpha = 0.94f),
                        border = BorderStroke(0.5.dp, DividerHairline),
                        modifier = Modifier.buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp)
                    ) {
                        IconButton(
                            onClick = onOpenMusicDialog,
                            modifier = Modifier.testTag("graph_music_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = if (stoicMusicEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                                contentDescription = "Стоическая музыка",
                                tint = if (stoicMusicEnabled) CyanAccent else TextMuted,
                                ringSize = 32.dp,
                                iconSize = 17.dp
                            )
                        }
                    }

                    if (isLlmConfigured && topics.size >= 2) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard.copy(alpha = 0.94f),
                            border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.55f)),
                            modifier = Modifier.buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 8.dp)
                        ) {
                            IconButton(
                                onClick = { onAutoBuildGraph(true) },
                                enabled = !isAutoGraphBusy,
                                modifier = Modifier.testTag("graph_llm_autobuild_button")
                            ) {
                                if (isAutoGraphBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = CyanAccent
                                    )
                                } else {
                                    OutlinedIconRing(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Автопостроение графа через LLM",
                                        tint = CyanAccent,
                                        ringColor = WhiteAccent.copy(alpha = 0.65f),
                                        ringSize = 32.dp,
                                        iconSize = 17.dp
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard.copy(alpha = 0.94f),
                        border = BorderStroke(0.5.dp, DividerHairline),
                        modifier = Modifier.buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                zoom = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier.testTag("graph_reset_camera_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.CenterFocusStrong,
                                contentDescription = "Центрировать граф",
                                tint = TextPrimary,
                                ringSize = 32.dp,
                                iconSize = 17.dp
                            )
                        }
                    }
                    if (topics.size >= 2) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteAccent,
                            modifier = Modifier.buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    showCreateLinkDialogFor = selectedTopicId ?: topics.first().topic.id
                                },
                                modifier = Modifier.testTag("graph_add_link_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.AddLink,
                                    contentDescription = "Добавить связь между темами",
                                    tint = ObsidianBg,
                                    ringColor = ObsidianBg.copy(alpha = 0.35f),
                                    ringSize = 32.dp,
                                    iconSize = 17.dp
                                )
                            }
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 12.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("Все") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.24f),
                            selectedLabelColor = CyanAccent,
                            containerColor = SurfaceCard.copy(alpha = 0.92f),
                            labelColor = TextSecondary
                        )
                    )
                }
                items(TopicType.entries) { type ->
                    val color = topicTypeColor(type)
                    FilterChip(
                        selected = filterType == type,
                        onClick = { filterType = if (filterType == type) null else type },
                        label = { Text(type.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.24f),
                            selectedLabelColor = color,
                            containerColor = SurfaceCard.copy(alpha = 0.92f),
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        // Bottom inspector card for selected node
        AnimatedVisibility(
            visible = selectedItem != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            selectedItem?.let { item ->
                val nodeLinks = visibleLinks.filter {
                    it.sourceTopicId == item.topic.id || it.targetTopicId == item.topic.id
                }
                val topicMap = remember(topics) { topics.associateBy { it.topic.id } }

                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = topicTypeColor(item.topic.type).copy(alpha = 0.7f),
                    containerColor = SurfaceElevated.copy(alpha = 0.96f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TopicTypeBadge(type = item.topic.type)
                        IconButton(onClick = { selectedTopicId = null }) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Скрыть карточку",
                                tint = TextSecondary,
                                ringSize = 30.dp,
                                iconSize = 16.dp
                            )
                        }
                    }
                    Text(
                        text = item.topic.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DifficultyMeter(difficulty = item.topic.difficulty)
                        Text(
                            text = if (item.openGapsCount > 0) "Пробелов: ${item.openGapsCount}" else "Пробелов нет",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.openGapsCount > 0) CoralRedAccent else TextSecondary
                        )
                    }

                    if (nodeLinks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            nodeLinks.take(3).forEach { lnk ->
                                val otherId = if (lnk.sourceTopicId == item.topic.id) lnk.targetTopicId else lnk.sourceTopicId
                                val otherTitle = topicMap[otherId]?.topic?.title ?: return@forEach
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${lnk.relationLabel} → $otherTitle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IndigoAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteLink(lnk.id) }) {
                                        OutlinedIconRing(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Удалить связь",
                                            tint = TextMuted,
                                            ringSize = 28.dp,
                                            iconSize = 15.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCreateLinkDialogFor = item.topic.id },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp),
                            border = BorderStroke(0.75.dp, WhiteAccent.copy(alpha = 0.35f))
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.AddLink,
                                contentDescription = null,
                                tint = TextPrimary,
                                ringSize = 24.dp,
                                iconSize = 14.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Связать", color = TextPrimary)
                        }
                        ElevatedPrimaryButton(
                            onClick = { onOpenTopic(item.topic.id) },
                            modifier = Modifier.weight(1.2f)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = ObsidianBg,
                                ringColor = ObsidianBg.copy(alpha = 0.38f),
                                ringSize = 24.dp,
                                iconSize = 14.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Открыть тему")
                        }
                    }
                }
            }
        }
    }

    showCreateLinkDialogFor?.let { sourceId ->
        val otherTopics: List<TopicEntity> = topics.map { it.topic }.filter { it.id != sourceId }
        AddTopicLinkDialog(
            currentTopicId = sourceId,
            availableTopics = otherTopics,
            onDismiss = { showCreateLinkDialogFor = null },
            onCreateLink = { targetId, label ->
                onCreateLink(sourceId, targetId, label)
                showCreateLinkDialogFor = null
            }
        )
    }
}
