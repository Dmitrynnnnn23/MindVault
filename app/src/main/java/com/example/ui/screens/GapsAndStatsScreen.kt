package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GapWithTopic
import com.example.data.preferences.UserSettings
import com.example.ui.components.DifficultyMeter
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.GapSelfCheckCloseDialog
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.TechCard
import com.example.ui.components.TopicTypeBadge
import com.example.ui.components.buttonDepthShadow
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhiteAccent
import com.example.ui.theme.difficultyColor
import com.example.ui.theme.difficultyLabel
import com.example.ui.theme.topicTypeColor
import com.example.ui.viewmodel.DailyActivityPoint
import com.example.ui.viewmodel.MasteryStats
import java.util.Locale

@Composable
fun GapsAndStatsScreen(
    gaps: List<GapWithTopic>,
    stats: MasteryStats,
    settings: UserSettings,
    onOpenTopicGap: (topicId: Long, gapId: Long) -> Unit,
    onSaveDraft: (gapId: Long, text: String) -> Unit,
    onMarkReviewed: (gapId: Long) -> Unit,
    onResolveGap: (gapId: Long, explanation: String, publishTg: Boolean) -> Unit,
    onPublishGapToTelegram: (gapId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Пробелы, 1 = Статистика
    var showResolved by rememberSaveable { mutableStateOf(false) }
    var expandedGapId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingSelfCheck by remember { mutableStateOf<Pair<GapWithTopic, String>?>(null) }

    val openGaps = remember(gaps) {
        gaps.filter { !it.gap.isResolved }
            .sortedByDescending { it.topicDifficulty * 3 + it.gap.remindedCount }
    }
    val resolvedGaps = remember(gaps) {
        gaps.filter { it.gap.isResolved }
            .sortedByDescending { it.gap.resolvedAt ?: it.gap.createdAt }
    }
    val displayedGaps = if (showResolved) resolvedGaps else openGaps

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (mode == 0) "Пробелы" else "Статистика",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Пробелы (${openGaps.size})" to 0, "Статистика" to 1).forEach { (label, idx) ->
                        val selected = mode == idx
                        val tabColor by animateColorAsState(
                            targetValue = if (selected) TextPrimary else TextMuted,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "gaps_tab_color"
                        )
                        val indicatorW by animateDpAsState(
                            targetValue = if (selected) 36.dp else 0.dp,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "gaps_tab_indicator"
                        )
                        Column(
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { mode = idx }
                                .padding(horizontal = 12.dp)
                                .testTag(if (idx == 0) "mode_gaps_tab" else "mode_stats_tab"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = tabColor,
                                modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .height(2.5.dp)
                                    .width(indicatorW)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(WhiteAccent)
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(210, easing = FastOutSlowInEasing)) { it / 20 })
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "gaps_stats_mode_transition",
            modifier = Modifier.weight(1f)
        ) { currentMode ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentMode == 0) {
            item(key = "gap_filter_row") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!showResolved) CyanAccent.copy(alpha = 0.14f) else SurfaceCard,
                        border = BorderStroke(
                            0.75.dp,
                            if (!showResolved) CyanAccent.copy(alpha = 0.55f) else DividerHairline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showResolved = false }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Активные · ${openGaps.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!showResolved) CyanAccent else TextMuted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (showResolved) WhiteAccent.copy(alpha = 0.12f) else SurfaceCard,
                        border = BorderStroke(
                            0.75.dp,
                            if (showResolved) WhiteAccent.copy(alpha = 0.45f) else DividerHairline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showResolved = true }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Разобранные · ${resolvedGaps.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showResolved) TextPrimary else TextMuted
                            )
                        }
                    }
                }
            }

            if (displayedGaps.isEmpty()) {
                item(key = "empty_gaps") {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = if (showResolved) Icons.Outlined.BarChart else Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = CyanAccent,
                                ringSize = 44.dp,
                                iconSize = 22.dp
                            )
                            Text(
                                text = if (showResolved) "Пока нет закрытых вопросов" else "Открытых пробелов нет",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (showResolved) {
                                    "Напишите осмысленное объяснение для любого вопроса, пройдите самопроверку — и он появится здесь."
                                } else {
                                    "Отлично! Добавляйте непонятые вопросы внутри тем, чтобы приложение регулярно напоминало о них пушами."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(displayedGaps, key = { it.gap.id }) { item ->
                    GlobalGapCard(
                        item = item,
                        isExpanded = expandedGapId == item.gap.id,
                        minLength = settings.minExplanationLength,
                        onToggleExpand = {
                            expandedGapId = if (expandedGapId == item.gap.id) null else item.gap.id
                        },
                        onOpenTopic = { onOpenTopicGap(item.gap.topicId, item.gap.id) },
                        onSaveDraft = { onSaveDraft(item.gap.id, it) },
                        onMarkReviewed = { onMarkReviewed(item.gap.id) },
                        onRequestClose = { explanation -> pendingSelfCheck = item to explanation },
                        onPublishTelegram = { onPublishGapToTelegram(item.gap.id) }
                    )
                }
            }
        } else {
            // Analytics & Repetition Statistics
            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatKpiCard(
                            title = "Серия дней",
                            value = "${stats.currentStreakDays}",
                            subtitle = "подряд с повторениями",
                            accent = AmberAccent,
                            icon = Icons.Outlined.LocalFireDepartment,
                            modifier = Modifier.weight(1f)
                        )
                        StatKpiCard(
                            title = "Повторений",
                            value = "${stats.totalReviews}",
                            subtitle = "всего сессий",
                            accent = CyanAccent,
                            icon = Icons.Outlined.Refresh,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val masteryPercent = if (stats.openGaps + stats.resolvedGaps == 0) {
                            0
                        } else {
                            (stats.resolvedGaps * 100) / (stats.openGaps + stats.resolvedGaps)
                        }
                        StatKpiCard(
                            title = "Закрыто",
                            value = "${stats.resolvedGaps} ($masteryPercent%)",
                            subtitle = "из ${stats.openGaps + stats.resolvedGaps} пробелов",
                            accent = EmeraldAccent,
                            icon = Icons.Outlined.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                        StatKpiCard(
                            title = "Пуш-напоминаний",
                            value = "${stats.totalRemindersSent}",
                            subtitle = if (stats.averageHoursToResolve > 0) {
                                String.format(Locale.US, "~%.1f ч. до закрытия", stats.averageHoursToResolve)
                            } else {
                                "настойчивые пуши"
                            },
                            accent = IndigoAccent,
                            icon = Icons.Outlined.NotificationsActive,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "activity_chart") {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Активность повторений (7 дней)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LegendDot(color = CyanAccent, label = "Повторено")
                        LegendDot(color = EmeraldAccent, label = "Закрыто")
                        LegendDot(color = AmberAccent, label = "Пуши")
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    RepetitionBarChart(points = stats.dailyActivity)
                }
            }

            item(key = "difficulty_distribution") {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Сложность изучаемых тем",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val maxCount = (stats.countByDifficulty.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (lvl in 5 downTo 1) {
                            val cnt = stats.countByDifficulty[lvl] ?: 0
                            val color = difficultyColor(lvl)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "$lvl · ${difficultyLabel(lvl)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color,
                                    modifier = Modifier.width(86.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { cnt.toFloat() / maxCount },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = color,
                                    trackColor = BorderSubtle
                                )
                                Text(
                                    text = cnt.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.width(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (stats.countByType.isNotEmpty()) {
                item(key = "type_breakdown") {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Распределение по типам тем",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stats.countByType.entries.sortedByDescending { it.value }.forEach { (type, count) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TopicTypeBadge(type = type)
                                    Text(
                                        text = "$count тем",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = topicTypeColor(type)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (stats.stubbornGaps.isNotEmpty()) {
                item(key = "stubborn_gaps") {
                    TechCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = CoralRedAccent.copy(alpha = 0.4f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = CoralRedAccent,
                                ringSize = 28.dp,
                                iconSize = 16.dp
                            )
                            Text(
                                text = "Самые упрямые пробелы",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoralRedAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stats.stubbornGaps.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianBg,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenTopicGap(item.gap.topicId, item.gap.id) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = item.topicTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanAccent
                                        )
                                        Text(
                                            text = item.gap.question,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Напоминаний: ${item.gap.remindedCount} · Повторений: ${item.gap.reviewedCount} · Сложность ${item.topicDifficulty}/5",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }

    pendingSelfCheck?.let { (item, explanation) ->
        GapSelfCheckCloseDialog(
            topicTitle = item.topicTitle,
            question = item.gap.question,
            explanation = explanation,
            defaultPublishToTelegram = settings.autoPublishDefault,
            telegramConfigured = settings.isTelegramConfigured,
            channelLabel = settings.channelId,
            onDismiss = { pendingSelfCheck = null },
            onConfirmClose = { publishTg ->
                onResolveGap(item.gap.id, explanation, publishTg)
                pendingSelfCheck = null
                expandedGapId = null
            }
        )
    }
}

@Composable
private fun GlobalGapCard(
    item: GapWithTopic,
    isExpanded: Boolean,
    minLength: Int,
    onToggleExpand: () -> Unit,
    onOpenTopic: () -> Unit,
    onSaveDraft: (String) -> Unit,
    onMarkReviewed: () -> Unit,
    onRequestClose: (String) -> Unit,
    onPublishTelegram: () -> Unit
) {
    val gap = item.gap
    var draft by remember(gap.id, gap.isResolved) { mutableStateOf(gap.explanation) }
    val len = draft.trim().length
    val canClose = len >= minLength
    val progress = (len.toFloat() / minLength.coerceAtLeast(1)).coerceIn(0f, 1f)

    TechCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (gap.isResolved) EmeraldAccent.copy(alpha = 0.35f) else AmberAccent.copy(alpha = 0.45f),
        onClick = onToggleExpand
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopicTypeBadge(type = item.topicType)
            DifficultyMeter(difficulty = item.topicDifficulty, showLabel = false)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.topicTitle,
            style = MaterialTheme.typography.labelMedium,
            color = CyanAccent
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = gap.question,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Повторений: ${gap.reviewedCount} · Пушей: ${gap.remindedCount}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        if (!gap.isResolved) {
            Spacer(modifier = Modifier.height(10.dp))
            if (!isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onMarkReviewed,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp),
                        border = BorderStroke(0.75.dp, WhiteAccent.copy(alpha = 0.35f))
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = TextPrimary,
                            ringSize = 24.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Повторил", color = TextPrimary)
                    }
                    ElevatedPrimaryButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Объяснить")
                    }
                }
            } else {
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        onSaveDraft(it)
                    },
                    label = { Text("Объяснение для себя") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (canClose) EmeraldAccent else AmberAccent,
                    trackColor = BorderSubtle
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (canClose) {
                        "Готово к проверке ($len симв.)"
                    } else {
                        "Ещё ${minLength - len} симв. до разблокировки закрытия ($len / $minLength)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canClose) EmeraldAccent else AmberAccent
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onOpenTopic) {
                        Text("К теме", color = CyanAccent)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    ElevatedPrimaryButton(
                        onClick = { onRequestClose(draft) },
                        enabled = canClose
                    ) {
                        OutlinedIconRing(
                            imageVector = if (canClose) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (canClose) ObsidianBg else TextMuted,
                            ringColor = if (canClose) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                            ringSize = 24.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Закрыть")
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = gap.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenTopic) {
                    Text("Открыть тему", color = CyanAccent)
                }
                if (!gap.publishedToTelegram) {
                    TextButton(onClick = onPublishTelegram) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = null,
                            tint = TelegramBlue,
                            ringSize = 24.dp,
                            iconSize = 13.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Опубликовать в TG", color = TelegramBlue)
                    }
                } else {
                    Text("Опубликовано в TG", style = MaterialTheme.typography.labelSmall, color = TelegramBlue)
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    TechCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            OutlinedIconRing(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                ringSize = 30.dp,
                iconSize = 16.dp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
        Spacer(modifier = Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun RepetitionBarChart(points: List<DailyActivityPoint>) {
    val maxVal = remember(points) {
        (points.maxOfOrNull { maxOf(it.reviewedCount + it.resolvedCount, it.remindedCount) } ?: 1)
            .coerceAtLeast(3)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val barSlotWidth = size.width / points.size
            val barWidth = (barSlotWidth * 0.44f).coerceAtMost(28.dp.toPx())
            val chartBottom = size.height - 8.dp.toPx()
            val chartHeight = chartBottom - 12.dp.toPx()

            // Horizontal reference lines
            for (step in 0..2) {
                val y = chartBottom - (chartHeight * step / 2f)
                drawLine(
                    color = BorderSubtle.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }

            points.forEachIndexed { idx, point ->
                val centerX = barSlotWidth * idx + barSlotWidth / 2f
                val left = centerX - barWidth / 2f
                val reviewH = (point.reviewedCount.toFloat() / maxVal) * chartHeight
                val resolveH = (point.resolvedCount.toFloat() / maxVal) * chartHeight

                if (reviewH > 0f) {
                    drawRoundRect(
                        color = CyanAccent,
                        topLeft = Offset(left, chartBottom - reviewH),
                        size = Size(barWidth, reviewH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (resolveH > 0f) {
                    drawRoundRect(
                        color = EmeraldAccent,
                        topLeft = Offset(left, chartBottom - reviewH - resolveH),
                        size = Size(barWidth, resolveH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (point.remindedCount > 0) {
                    val remY = (chartBottom - (point.remindedCount.toFloat() / maxVal) * chartHeight)
                        .coerceIn(10.dp.toPx(), chartBottom - 6.dp.toPx())
                    drawCircle(
                        color = AmberAccent,
                        radius = 4.5.dp.toPx(),
                        center = Offset(centerX, remY)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${point.reviewedCount + point.resolvedCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
