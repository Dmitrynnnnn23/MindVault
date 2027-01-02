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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.preferences.StudyCategory
import com.example.data.preferences.UserSettings
import com.example.data.quotes.StoicQuote
import com.example.data.quotes.StoicQuotesCalendar
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.HairlineDivider
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.StudyIconCatalog
import com.example.ui.components.StudyIconPickerDialog
import com.example.ui.components.StudyIconSelectorRow
import com.example.ui.components.TelegramSectionGroup
import com.example.ui.components.buttonDepthShadow
import com.example.ui.components.isTopicProgramming
import com.example.ui.components.resolveTopicCategoryName
import com.example.ui.components.resolveTopicIcon
import com.example.ui.theme.CoralRedAccent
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

private const val TAB_ALL = "ALL"
private const val TAB_WITH_GAPS = "WITH_GAPS"
private const val TAB_HARD = "HARD"

private data class TopicTabItem(
    val key: String,
    val label: String,
    val icon: ImageVector
)

private fun mapCategoryToTopicType(category: StudyCategory?): TopicType {
    if (category == null) return TopicType.ECONOMICS
    return TopicType.entries.firstOrNull { it.name == category.id }
        ?: if (category.isProgramming) TopicType.PROGRAMMING_ALGORITHMS else TopicType.ECONOMICS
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
        categoryId: String,
        iconKey: String,
        difficulty: Int
    ) -> Unit,
    onAddCategory: (
        name: String,
        iconKey: String,
        isProgramming: Boolean,
        onAdded: (StudyCategory) -> Unit
    ) -> Unit,
    onUpdateCategory: (
        id: String,
        name: String,
        iconKey: String,
        isProgramming: Boolean
    ) -> Unit,
    onDeleteCategory: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeTabKey by rememberSaveable { mutableStateOf(TAB_ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var showStoicCalendarDialog by remember { mutableStateOf(false) }
    var suggestionsExpanded by rememberSaveable { mutableStateOf(true) }
    val todayQuote = remember { StoicQuotesCalendar.getTodayQuote() }

    val categories = settings.studyCategories
    val tabs = remember(categories) {
        buildList {
            add(TopicTabItem(TAB_ALL, "Все", Icons.Outlined.Folder))
            add(TopicTabItem(TAB_WITH_GAPS, "С пробелами", Icons.Outlined.HelpOutline))
            add(TopicTabItem(TAB_HARD, "Сложные", Icons.Outlined.LocalFireDepartment))
            categories.forEach { cat ->
                add(
                    TopicTabItem(
                        key = cat.id,
                        label = cat.name,
                        icon = StudyIconCatalog.iconForKey(cat.iconKey)
                    )
                )
            }
        }
    }

    LaunchedEffect(categories) {
        val validKeys = setOf(TAB_ALL, TAB_WITH_GAPS, TAB_HARD) + categories.map { it.id }
        if (activeTabKey !in validKeys) {
            activeTabKey = TAB_ALL
        }
    }

    // Fetch LLM recommendations once automatically when LLM is configured
    LaunchedEffect(settings.isLlmConfigured) {
        if (settings.isLlmConfigured && suggestions.generatedAt == 0L && !isSuggestionsBusy) {
            onRefreshSuggestions(true)
        }
    }

    val filteredTopics = remember(topics, searchQuery, activeTabKey) {
        topics.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.topic.title.contains(searchQuery, ignoreCase = true) ||
                NoteBlockCodec.toPlainText(item.topic.whatLearned).contains(searchQuery, ignoreCase = true) ||
                NoteBlockCodec.toPlainText(item.topic.whatUnderstood).contains(searchQuery, ignoreCase = true) ||
                NoteBlockCodec.toPlainText(item.topic.thoughts).contains(searchQuery, ignoreCase = true)
            val matchesTab = when (activeTabKey) {
                TAB_ALL -> true
                TAB_WITH_GAPS -> item.openGapsCount > 0
                TAB_HARD -> item.topic.difficulty >= 4
                else -> item.topic.effectiveCategoryId == activeTabKey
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

            // Telegram-style underlined folder tabs: 3 permanent tabs + custom editable directions + manage button
            item(key = "category_tabs") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(tabs, key = { it.key }) { tab ->
                            val selected = activeTabKey == tab.key
                            val countSuffix = if (tab.key == TAB_ALL && topics.isNotEmpty()) {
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
                                    .clickable { activeTabKey = tab.key }
                                    .padding(horizontal = 12.dp)
                                    .testTag("topic_tab_${tab.key}"),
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

                        // Manage custom directions button (add / rename / icon / delete)
                        item(key = "manage_categories_tab") {
                            Column(
                                modifier = Modifier
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showManageCategoriesDialog = true }
                                    .padding(horizontal = 12.dp)
                                    .testTag("manage_categories_button"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)
                                ) {
                                    OutlinedIconRing(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Настроить разделы",
                                        tint = CyanAccent,
                                        ringColor = CyanAccent.copy(alpha = 0.55f),
                                        ringWidth = 0.85.dp,
                                        ringSize = 24.dp,
                                        iconSize = 14.dp
                                    )
                                    Text(
                                        text = "Разделы",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CyanAccent
                                    )
                                }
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

            // Direct reactive rendering so newly created topics always appear immediately without stale animation snapshots
            if (filteredTopics.isEmpty()) {
                item(key = "topics_empty_$activeTabKey") {
                    EmptyTopicsState(
                        hasAnyTopics = topics.isNotEmpty(),
                        onCreateClick = { showCreateDialog = true },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                item(key = "topics_list_$activeTabKey") {
                    TelegramSectionGroup(
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        filteredTopics.forEachIndexed { index, item ->
                            androidx.compose.runtime.key(item.topic.id) {
                                TopicListRow(
                                    item = item,
                                    categories = categories,
                                    onClick = { onTopicClick(item.topic.id) }
                                )
                                if (index < filteredTopics.lastIndex) {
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
        val defaultCategoryId = if (activeTabKey !in setOf(TAB_ALL, TAB_WITH_GAPS, TAB_HARD)) {
            activeTabKey
        } else {
            categories.firstOrNull()?.id ?: TopicType.PROGRAMMING_ALGORITHMS.name
        }
        CreateTopicDialog(
            categories = categories,
            initialCategoryId = defaultCategoryId,
            onQuickAddCategory = onAddCategory,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, type, categoryId, iconKey, difficulty ->
                searchQuery = ""
                val matchesActiveTab = when (activeTabKey) {
                    TAB_ALL -> true
                    TAB_WITH_GAPS -> false
                    TAB_HARD -> difficulty >= 4
                    else -> activeTabKey == categoryId
                }
                if (!matchesActiveTab) {
                    activeTabKey = TAB_ALL
                }
                onCreateTopic(title, type, categoryId, iconKey, difficulty)
                showCreateDialog = false
            }
        )
    }

    if (showManageCategoriesDialog) {
        ManageStudyCategoriesDialog(
            categories = categories,
            topics = topics,
            onAddCategory = onAddCategory,
            onUpdateCategory = onUpdateCategory,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { showManageCategoriesDialog = false }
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
    categories: List<StudyCategory>,
    onClick: () -> Unit
) {
    val previewText = NoteBlockCodec.previewLine(item.topic.whatUnderstood).ifBlank {
        NoteBlockCodec.previewLine(item.topic.whatLearned).ifBlank {
            NoteBlockCodec.previewLine(item.topic.thoughts)
        }
    }
    val categoryName = resolveTopicCategoryName(item.topic, categories)
    val topicIcon = resolveTopicIcon(item.topic, categories)
    val isCodingTopic = isTopicProgramming(item.topic, categories)
    val metaLine = buildString {
        append(categoryName)
        append(" · ")
        append("${item.topic.difficulty}/5")
        if (item.materialsCount > 0) append(" · ${item.materialsCount} ист.")
        if (isCodingTopic && item.snippetsCount > 0) {
            append(" · ${item.snippetsCount} код")
        }
        if (item.linksCount > 0) append(" · ${item.linksCount} связ.")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("topic_card_${item.topic.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedIconRing(
            imageVector = topicIcon,
            contentDescription = null,
            tint = CyanAccent,
            ringColor = WhiteAccent.copy(alpha = 0.34f),
            ringSize = 36.dp,
            iconSize = 18.dp,
            containerColor = ObsidianBg
        )
        Spacer(modifier = Modifier.width(12.dp))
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
    categories: List<StudyCategory>,
    initialCategoryId: String,
    onQuickAddCategory: (
        name: String,
        iconKey: String,
        isProgramming: Boolean,
        onAdded: (StudyCategory) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        type: TopicType,
        categoryId: String,
        iconKey: String,
        difficulty: Int
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategoryId by remember(categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == initialCategoryId }?.id
                ?: categories.firstOrNull()?.id
                ?: TopicType.PROGRAMMING_ALGORITHMS.name
        )
    }
    var categoryManuallyPicked by remember { mutableStateOf(false) }
    var customIconKey by remember { mutableStateOf("") }
    var iconManuallyPicked by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showQuickAddCategory by remember { mutableStateOf(false) }
    var difficulty by remember { mutableIntStateOf(3) }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val fallbackIconKey = selectedCategory?.iconKey
        ?: StudyIconCatalog.defaultKeyForTopicType(mapCategoryToTopicType(selectedCategory))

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
                    onValueChange = { updatedTitle ->
                        title = updatedTitle
                        val suggestedIcon = StudyIconCatalog.suggestIconKeyForName(updatedTitle)
                        if (!categoryManuallyPicked && suggestedIcon != null) {
                            val matchingCat = categories.firstOrNull { it.iconKey == suggestedIcon }
                            if (matchingCat != null) {
                                selectedCategoryId = matchingCat.id
                            }
                        }
                        if (!iconManuallyPicked && suggestedIcon != null &&
                            categories.none { it.id == selectedCategoryId && it.iconKey == suggestedIcon }
                        ) {
                            customIconKey = suggestedIcon
                        } else if (!iconManuallyPicked && suggestedIcon == null) {
                            customIconKey = ""
                        }
                    },
                    label = { Text("Название") },
                    placeholder = { Text("Например: Градиентный бустинг") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_topic_title_input")
                )

                Text(
                    text = "Иконка темы",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                StudyIconSelectorRow(
                    selectedIconKey = customIconKey,
                    fallbackIconKey = fallbackIconKey,
                    label = if (!iconManuallyPicked) "По направлению · 50 иконок" else "Выбранная иконка",
                    onClick = { showIconPicker = true },
                    modifier = Modifier.testTag("create_topic_icon_selector")
                )

                Text(
                    text = "Направление",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard
                ) {
                    Column {
                        if (categories.isEmpty()) {
                            Text(
                                text = "Нет разделов — создайте свой ниже",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        } else {
                            categories.forEachIndexed { idx, cat ->
                                val selected = selectedCategoryId == cat.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            selectedCategoryId = cat.id
                                            categoryManuallyPicked = true
                                            if (!iconManuallyPicked) {
                                                customIconKey = ""
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("create_topic_category_${cat.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = StudyIconCatalog.iconForKey(cat.iconKey),
                                            contentDescription = null,
                                            tint = if (selected) CyanAccent else TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                HairlineDivider(startIndent = 14.dp)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showQuickAddCategory = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("create_topic_quick_add_category"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Новое направление…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyanAccent
                            )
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
                onClick = {
                    val mappedType = mapCategoryToTopicType(selectedCategory)
                    val resolvedCatId = selectedCategory?.id ?: mappedType.name
                    onConfirm(title, mappedType, resolvedCatId, customIconKey, difficulty)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_topic_confirm_button")
            ) {
                Text("Создать")
            }
        }
    )

    if (showIconPicker) {
        StudyIconPickerDialog(
            selectedKey = customIconKey.ifBlank { fallbackIconKey },
            title = "Иконка темы (50)",
            allowResetToDefault = true,
            onDismiss = { showIconPicker = false },
            onSelect = { key ->
                customIconKey = key
                iconManuallyPicked = key.isNotBlank()
                showIconPicker = false
            }
        )
    }

    if (showQuickAddCategory) {
        AddOrEditCategoryDialog(
            existingCategory = null,
            onDismiss = { showQuickAddCategory = false },
            onSave = { name, iconKey, isCoding ->
                onQuickAddCategory(name, iconKey, isCoding) { created ->
                    selectedCategoryId = created.id
                    categoryManuallyPicked = true
                    if (!iconManuallyPicked) {
                        customIconKey = ""
                    }
                }
                showQuickAddCategory = false
            }
        )
    }
}

@Composable
private fun ManageStudyCategoriesDialog(
    categories: List<StudyCategory>,
    topics: List<TopicWithCounts>,
    onAddCategory: (
        name: String,
        iconKey: String,
        isProgramming: Boolean,
        onAdded: (StudyCategory) -> Unit
    ) -> Unit,
    onUpdateCategory: (
        id: String,
        name: String,
        iconKey: String,
        isProgramming: Boolean
    ) -> Unit,
    onDeleteCategory: (id: String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingCategory by remember { mutableStateOf<StudyCategory?>(null) }
    var showCreateCategory by remember { mutableStateOf(false) }
    var pendingDeleteCategory by remember { mutableStateOf<StudyCategory?>(null) }

    val countsByCategory = remember(topics) {
        topics.groupingBy { it.topic.effectiveCategoryId }.eachCount()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Разделы изучения",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Вкладки «Все», «С пробелами» и «Сложные» сохраняются всегда",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (categories.isEmpty()) {
                        Text(
                            text = "Все направления удалены. Добавьте свои ниже.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 310.dp)
                        ) {
                            items(categories, key = { it.id }) { cat ->
                                val count = countsByCategory[cat.id] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedIconRing(
                                        imageVector = StudyIconCatalog.iconForKey(cat.iconKey),
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        ringColor = WhiteAccent.copy(alpha = 0.4f),
                                        ringSize = 32.dp,
                                        iconSize = 16.dp,
                                        containerColor = ObsidianBg
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("$count тем")
                                                if (cat.isProgramming) append(" · с кодом")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingCategory = cat },
                                        modifier = Modifier.testTag("edit_category_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Изменить ${cat.name}",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteCategory = cat },
                                        modifier = Modifier.testTag("delete_category_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Удалить ${cat.name}",
                                            tint = CoralRedAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                HairlineDivider(startIndent = 14.dp)
                            }
                        }
                    }
                }

                ElevatedPrimaryButton(
                    onClick = { showCreateCategory = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_new_category_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Добавить направление")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Готово", color = TextPrimary)
            }
        }
    )

    if (showCreateCategory) {
        AddOrEditCategoryDialog(
            existingCategory = null,
            onDismiss = { showCreateCategory = false },
            onSave = { name, iconKey, isCoding ->
                onAddCategory(name, iconKey, isCoding) {}
                showCreateCategory = false
            }
        )
    }

    editingCategory?.let { cat ->
        AddOrEditCategoryDialog(
            existingCategory = cat,
            onDismiss = { editingCategory = null },
            onSave = { name, iconKey, isCoding ->
                onUpdateCategory(cat.id, name, iconKey, isCoding)
                editingCategory = null
            }
        )
    }

    pendingDeleteCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            containerColor = SurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Удалить раздел «${cat.name}»?", color = TextPrimary) },
            text = {
                Text(
                    text = "Вкладка раздела исчезнет, но все ваши темы и конспекты сохранятся во вкладке «Все».",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategory = null }) {
                    Text("Отмена", color = TextSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(cat.id)
                        pendingDeleteCategory = null
                    },
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text("Удалить", color = CoralRedAccent)
                }
            }
        )
    }
}

@Composable
private fun AddOrEditCategoryDialog(
    existingCategory: StudyCategory?,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, isProgramming: Boolean) -> Unit
) {
    var name by remember(existingCategory?.id) { mutableStateOf(existingCategory?.name.orEmpty()) }
    var iconKey by remember(existingCategory?.id) { mutableStateOf(existingCategory?.iconKey ?: "lightbulb") }
    var iconManuallyPicked by remember(existingCategory?.id) { mutableStateOf(existingCategory != null) }
    var isProgramming by remember(existingCategory?.id) { mutableStateOf(existingCategory?.isProgramming ?: false) }
    var codingManuallyToggled by remember(existingCategory?.id) { mutableStateOf(existingCategory != null) }
    var showIconPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (existingCategory == null) "Новое направление" else "Изменить направление",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { updatedName ->
                        name = updatedName
                        if (!iconManuallyPicked) {
                            StudyIconCatalog.suggestIconKeyForName(updatedName)?.let { suggested ->
                                iconKey = suggested
                            }
                        }
                        if (!codingManuallyToggled) {
                            isProgramming = StudyIconCatalog.isLikelyProgrammingName(updatedName)
                        }
                    },
                    label = { Text("Название направления") },
                    placeholder = { Text("Например: Физика, Дизайн, Биоинформатика") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                StudyIconSelectorRow(
                    selectedIconKey = iconKey,
                    fallbackIconKey = "lightbulb",
                    label = "Иконка · 50 вариантов",
                    onClick = { showIconPicker = true },
                    modifier = Modifier.testTag("category_icon_selector")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Раздел с кодом",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Включить хранилище сниппетов кода в темах",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = isProgramming,
                            onCheckedChange = {
                                isProgramming = it
                                codingManuallyToggled = true
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = CyanAccent
                            )
                        )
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
                onClick = { onSave(name.trim(), iconKey, isProgramming) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("category_save_button")
            ) {
                Text(if (existingCategory == null) "Добавить" else "Сохранить")
            }
        }
    )

    if (showIconPicker) {
        StudyIconPickerDialog(
            selectedKey = iconKey,
            title = "Иконка направления (50)",
            allowResetToDefault = false,
            onDismiss = { showIconPicker = false },
            onSelect = { chosen ->
                iconKey = chosen
                iconManuallyPicked = true
                showIconPicker = false
            }
        )
    }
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

