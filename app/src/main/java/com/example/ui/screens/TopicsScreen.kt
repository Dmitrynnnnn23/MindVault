package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.llm.DiagnosticQuestionItem
import com.example.data.llm.LlmLearningSuggestions
import com.example.data.llm.SuggestedTopicItem
import com.example.data.local.NoteBlockCodec
import com.example.data.local.TopicType
import com.example.data.local.TopicWithCounts
import com.example.data.preferences.UserSettings
import com.example.data.quotes.StoicQuote
import com.example.data.quotes.StoicQuotesCalendar
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.HairlineDivider
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.TelegramSectionGroup
import com.example.ui.components.buttonDepthShadow
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhiteAccent
import com.example.ui.theme.difficultyLabel
import com.example.ui.viewmodel.MasteryStats

private enum class TopicFilterTab(
    val label: String,
    val icon: ImageVector,
    val type: TopicType? = null
) {
    ALL("Все", Icons.Outlined.Folder),
    WITH_GAPS("С пробелами", Icons.Outlined.HelpOutline),
    HARD("Сложные", Icons.Outlined.LocalFireDepartment),
    ECONOMICS("Экономика", Icons.Outlined.ShowChart, TopicType.ECONOMICS),
    PSYCHOLOGY("Психология", Icons.Outlined.Psychology, TopicType.PSYCHOLOGY),
    MATH("Математика", Icons.Outlined.Calculate, TopicType.MATH),
    ALGORITHMS("Алгоритмы", Icons.Outlined.Code, TopicType.PROGRAMMING_ALGORITHMS),
    ML("ML", Icons.Outlined.Hub, TopicType.MACHINE_LEARNING)
}

@Composable
fun TopicsScreen(
    topics: List<TopicWithCounts>,
    stats: MasteryStats,
    settings: UserSettings,
    suggestions: LlmLearningSuggestions,
    isSuggestionsBusy: Boolean,
    onOpenMusicDialog: () -> Unit,
    onRefreshSuggestions: (silent: Boolean) -> Unit,
    onAcceptSuggestedTopic: (SuggestedTopicItem) -> Unit,
    onDismissSuggestedTopic: (String) -> Unit,
    onQuestionUnderstood: (String) -> Unit,
    onQuestionNotUnderstood: (DiagnosticQuestionItem) -> Unit,
    onTopicClick: (Long) -> Unit,
    onCreateTopic: (
        title: String,
        type: TopicType,
        difficulty: Int
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeTab by rememberSaveable { mutableStateOf(TopicFilterTab.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showStoicCalendarDialog by remember { mutableStateOf(false) }
    var suggestionsExpanded by rememberSaveable { mutableStateOf(true) }
    val todayQuote = remember { StoicQuotesCalendar.getTodayQuote() }

    // Fetch LLM recommendations once automatically when LLM is configured
    LaunchedEffect(settings.isLlmConfigured) {
        if (settings.isLlmConfigured && suggestions.generatedAt == 0L && !isSuggestionsBusy) {
            onRefreshSuggestions(true)
        }
    }

    val filteredTopics = remember(topics, searchQuery, activeTab) {
        topics.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.topic.title.contains(searchQuery, ignoreCase = true) ||
                NoteBlockCodec.toPlainText(item.topic.whatLearned).contains(searchQuery, ignoreCase = true) ||
                NoteBlockCodec.toPlainText(item.topic.whatUnderstood).contains(searchQuery, ignoreCase = true) ||
                NoteBlockCodec.toPlainText(item.topic.thoughts).contains(searchQuery, ignoreCase = true)
            val matchesTab = when (activeTab) {
                TopicFilterTab.ALL -> true
                TopicFilterTab.WITH_GAPS -> item.openGapsCount > 0
                TopicFilterTab.HARD -> item.topic.difficulty >= 4
                else -> item.topic.type == activeTab.type
            }
            matchesQuery && matchesTab
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = WhiteAccent,
                contentColor = ObsidianBg,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 10.dp,
                    pressedElevation = 4.dp
                ),
                modifier = Modifier
                    .size(58.dp)
                    .buttonDepthShadow(shape = CircleShape, elevation = 14.dp)
                    .testTag("add_topic_fab")
            ) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Добавить новую тему",
                    tint = ObsidianBg,
                    ringColor = ObsidianBg.copy(alpha = 0.28f),
                    ringSize = 34.dp,
                    iconSize = 21.dp
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item(key = "top_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "NodeMind",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = buildString {
                                    append("${stats.totalTopics} тем")
                                    if (stats.openGaps > 0) append(" · ${stats.openGaps} пробелов")
                                    if (stats.currentStreakDays > 0) append(" · серия ${stats.currentStreakDays} дн.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }

                        IconButton(
                            onClick = onOpenMusicDialog,
                            modifier = Modifier.testTag("topics_music_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = if (settings.stoicMusicEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                                contentDescription = if (settings.stoicMusicEnabled) "Стоическая музыка включена" else "Стоическая музыка выключена",
                                tint = if (settings.stoicMusicEnabled) CyanAccent else TextMuted,
                                ringColor = if (settings.stoicMusicEnabled) WhiteAccent.copy(alpha = 0.72f) else WhiteAccent.copy(alpha = 0.35f),
                                ringSize = 36.dp,
                                iconSize = 18.dp,
                                containerColor = SurfaceCard
                            )
                        }
                    }

                    // Slim AI Studio capsule search bar
                    MinimalCapsuleSearchBar(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Поиск по темам и конспектам"
                    )
                }
            }

            // Telegram-style underlined folder tabs with minimalist thematic icons before labels
            item(key = "category_tabs") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(TopicFilterTab.entries) { tab ->
                            val selected = activeTab == tab
                            val countSuffix = if (tab == TopicFilterTab.ALL && topics.isNotEmpty()) {
                                " ${topics.size}"
                            } else ""
                            val labelColor by animateColorAsState(
                                targetValue = if (selected) TextPrimary else TextMuted,
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                label = "tab_label_color"
                            )
                            val ringColor by animateColorAsState(
                                targetValue = if (selected) WhiteAccent else WhiteAccent.copy(alpha = 0.42f),
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                label = "tab_ring_color"
                            )
                            val underlineWidth by animateDpAsState(
                                targetValue = if (selected) 32.dp else 0.dp,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                label = "tab_underline_width"
                            )
                            Column(
                                modifier = Modifier
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
                                ) {
                                    OutlinedIconRing(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = if (selected) CyanAccent else TextMuted,
                                        ringColor = ringColor,
                                        ringWidth = if (selected) 0.95.dp else 0.75.dp,
                                        ringSize = 24.dp,
                                        iconSize = 15.dp
                                    )
                                    Text(
                                        text = "${tab.label}$countSuffix",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                                        ),
                                        color = labelColor
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .height(2.5.dp)
                                        .width(underlineWidth)
                                        .clip(RoundedCornerShape(50))
                                        .background(CyanAccent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                }
            }

            // Delicate editorial Stoic quote strip (no heavy box)
            item(key = "daily_stoic_quote") {
                EditorialStoicQuoteStrip(
                    quote = todayQuote,
                    onOpenCalendar = { showStoicCalendarDialog = true },
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                )
            }

            // LLM-only study suggestions & diagnostic self-check questions
            if (settings.isLlmConfigured) {
                item(key = "llm_learning_suggestions") {
                    LlmLearningSuggestionsSection(
                        suggestions = suggestions,
                        isBusy = isSuggestionsBusy,
                        expanded = suggestionsExpanded,
                        onToggleExpand = { suggestionsExpanded = !suggestionsExpanded },
                        onRefresh = { onRefreshSuggestions(false) },
                        onAcceptTopic = onAcceptSuggestedTopic,
                        onDismissTopic = onDismissSuggestedTopic,
                        onQuestionUnderstood = onQuestionUnderstood,
                        onQuestionNotUnderstood = onQuestionNotUnderstood,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    )
                }
            }

            // Smooth animated transition when switching tabs or filtering topics
            item(key = "topics_animated_container") {
                AnimatedContent(
                    targetState = Pair(activeTab, filteredTopics),
                    transitionSpec = {
                        (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(210, easing = FastOutSlowInEasing)) { it / 18 })
                            .togetherWith(fadeOut(tween(150)))
                    },
                    label = "topics_tab_transition"
                ) { (_, currentList) ->
                    if (currentList.isEmpty()) {
                        EmptyTopicsState(
                            hasAnyTopics = topics.isNotEmpty(),
                            onCreateClick = { showCreateDialog = true },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    } else {
                        TelegramSectionGroup(
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            currentList.forEachIndexed { index, item ->
                                TopicListRow(
                                    item = item,
                                    onClick = { onTopicClick(item.topic.id) }
                                )
                                if (index < currentList.lastIndex) {
                                    HairlineDivider(startIndent = 16.dp)
                                }
                            }
                        }
                    }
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
private fun MinimalCapsuleSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedIconRing(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Поиск",
                tint = TextSecondary,
                ringColor = WhiteAccent.copy(alpha = 0.42f),
                ringSize = 26.dp,
                iconSize = 14.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    cursorBrush = SolidColor(CyanAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topics_search_input")
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Очистить поиск",
                        tint = TextSecondary,
                        ringColor = WhiteAccent.copy(alpha = 0.42f),
                        ringSize = 24.dp,
                        iconSize = 13.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialStoicQuoteStrip(
    quote: StoicQuote,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val monthName = remember(quote.monthIndex) { StoicQuotesCalendar.getMonthName(quote.monthIndex) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenCalendar)
            .padding(vertical = 4.dp)
            .testTag("daily_stoic_quote_card"),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(CyanAccent.copy(alpha = 0.65f))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "«${quote.text}»",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${quote.author} · ${quote.dayOfMonth} $monthName",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun TopicListRow(
    item: TopicWithCounts,
    onClick: () -> Unit
) {
    val previewText = NoteBlockCodec.previewLine(item.topic.whatUnderstood).ifBlank {
        NoteBlockCodec.previewLine(item.topic.whatLearned).ifBlank {
            NoteBlockCodec.previewLine(item.topic.thoughts)
        }
    }
    val metaLine = buildString {
        append(item.topic.type.displayName)
        append(" · ")
        append("${item.topic.difficulty}/5")
        if (item.materialsCount > 0) append(" · ${item.materialsCount} ист.")
        if (item.topic.type.isProgrammingType && item.snippetsCount > 0) {
            append(" · ${item.snippetsCount} код")
        }
        if (item.linksCount > 0) append(" · ${item.linksCount} связ.")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("topic_card_${item.topic.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.topic.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.openGapsCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyanAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${item.openGapsCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = CyanAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (previewText.isNotBlank()) {
                Text(
                    text = previewText.replace("\n", " "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))
        OutlinedIconRing(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
            ringColor = WhiteAccent.copy(alpha = 0.36f),
            ringSize = 26.dp,
            iconSize = 15.dp
        )
    }
}

@Composable
private fun EmptyTopicsState(
    hasAnyTopics: Boolean,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (hasAnyTopics) "Ничего не найдено" else "Пока нет тем",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = if (hasAnyTopics) {
                    "Измените запрос или выберите другую вкладку"
                } else {
                    "Нажмите +, чтобы создать первую учебную тему"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            if (!hasAnyTopics) {
                Spacer(modifier = Modifier.height(8.dp))
                ElevatedPrimaryButton(
                    onClick = onCreateClick,
                    modifier = Modifier.testTag("empty_create_topic_button")
                ) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = ObsidianBg,
                        ringColor = ObsidianBg.copy(alpha = 0.38f),
                        ringSize = 22.dp,
                        iconSize = 14.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Создать тему", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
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
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Календарь цитат",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${StoicQuotesCalendar.getMonthName(selectedMonth)} · ${StoicQuotesCalendar.getThemeForMonth(selectedMonth)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanAccent
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Поиск цитаты или автора") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (search.isBlank()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items((1..12).toList()) { m ->
                            val selected = selectedMonth == m
                            Column(
                                modifier = Modifier.clickable { selectedMonth = m },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = StoicQuotesCalendar.getMonthName(m),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextPrimary else TextMuted,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .height(2.dp)
                                        .width(if (selected) 18.dp else 0.dp)
                                        .background(WhiteAccent)
                                )
                            }
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceCard)
                ) {
                    items(monthQuotes, key = { it.dayOfYear }) { q ->
                        val isToday = q.monthIndex == todayQuote.monthIndex && q.dayOfMonth == todayQuote.dayOfMonth
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${q.dayOfMonth} ${StoicQuotesCalendar.getMonthName(q.monthIndex)}" +
                                        if (isToday) " · сегодня" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) CyanAccent else TextMuted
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
                        HairlineDivider(startIndent = 12.dp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = TextPrimary)
            }
        }
    )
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
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "Новая тема",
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
                    label = { Text("Название") },
                    placeholder = { Text("Например: Градиентный бустинг") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_topic_title_input")
                )

                Text(
                    text = "Категория",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard
                ) {
                    Column {
                        TopicType.entries.forEachIndexed { idx, type ->
                            val selected = selectedType == type
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedType = type }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("create_topic_type_${type.name}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                                if (selected) {
                                    OutlinedIconRing(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        ringColor = WhiteAccent.copy(alpha = 0.6f),
                                        ringSize = 24.dp,
                                        iconSize = 14.dp
                                    )
                                }
                            }
                            if (idx < TopicType.entries.lastIndex) {
                                HairlineDivider(startIndent = 14.dp)
                            }
                        }
                    }
                }

                Text(
                    text = "Сложность: $difficulty/5 (${difficultyLabel(difficulty)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (lvl in 1..5) {
                        val active = lvl == difficulty
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { difficulty = lvl }
                                .testTag("difficulty_select_$lvl"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) WhiteAccent else SurfaceCard,
                            border = if (active) null else BorderStroke(0.5.dp, DividerHairline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lvl.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) ObsidianBg else TextSecondary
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
            ElevatedPrimaryButton(
                onClick = { onConfirm(title, selectedType, difficulty) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_topic_confirm_button")
            ) {
                Text("Создать")
            }
        }
    )
}

@Composable
private fun LlmLearningSuggestionsSection(
    suggestions: LlmLearningSuggestions,
    isBusy: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRefresh: () -> Unit,
    onAcceptTopic: (SuggestedTopicItem) -> Unit,
    onDismissTopic: (String) -> Unit,
    onQuestionUnderstood: (String) -> Unit,
    onQuestionNotUnderstood: (DiagnosticQuestionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("llm_suggestions_card"),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = CyanAccent,
                    ringColor = WhiteAccent.copy(alpha = 0.6f),
                    ringSize = 30.dp,
                    iconSize = 16.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ИИ-рекомендации",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = when {
                            isBusy -> "Подбираю темы и вопросы..."
                            suggestions.topics.isEmpty() && suggestions.questions.isEmpty() ->
                                "Нажмите обновить для подбора тем и вопросов"
                            else -> "${suggestions.topics.size} тем · ${suggestions.questions.size} вопросов"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("llm_suggestions_refresh_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = CyanAccent
                        )
                    } else {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Обновить рекомендации",
                            tint = CyanAccent,
                            ringSize = 28.dp,
                            iconSize = 15.dp
                        )
                    }
                }
                IconButton(onClick = onToggleExpand) {
                    OutlinedIconRing(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Свернуть" else "Развернуть",
                        tint = TextSecondary,
                        ringSize = 28.dp,
                        iconSize = 16.dp
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)

                    if (suggestions.topics.isEmpty() && suggestions.questions.isEmpty() && !isBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Предложить следующие темы и проверить понимание",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ElevatedPrimaryButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("llm_suggestions_generate_button")
                            ) {
                                Text("Подобрать")
                            }
                        }
                    }

                    // Recommended next topics
                    if (suggestions.topics.isNotEmpty()) {
                        Text(
                            text = "Темы для изучения",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.topics.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianBg,
                                    border = BorderStroke(0.5.dp, DividerHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = "${item.type.displayName} · сложность ${item.difficulty}/5",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMuted
                                                )
                                            }
                                            IconButton(onClick = { onDismissTopic(item.id) }) {
                                                OutlinedIconRing(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Скрыть рекомендацию",
                                                    tint = TextMuted,
                                                    ringSize = 26.dp,
                                                    iconSize = 13.dp
                                                )
                                            }
                                        }
                                        if (item.reason.isNotBlank()) {
                                            Text(
                                                text = item.reason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            ElevatedPrimaryButton(
                                                onClick = { onAcceptTopic(item) },
                                                modifier = Modifier.testTag("accept_suggested_topic_${item.id}")
                                            ) {
                                                OutlinedIconRing(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = null,
                                                    tint = ObsidianBg,
                                                    ringColor = ObsidianBg.copy(alpha = 0.35f),
                                                    ringSize = 20.dp,
                                                    iconSize = 13.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Добавить тему")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Diagnostic self-check questions ("Понимаю" vs "Не понимаю")
                    if (suggestions.questions.isNotEmpty()) {
                        Text(
                            text = "Вопросы на понимание",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.questions.forEach { q ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianBg,
                                    border = BorderStroke(0.5.dp, DividerHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = buildString {
                                                if (q.topicTitle.isNotBlank()) append(q.topicTitle)
                                                if (q.focusLabel.isNotBlank()) {
                                                    if (isNotEmpty()) append(" · ")
                                                    append(q.focusLabel)
                                                }
                                            }.ifBlank { "Самопроверка" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanAccent
                                        )
                                        Text(
                                            text = q.question,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onQuestionUnderstood(q.id) },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(0.75.dp, WhiteAccent.copy(alpha = 0.4f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("question_understood_${q.id}")
                                            ) {
                                                OutlinedIconRing(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = TextPrimary,
                                                    ringSize = 22.dp,
                                                    iconSize = 13.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Понимаю", color = TextPrimary)
                                            }
                                            ElevatedPrimaryButton(
                                                onClick = { onQuestionNotUnderstood(q) },
                                                modifier = Modifier
                                                    .weight(1.1f)
                                                    .testTag("question_not_understood_${q.id}")
                                            ) {
                                                OutlinedIconRing(
                                                    imageVector = Icons.Outlined.HelpOutline,
                                                    contentDescription = null,
                                                    tint = ObsidianBg,
                                                    ringColor = ObsidianBg.copy(alpha = 0.35f),
                                                    ringSize = 22.dp,
                                                    iconSize = 13.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Не понимаю")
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
}

