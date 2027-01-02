package com.example.ui.screens

import android.graphics.Paint
import android.graphics.RectF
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.data.local.TopicWithCounts
import com.example.data.preferences.StudyCategory
import com.example.ui.components.DifficultyMeter
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.StudyIconCatalog
import com.example.ui.components.TechCard
import com.example.ui.components.TopicTypeBadge
import com.example.ui.components.buttonDepthShadow
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.resolveTopicCategory
import com.example.ui.components.resolveTopicCategoryName
import com.example.ui.components.resolveTopicIcon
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private data class EdgeLabelPlacement(
    val text: String,
    val anchorX: Float,
    val anchorY: Float,
    val normalX: Float,
    val normalY: Float,
    val isHighlighted: Boolean,
    val borderColor: Color
)

private data class AutoLayoutResult(
    val positions: Map<Long, Offset>,
    val fitZoom: Float,
    val fitPan: Offset
)

/**
 * Connected-component force-directed Auto Layout with guaranteed node clearance,
 * shelf-packed clusters, organized singleton grid, and automatic viewport fitting.
 */
private fun computeCleanGraphAutoLayout(
    topics: List<TopicWithCounts>,
    links: List<TopicLinkEntity>,
    canvasSize: IntSize
): AutoLayoutResult {
    if (topics.isEmpty() || canvasSize.width <= 0 || canvasSize.height <= 0) {
        return AutoLayoutResult(emptyMap(), 1f, Offset.Zero)
    }

    val ids = topics.map { it.topic.id }
    val idSet = ids.toSet()
    val adj = HashMap<Long, MutableSet<Long>>(ids.size)
    ids.forEach { adj[it] = LinkedHashSet() }
    links.forEach { l ->
        if (l.sourceTopicId in idSet && l.targetTopicId in idSet && l.sourceTopicId != l.targetTopicId) {
            adj[l.sourceTopicId]?.add(l.targetTopicId)
            adj[l.targetTopicId]?.add(l.sourceTopicId)
        }
    }

    // 1. Decompose into connected components via BFS
    val visited = HashSet<Long>(ids.size)
    val linkedComponents = mutableListOf<List<Long>>()
    val singletons = mutableListOf<Long>()

    for (id in ids) {
        if (id in visited) continue
        val comp = mutableListOf<Long>()
        val queue = ArrayDeque<Long>()
        queue.add(id)
        visited.add(id)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            comp.add(curr)
            adj[curr].orEmpty().forEach { nb ->
                if (nb !in visited) {
                    visited.add(nb)
                    queue.add(nb)
                }
            }
        }
        if (comp.size == 1) {
            singletons.add(comp.first())
        } else {
            // Order highest-degree hubs first for deterministic, balanced seeding
            comp.sortByDescending { adj[it]?.size ?: 0 }
            linkedComponents.add(comp)
        }
    }
    linkedComponents.sortByDescending { it.size }

    data class ClusterBox(
        val coords: Map<Long, Offset>,
        val width: Float,
        val height: Float
    )

    val idealK = 265f
    val minClearanceX = 235f
    val minClearanceY = 195f

    // 2. Run Fruchterman-Reingold + hard overlap elimination independently per cluster
    val laidOutClusters = linkedComponents.map { comp ->
        val n = comp.size
        val compSet = comp.toSet()
        val compEdges = links.filter {
            it.sourceTopicId in compSet && it.targetTopicId in compSet && it.sourceTopicId != it.targetTopicId
        }
        val pos = HashMap<Long, Offset>(n)

        if (n == 2) {
            pos[comp[0]] = Offset(-155f, 0f)
            pos[comp[1]] = Offset(155f, 0f)
        } else {
            // Place highest-degree hub at center if degree >= 3, others on a generous golden-angle spiral / ring
            val hasCenterHub = (adj[comp.first()]?.size ?: 0) >= 3 && n >= 4
            val ringNodes = if (hasCenterHub) comp.drop(1) else comp
            if (hasCenterHub) {
                pos[comp.first()] = Offset.Zero
            }
            val baseR = max(195f, idealK * sqrt(n.toFloat()) * 0.62f)
            ringNodes.forEachIndexed { idx, nodeId ->
                val angle = (2.0 * Math.PI * idx / ringNodes.size.coerceAtLeast(1)) - Math.PI / 2.0
                val ringScale = if (ringNodes.size > 8 && idx % 2 == 1) 1.38f else 1.0f
                pos[nodeId] = Offset(
                    x = (baseR * ringScale * cos(angle)).toFloat(),
                    y = (baseR * ringScale * sin(angle)).toFloat()
                )
            }

            // Simulated annealing Fruchterman-Reingold force layout
            val iterations = 130
            for (iter in 0 until iterations) {
                val progress = iter.toFloat() / iterations.toFloat()
                val temp = 76f * (1f - progress) + 2f
                val disp = HashMap<Long, Offset>(n)
                comp.forEach { disp[it] = Offset.Zero }

                // Repulsive forces between all pairs
                for (i in 0 until n) {
                    val u = comp[i]
                    val pu = pos[u] ?: continue
                    for (j in i + 1 until n) {
                        val v = comp[j]
                        val pv = pos[v] ?: continue
                        var dx = pu.x - pv.x
                        var dy = pu.y - pv.y
                        var dist = hypot(dx, dy)
                        if (dist < 1f) {
                            dx = ((i + 1) * 7 % 11 - 5).toFloat().takeIf { it != 0f } ?: 3f
                            dy = ((j + 1) * 5 % 11 - 5).toFloat().takeIf { it != 0f } ?: -3f
                            dist = hypot(dx, dy)
                        }
                        var repForce = (idealK * idealK) / dist
                        // Strong anti-clumping push whenever nodes get too close
                        if (dist < minClearanceX) {
                            repForce += (minClearanceX - dist) * 2.6f
                        }
                        val fx = (dx / dist) * repForce
                        val fy = (dy / dist) * repForce
                        disp[u] = (disp[u] ?: Offset.Zero) + Offset(fx, fy)
                        disp[v] = (disp[v] ?: Offset.Zero) - Offset(fx, fy)
                    }
                }

                // Attractive spring forces along edges
                for (edge in compEdges) {
                    val pu = pos[edge.sourceTopicId] ?: continue
                    val pv = pos[edge.targetTopicId] ?: continue
                    val dx = pv.x - pu.x
                    val dy = pv.y - pu.y
                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                    val attForce = (dist * dist) / (idealK * 1.18f)
                    val fx = (dx / dist) * attForce
                    val fy = (dy / dist) * attForce
                    disp[edge.sourceTopicId] = (disp[edge.sourceTopicId] ?: Offset.Zero) + Offset(fx, fy)
                    disp[edge.targetTopicId] = (disp[edge.targetTopicId] ?: Offset.Zero) - Offset(fx, fy)
                }

                // Gentle gravity toward cluster origin + apply temperature-clamped step
                for (u in comp) {
                    val p = pos[u] ?: continue
                    val d = (disp[u] ?: Offset.Zero) + Offset(-p.x * 0.014f, -p.y * 0.014f)
                    val mag = hypot(d.x, d.y).coerceAtLeast(0.001f)
                    val step = min(mag, temp)
                    pos[u] = Offset(p.x + (d.x / mag) * step, p.y + (d.y / mag) * step)
                }
            }

            // Deterministic overlap elimination (anisotropic clearance for wide Russian node titles)
            repeat(28) {
                var movedAny = false
                for (i in 0 until n) {
                    val u = comp[i]
                    val pu = pos[u] ?: continue
                    for (j in i + 1 until n) {
                        val v = comp[j]
                        val pv = pos[v] ?: continue
                        val dx = pu.x - pv.x
                        val dy = pu.y - pv.y
                        val nxNorm = dx / minClearanceX
                        val nyNorm = dy / minClearanceY
                        val ellipDist = hypot(nxNorm, nyNorm)
                        if (ellipDist < 1.0f) {
                            movedAny = true
                            val safeDist = ellipDist.coerceAtLeast(0.01f)
                            val push = (1.0f - ellipDist) * 0.55f
                            val px = (nxNorm / safeDist) * push * minClearanceX
                            val py = (nyNorm / safeDist) * push * minClearanceY
                            pos[u] = Offset(pu.x + px, pu.y + py)
                            pos[v] = Offset(pv.x - px, pv.y - py)
                        }
                    }
                }
                if (!movedAny) return@repeat
            }
        }

        val minX = pos.values.minOf { it.x }
        val maxX = pos.values.maxOf { it.x }
        val minY = pos.values.minOf { it.y }
        val maxY = pos.values.maxOf { it.y }
        val normalized = pos.mapValues { (_, p) -> Offset(p.x - minX, p.y - minY) }
        ClusterBox(
            coords = normalized,
            width = (maxX - minX).coerceAtLeast(160f),
            height = (maxY - minY).coerceAtLeast(140f)
        )
    }

    // 3. Shelf-pack linked clusters cleanly with generous padding
    val worldPositions = HashMap<Long, Offset>(ids.size)
    val clusterGap = 250f
    val totalClusterArea = laidOutClusters.sumOf { ((it.width + clusterGap) * (it.height + clusterGap)).toDouble() }
    val targetRowWidth = max(920f, (sqrt(totalClusterArea).toFloat() * 1.25f))

    var cursorX = 0f
    var cursorY = 0f
    var rowMaxH = 0f
    var packedMaxX = 0f

    laidOutClusters.forEach { cluster ->
        if (cursorX > 0f && cursorX + cluster.width > targetRowWidth) {
            cursorX = 0f
            cursorY += rowMaxH + clusterGap
            rowMaxH = 0f
        }
        cluster.coords.forEach { (nodeId, local) ->
            worldPositions[nodeId] = Offset(cursorX + local.x, cursorY + local.y)
        }
        cursorX += cluster.width + clusterGap
        packedMaxX = max(packedMaxX, cursorX - clusterGap)
        rowMaxH = max(rowMaxH, cluster.height)
    }

    // 4. Arrange isolated (unlinked) topics in a tidy, airy grid below linked clusters
    if (singletons.isNotEmpty()) {
        val startY = if (laidOutClusters.isEmpty()) 0f else cursorY + rowMaxH + clusterGap
        val cols = max(2, ceil(sqrt(singletons.size * 1.35)).toInt()).coerceAtMost(5)
        val cellW = 265f
        val cellH = 215f
        val gridWidth = (min(singletons.size, cols) - 1) * cellW
        val offsetX = if (packedMaxX > gridWidth) (packedMaxX - gridWidth) / 2f else 0f

        singletons.forEachIndexed { idx, nodeId ->
            val col = idx % cols
            val row = idx / cols
            worldPositions[nodeId] = Offset(
                x = offsetX + col * cellW,
                y = startY + row * cellH
            )
        }
    }

    // 5. Center virtual world on canvas center & compute auto-fit zoom + pan
    val minX = worldPositions.values.minOf { it.x }
    val maxX = worldPositions.values.maxOf { it.x }
    val minY = worldPositions.values.minOf { it.y }
    val maxY = worldPositions.values.maxOf { it.y }
    val worldCenterX = (minX + maxX) / 2f
    val worldCenterY = (minY + maxY) / 2f

    val cx = canvasSize.width / 2f
    val cy = canvasSize.height / 2f
    val centered = worldPositions.mapValues { (_, p) ->
        Offset(
            x = p.x - worldCenterX + cx,
            y = p.y - worldCenterY + cy
        )
    }

    // Account for node diameter + title width + top filter overlay clearance
    val worldW = (maxX - minX) + 320f
    val worldH = (maxY - minY) + 320f
    val topOverlayReserve = min(canvasSize.height * 0.22f, 250f)
    val bottomReserve = 84f
    val availW = (canvasSize.width - 48f).coerceAtLeast(160f)
    val availH = (canvasSize.height - topOverlayReserve - bottomReserve).coerceAtLeast(160f)

    val fitZoom = min(availW / worldW, availH / worldH).coerceIn(0.38f, 1.15f)
    val targetCenterY = topOverlayReserve + availH / 2f
    val fitPan = Offset(0f, targetCenterY - cy)

    return AutoLayoutResult(
        positions = centered,
        fitZoom = fitZoom,
        fitPan = fitPan
    )
}

@Composable
fun KnowledgeGraphScreen(
    topics: List<TopicWithCounts>,
    links: List<TopicLinkEntity>,
    categories: List<StudyCategory>,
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
    var selectedCategoryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedTopicId by remember { mutableStateOf<Long?>(null) }
    var showCreateLinkDialogFor by remember { mutableStateOf<Long?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var layoutTrigger by remember { mutableStateOf(0) }

    // Prune deleted categories from active graph selection automatically
    LaunchedEffect(categories) {
        val validIds = categories.map { it.id }.toSet()
        if (selectedCategoryIds.any { it !in validIds }) {
            selectedCategoryIds = selectedCategoryIds.filter { it in validIds }.toSet()
        }
    }

    // Automatically build knowledge graph edges via LLM whenever LLM is connected
    LaunchedEffect(isLlmConfigured, topics.size) {
        if (isLlmConfigured && topics.size >= 2) {
            onAutoBuildGraph(false)
        }
    }

    val visibleTopics = remember(topics, selectedCategoryIds) {
        if (selectedCategoryIds.isEmpty()) {
            topics
        } else {
            topics.filter { it.topic.effectiveCategoryId in selectedCategoryIds }
        }
    }
    val visibleTopicIds = remember(visibleTopics) { visibleTopics.map { it.topic.id }.toSet() }
    val visibleLinks = remember(links, visibleTopicIds) {
        links.filter { it.sourceTopicId in visibleTopicIds && it.targetTopicId in visibleTopicIds }
    }

    val nodePositions = remember { mutableStateMapOf<Long, Offset>() }

    // Automatically run clean anti-clumping Auto Layout + camera auto-fit whenever graph structure or viewport changes
    LaunchedEffect(
        visibleTopics.map { it.topic.id },
        visibleLinks.map { "${it.sourceTopicId}->${it.targetTopicId}" },
        canvasSize,
        layoutTrigger
    ) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0 || visibleTopics.isEmpty()) return@LaunchedEffect
        val result = computeCleanGraphAutoLayout(
            topics = visibleTopics,
            links = visibleLinks,
            canvasSize = canvasSize
        )
        nodePositions.clear()
        nodePositions.putAll(result.positions)
        zoom = result.fitZoom
        panOffset = result.fitPan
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
                            zoom = (zoom * gestureZoom).coerceIn(0.28f, 2.6f)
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

                // Draw edges (curved arcs when multiple/bidirectional links exist between the same pair of nodes)
                val visibleTopicMap = visibleTopics.associateBy { it.topic.id }
                val linksByNodePair = visibleLinks.groupBy { link ->
                    minOf(link.sourceTopicId, link.targetTopicId) to maxOf(link.sourceTopicId, link.targetTopicId)
                }
                val edgeLabelsToDraw = mutableListOf<EdgeLabelPlacement>()

                linksByNodePair.forEach { (pairKey, pairLinks) ->
                    val (canonAId, canonBId) = pairKey
                    val canonPosA = nodePositions[canonAId] ?: return@forEach
                    val canonPosB = nodePositions[canonBId] ?: return@forEach
                    val sCanonA = toScreen(canonPosA)
                    val sCanonB = toScreen(canonPosB)
                    val cdx = sCanonB.x - sCanonA.x
                    val cdy = sCanonB.y - sCanonA.y
                    val cDist = hypot(cdx, cdy).coerceAtLeast(1f)
                    // Canonical perpendicular normal so A->B and B->A always curve to opposite sides
                    val nx = -cdy / cDist
                    val ny = cdx / cDist

                    val count = pairLinks.size
                    val baseBendStep = (118f * zoom).coerceAtLeast(72f)

                    pairLinks.forEachIndexed { idx, link ->
                        val pA = nodePositions[link.sourceTopicId] ?: return@forEachIndexed
                        val pB = nodePositions[link.targetTopicId] ?: return@forEachIndexed
                        val sA = toScreen(pA)
                        val sB = toScreen(pB)
                        val isHighlighted = selectedTopicId == link.sourceTopicId || selectedTopicId == link.targetTopicId
                        val edgeColor = if (isHighlighted) CyanAccent else IndigoAccent.copy(alpha = 0.62f)
                        val strokeW = if (isHighlighted) 3.5f else 2.2f

                        val targetItem = visibleTopicMap[link.targetTopicId]
                        val targetR = ((28f + (targetItem?.topic?.difficulty ?: 3) * 5.5f) * zoom) + 7f * zoom

                        val slot = idx - (count - 1) / 2f
                        val ctrlOffset = if (count <= 1) 0f else slot * baseBendStep
                        val mid = Offset((sA.x + sB.x) / 2f, (sA.y + sB.y) / 2f)
                        val ctrl = Offset(mid.x + nx * ctrlOffset, mid.y + ny * ctrlOffset)

                        if (abs(ctrlOffset) < 1f) {
                            drawLine(
                                color = edgeColor,
                                start = sA,
                                end = sB,
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        } else {
                            val edgePath = Path().apply {
                                moveTo(sA.x, sA.y)
                                quadraticTo(ctrl.x, ctrl.y, sB.x, sB.y)
                            }
                            drawPath(
                                path = edgePath,
                                color = edgeColor,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }

                        // Arrowhead tangent to the straight or curved edge near the target node boundary
                        val arrowTip: Offset
                        val arrowAngle: Float
                        if (abs(ctrlOffset) < 1f) {
                            arrowAngle = atan2(sB.y - sA.y, sB.x - sA.x)
                            arrowTip = Offset(
                                x = sB.x - cos(arrowAngle) * targetR,
                                y = sB.y - sin(arrowAngle) * targetR
                            )
                        } else {
                            val t = (1f - targetR / (cDist + abs(ctrlOffset) * 0.45f)).coerceIn(0.60f, 0.90f)
                            val oneMinusT = 1f - t
                            arrowTip = Offset(
                                x = oneMinusT * oneMinusT * sA.x + 2f * oneMinusT * t * ctrl.x + t * t * sB.x,
                                y = oneMinusT * oneMinusT * sA.y + 2f * oneMinusT * t * ctrl.y + t * t * sB.y
                            )
                            val tx = 2f * oneMinusT * (ctrl.x - sA.x) + 2f * t * (sB.x - ctrl.x)
                            val ty = 2f * oneMinusT * (ctrl.y - sA.y) + 2f * t * (sB.y - ctrl.y)
                            arrowAngle = atan2(ty, tx)
                        }

                        val arrowSize = 14f * zoom.coerceIn(0.8f, 1.4f)
                        val arrowPath = Path().apply {
                            moveTo(arrowTip.x, arrowTip.y)
                            lineTo(
                                arrowTip.x - arrowSize * cos(arrowAngle - 0.45f),
                                arrowTip.y - arrowSize * sin(arrowAngle - 0.45f)
                            )
                            lineTo(
                                arrowTip.x - arrowSize * cos(arrowAngle + 0.45f),
                                arrowTip.y - arrowSize * sin(arrowAngle + 0.45f)
                            )
                            close()
                        }
                        drawPath(arrowPath, color = edgeColor)

                        if (link.relationLabel.isNotBlank() && zoom >= 0.65f) {
                            // Bezier peak at t = 0.5 sits at mid + 0.5 * (ctrl - mid)
                            val peakX = mid.x + nx * (ctrlOffset * 0.5f)
                            val peakY = mid.y + ny * (ctrlOffset * 0.5f)
                            val outwardNudge = when {
                                abs(ctrlOffset) < 1f -> 0f
                                ctrlOffset > 0f -> 10f * zoom
                                else -> -10f * zoom
                            }
                            val labelSign = if (ctrlOffset >= 0f) 1f else -1f
                            edgeLabelsToDraw.add(
                                EdgeLabelPlacement(
                                    text = link.relationLabel.take(20),
                                    anchorX = peakX + nx * outwardNudge,
                                    anchorY = peakY + ny * outwardNudge,
                                    normalX = nx * labelSign,
                                    normalY = ny * labelSign,
                                    isHighlighted = isHighlighted,
                                    borderColor = edgeColor
                                )
                            )
                        }
                    }
                }

                // Draw edge labels in a clean pass with dark pill backdrops & collision avoidance
                if (edgeLabelsToDraw.isNotEmpty()) {
                    edgeLabelPaint.textSize = (22f * zoom).coerceIn(16f, 28f)
                    val fontMetrics = edgeLabelPaint.fontMetrics
                    val textHeight = fontMetrics.descent - fontMetrics.ascent
                    val padX = 12f * zoom.coerceIn(0.8f, 1.3f)
                    val padY = 6f * zoom.coerceIn(0.8f, 1.3f)
                    val pillH = textHeight + padY * 2f
                    val placedLabelRects = mutableListOf<RectF>()

                    edgeLabelsToDraw.forEach { item ->
                        val textW = edgeLabelPaint.measureText(item.text)
                        val pillW = textW + padX * 2f
                        var cxLabel = item.anchorX
                        var cyLabel = item.anchorY

                        fun makeRect(cxPos: Float, cyPos: Float): RectF = RectF(
                            cxPos - pillW / 2f - 4f,
                            cyPos - pillH / 2f - 4f,
                            cxPos + pillW / 2f + 4f,
                            cyPos + pillH / 2f + 4f
                        )

                        var candidateRect = makeRect(cxLabel, cyLabel)
                        if (placedLabelRects.any { RectF.intersects(it, candidateRect) }) {
                            val step = pillH + 8f
                            val offsets = listOf(1f, -1f, 2f, -2f, 3f, -3f, 4f, -4f)
                            for (mult in offsets) {
                                // Prefer nudging along the curve's outward normal, fallback vertically if horizontal
                                val shiftX = item.normalX * step * mult
                                val shiftY = if (abs(item.normalY) > 0.25f) {
                                    item.normalY * step * mult
                                } else {
                                    step * mult
                                }
                                val testX = item.anchorX + shiftX
                                val testY = item.anchorY + shiftY
                                val testRect = makeRect(testX, testY)
                                if (placedLabelRects.none { RectF.intersects(it, testRect) }) {
                                    cxLabel = testX
                                    cyLabel = testY
                                    candidateRect = testRect
                                    break
                                }
                            }
                        }
                        placedLabelRects.add(candidateRect)

                        val topLeft = Offset(cxLabel - pillW / 2f, cyLabel - pillH / 2f)
                        val pillSize = Size(pillW, pillH)
                        val cornerR = CornerRadius(pillH / 2f, pillH / 2f)

                        drawRoundRect(
                            color = ObsidianBg.copy(alpha = 0.90f),
                            topLeft = topLeft,
                            size = pillSize,
                            cornerRadius = cornerR
                        )
                        drawRoundRect(
                            color = item.borderColor.copy(alpha = if (item.isHighlighted) 0.72f else 0.36f),
                            topLeft = topLeft,
                            size = pillSize,
                            cornerRadius = cornerR,
                            style = Stroke(width = 1.2f)
                        )

                        edgeLabelPaint.color = if (item.isHighlighted) {
                            TextPrimary.toArgb()
                        } else {
                            TextSecondary.toArgb()
                        }
                        val baselineY = cyLabel - (fontMetrics.ascent + fontMetrics.descent) / 2f
                        drawContext.canvas.nativeCanvas.drawText(
                            item.text,
                            cxLabel,
                            baselineY,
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
                                layoutTrigger++
                            },
                            modifier = Modifier.testTag("graph_reset_camera_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.CenterFocusStrong,
                                contentDescription = "Авто-раскладка и центрировать граф",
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
                        selected = selectedCategoryIds.isEmpty(),
                        onClick = { selectedCategoryIds = emptySet() },
                        label = {
                            Text(
                                if (selectedCategoryIds.isEmpty()) "Все" else "Все (${topics.size})"
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("graph_filter_all"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.24f),
                            selectedLabelColor = CyanAccent,
                            containerColor = SurfaceCard.copy(alpha = 0.92f),
                            labelColor = TextSecondary
                        )
                    )
                }
                items(categories, key = { it.id }) { category ->
                    val color = if (category.isProgramming) CyanAccent else TextPrimary
                    val isSelected = category.id in selectedCategoryIds
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCategoryIds = if (isSelected) {
                                selectedCategoryIds - category.id
                            } else {
                                selectedCategoryIds + category.id
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Outlined.Check else StudyIconCatalog.iconForKey(category.iconKey),
                                contentDescription = null,
                                tint = if (isSelected) color else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(category.name) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("graph_filter_${category.id.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.22f),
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
                val resolvedCategory = remember(item.topic, categories) {
                    resolveTopicCategory(item.topic, categories)
                }
                val resolvedCategoryName = remember(item.topic, categories) {
                    resolveTopicCategoryName(item.topic, categories)
                }
                val resolvedIcon = remember(item.topic, categories) {
                    resolveTopicIcon(item.topic, categories)
                }
                val accentColor = categoryAccentColor(resolvedCategory, item.topic.type)

                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = accentColor.copy(alpha = 0.7f),
                    containerColor = SurfaceElevated.copy(alpha = 0.96f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = resolvedIcon,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            TopicTypeBadge(
                                type = item.topic.type,
                                labelOverride = resolvedCategoryName,
                                accentOverride = accentColor
                            )
                        }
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
                            nodeLinks.take(5).forEach { lnk ->
                                val isOutgoing = lnk.sourceTopicId == item.topic.id
                                val otherId = if (isOutgoing) lnk.targetTopicId else lnk.sourceTopicId
                                val otherTitle = topicMap[otherId]?.topic?.title ?: return@forEach
                                val arrow = if (isOutgoing) "→" else "←"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${lnk.relationLabel} $arrow $otherTitle",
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
