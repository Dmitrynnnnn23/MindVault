package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TopicType
import com.example.data.local.TopicWithCounts
import com.example.data.quotes.StoicQuote
import com.example.data.quotes.StoicQuotesCalendar
import com.example.ui.components.DifficultyMeter
import com.example.ui.components.TechCard
import com.example.ui.components.TopicTypeBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.difficultyColor
import com.example.ui.theme.difficultyLabel
import com.example.ui.theme.topicTypeColor
import com.example.ui.viewmodel.MasteryStats

@Composable
fun TopicsScreen(
    topics: List<TopicWithCounts>,
    stats: MasteryStats,
    onTopicClick: (Long) -> Unit,
    onCreateTopic: (
        title: String,
        type: TopicType,
        difficulty: Int
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf<TopicType?>(null) }
    var onlyWithGaps by rememberSaveable { mutableStateOf(false) }
    var onlyHard by rememberSaveable { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showStoicCalendarDialog by remember { mutableStateOf(false) }
    val todayQuote = remember { StoicQuotesCalendar.getTodayQuote() }

    val filteredTopics = remember(topics, searchQuery, selectedType, onlyWithGaps, onlyHard) {
        topics.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.topic.title.contains(searchQuery, ignoreCase = true) ||
                item.topic.whatLearned.contains(searchQuery, ignoreCase = true) ||
                item.topic.whatUnderstood.contains(searchQuery, ignoreCase = true)
            val matchesType = selectedType == null || item.topic.type == selectedType
            val matchesGaps = !onlyWithGaps || item.openGapsCount > 0
            val matchesHard = !onlyHard || item.topic.difficulty >= 4
            matchesQuery && matchesType && matchesGaps && matchesHard
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = CyanAccent,
                contentColor = ObsidianBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("add_topic_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Добавить новую тему"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero_header") {
                TopicsHeroBanner(stats = stats)
            }

            item(key = "daily_stoic_quote") {
                DailyStoicQuoteCard(
                    quote = todayQuote,
                    onOpenCalendar = { showStoicCalendarDialog = true }
                )
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topics_search_input"),
                    placeholder = { Text("Поиск по темам и конспектам...", color = TextMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Поиск",
                            tint = TextSecondary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Очистить поиск",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            item(key = "filter_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedType == null && !onlyWithGaps && !onlyHard,
                            onClick = {
                                selectedType = null
                                onlyWithGaps = false
                                onlyHard = false
                            },
                            label = { Text("Все (${topics.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                selectedLabelColor = CyanAccent,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = onlyWithGaps,
                            onClick = { onlyWithGaps = !onlyWithGaps },
                            label = { Text("Есть пробелы") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberAccent.copy(alpha = 0.2f),
                                selectedLabelColor = AmberAccent,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = onlyHard,
                            onClick = { onlyHard = !onlyHard },
                            label = { Text("Сложность 4–5") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralRedAccent.copy(alpha = 0.2f),
                                selectedLabelColor = CoralRedAccent,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    items(TopicType.entries) { type ->
                        val color = topicTypeColor(type)
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = if (selectedType == type) null else type
                            },
                            label = { Text(type.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.2f),
                                selectedLabelColor = color,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            if (filteredTopics.isEmpty()) {
                item(key = "empty_state") {
                    EmptyTopicsCard(
                        hasAnyTopics = topics.isNotEmpty(),
                        onCreateClick = { showCreateDialog = true }
                    )
                }
            } else {
                items(filteredTopics, key = { it.topic.id }) { item ->
                    TopicSummaryCard(
                        item = item,
                        onClick = { onTopicClick(item.topic.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTopicDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, type, difficulty ->
                onCreateTopic(title, type, difficulty)
                showCreateDialog = false
            }
        )
    }

    if (showStoicCalendarDialog) {
        StoicQuotesCalendarDialog(
            todayQuote = todayQuote,
            onDismiss = { showStoicCalendarDialog = false }
        )
    }
}

@Composable
private fun TopicsHeroBanner(stats: MasteryStats) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_graph_hero_1798661169932)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        color = SurfaceCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            AsyncImage(
                model = R.drawable.img_graph_hero_1798661169932,
                contentDescription = "Иллюстрация графа знаний NodeMind",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.35f),
                                ObsidianBg.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "NodeMind",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Локальная база знаний и граф тем",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Серия дней",
                                tint = AmberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stats.currentStreakDays} дн.",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberAccent
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMetricPill(
                        label = "Тем",
                        value = stats.totalTopics.toString(),
                        accent = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "Пробелов",
                        value = stats.openGaps.toString(),
                        accent = if (stats.openGaps > 0) CoralRedAccent else EmeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "Закрыто",
                        value = stats.resolvedGaps.toString(),
                        accent = EmeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyStoicQuoteCard(
    quote: StoicQuote,
    onOpenCalendar: () -> Unit
) {
    val monthName = remember(quote.monthIndex) { StoicQuotesCalendar.getMonthName(quote.monthIndex) }
    val monthTheme = remember(quote.monthIndex) { StoicQuotesCalendar.getThemeForMonth(quote.monthIndex) }

    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_stoic_quote_card"),
        borderColor = AmberAccent.copy(alpha = 0.42f),
        onClick = onOpenCalendar
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = "Цитата дня",
                    tint = AmberAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${quote.dayOfMonth} $monthName · $monthTheme",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberAccent
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Открыть календарь 366 цитат",
                        tint = CyanAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "366 дн.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "«${quote.text}»",
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "— ${quote.author}",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun StoicQuotesCalendarDialog(
    todayQuote: StoicQuote,
    onDismiss: () -> Unit
) {
    var selectedMonth by remember { mutableIntStateOf(todayQuote.monthIndex) }
    var search by remember { mutableStateOf("") }

    val monthQuotes = remember(selectedMonth, search) {
        if (search.isNotBlank()) {
            StoicQuotesCalendar.allQuotes.filter {
                it.text.contains(search, ignoreCase = true) ||
                    it.author.contains(search, ignoreCase = true)
            }
        } else {
            StoicQuotesCalendar.getQuotesForMonth(selectedMonth)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column {
                Text(
                    text = "Стоический календарь (366 дней)",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${StoicQuotesCalendar.getMonthName(selectedMonth)} — ${StoicQuotesCalendar.getThemeForMonth(selectedMonth)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberAccent
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Поиск цитаты или автора...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (search.isBlank()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..12).toList()) { m ->
                            val selected = selectedMonth == m
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMonth = m },
                                label = { Text(StoicQuotesCalendar.getMonthName(m)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = AmberAccent
                                )
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(monthQuotes, key = { it.dayOfYear }) { q ->
                        val isToday = q.monthIndex == todayQuote.monthIndex && q.dayOfMonth == todayQuote.dayOfMonth
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isToday) AmberAccent.copy(alpha = 0.14f) else SurfaceCard,
                            border = BorderStroke(
                                1.dp,
                                if (isToday) AmberAccent else BorderSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${q.dayOfMonth} ${StoicQuotesCalendar.getMonthName(q.monthIndex)}" +
                                            if (isToday) " · СЕГОДНЯ" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isToday) AmberAccent else CyanAccent
                                    )
                                    Text(
                                        text = q.author,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = q.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = CyanAccent)
            }
        }
    )
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBg.copy(alpha = 0.76f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun TopicSummaryCard(
    item: TopicWithCounts,
    onClick: () -> Unit
) {
    val hasOpenGaps = item.openGapsCount > 0
    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topic_card_${item.topic.id}"),
        borderColor = if (hasOpenGaps) AmberAccent.copy(alpha = 0.45f) else BorderSubtle,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopicTypeBadge(type = item.topic.type)
            if (hasOpenGaps) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CoralRedAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CoralRedAccent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Открытые пробелы",
                            tint = CoralRedAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Пробелов: ${item.openGapsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralRedAccent
                        )
                    }
                }
            } else if (item.resolvedGapsCount > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldAccent.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = "Все вопросы закрыты",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Разобрано (${item.resolvedGapsCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = item.topic.title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val previewText = item.topic.whatUnderstood.ifBlank {
            item.topic.whatLearned.ifBlank { item.topic.thoughts }
        }
        if (previewText.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = previewText,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DifficultyMeter(difficulty = item.topic.difficulty)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.topic.type.isProgrammingType) {
                    MiniCounter(
                        icon = Icons.Rounded.Code,
                        count = item.snippetsCount,
                        tint = CyanAccent
                    )
                }
                MiniCounter(
                    icon = Icons.Rounded.AttachFile,
                    count = item.materialsCount,
                    tint = TextSecondary
                )
                MiniCounter(
                    icon = Icons.Rounded.Hub,
                    count = item.linksCount,
                    tint = IndigoAccent
                )
            }
        }
    }
}

@Composable
private fun MiniCounter(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
private fun EmptyTopicsCard(
    hasAnyTopics: Boolean,
    onCreateClick: () -> Unit
) {
    TechCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = CyanAccent.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CyanAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Hub,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = if (hasAnyTopics) "По фильтру ничего не найдено" else "База знаний пока пуста",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = if (hasAnyTopics) {
                    "Попробуйте сбросить фильтры или изменить поисковый запрос."
                } else {
                    "Создайте первую тему: запишите, что выучили, добавьте непонятые вопросы, PDF-материалы и фрагменты кода."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            if (!hasAnyTopics) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onCreateClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("empty_create_topic_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Создать первую тему")
                }
            }
        }
    }
}

@Composable
private fun CreateTopicDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        type: TopicType,
        difficulty: Int
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TopicType.PROGRAMMING_ALGORITHMS) }
    var difficulty by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Новая учебная тема",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название темы *") },
                    placeholder = { Text("Например: Градиентный бустинг") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_topic_title_input")
                )

                Text(
                    text = "Тип темы",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopicType.entries.forEach { type ->
                        val color = topicTypeColor(type)
                        val selected = selectedType == type
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedType = type }
                                .testTag("create_topic_type_${type.name}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) color.copy(alpha = 0.2f) else SurfaceCard,
                            border = BorderStroke(1.dp, if (selected) color else BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) color else TextPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) color else BorderSubtle)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Сложность для меня: $difficulty/5 (${difficultyLabel(difficulty)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = difficultyColor(difficulty)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (lvl in 1..5) {
                        val active = lvl == difficulty
                        val lvlColor = difficultyColor(lvl)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { difficulty = lvl }
                                .testTag("difficulty_select_$lvl"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) lvlColor.copy(alpha = 0.25f) else SurfaceCard,
                            border = BorderStroke(1.dp, if (active) lvlColor else BorderSubtle)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lvl.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) lvlColor else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedType, difficulty) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("create_topic_confirm_button")
            ) {
                Text("Создать")
            }
        }
    )
}
