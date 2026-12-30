package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.MaterialKind
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicMaterialEntity
import com.example.data.local.TopicType
import com.example.data.preferences.UserSettings
import com.example.ui.components.CodeHighlightBlock
import com.example.ui.components.DifficultyMeter
import com.example.ui.components.GapSelfCheckCloseDialog
import com.example.ui.components.TechCard
import com.example.ui.components.TopicTypeBadge
import com.example.ui.components.rememberGoogleDriveSyncLauncher
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.difficultyColor
import com.example.ui.theme.difficultyLabel
import com.example.ui.theme.topicTypeColor
import com.example.ui.viewmodel.NodeMindViewModel

enum class TopicSection(val title: String) {
    WHAT_LEARNED("Что выучил"),
    WHAT_UNDERSTOOD("Что понял своими словами"),
    THOUGHTS("Мои мысли и идеи"),
    GAPS("Что ещё нужно понять"),
    SOURCES("Источники"),
    CODE_VAULT("Хранилище кода"),
    AI_STUDIO("Проверка и визуал (LLM)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailScreen(
    topicId: Long,
    initialGapId: Long? = null,
    viewModel: NodeMindViewModel,
    onBack: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onOpenPdf: (filePath: String, title: String) -> Unit
) {
    val topic by viewModel.observeTopic(topicId).collectAsStateWithLifecycle(initialValue = null)
    val gaps by viewModel.observeGapsForTopic(topicId).collectAsStateWithLifecycle(initialValue = emptyList())
    val snippets by viewModel.observeSnippetsForTopic(topicId).collectAsStateWithLifecycle(initialValue = emptyList())
    val materials by viewModel.observeMaterialsForTopic(topicId).collectAsStateWithLifecycle(initialValue = emptyList())
    val links by viewModel.observeLinksForTopic(topicId).collectAsStateWithLifecycle(initialValue = emptyList())
    val aiArtifacts by viewModel.observeAiArtifactsForTopic(topicId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allTopics by viewModel.allTopics.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isLlmBusy by viewModel.isLlmBusy.collectAsStateWithLifecycle()
    val isDriveSyncing by viewModel.isDriveSyncing.collectAsStateWithLifecycle()

    val launchDriveSync = rememberGoogleDriveSyncLauncher(
        onTokenReady = { token -> viewModel.syncSourcesWithGoogleDrive(token, scopeTopicId = topicId) },
        onError = { err -> viewModel.showMessage(err) }
    )

    var activeSection by rememberSaveable {
        mutableStateOf<TopicSection?>(if (initialGapId != null) TopicSection.GAPS else null)
    }
    var showEditMetaDialog by remember { mutableStateOf(false) }
    var showDeleteTopicConfirm by remember { mutableStateOf(false) }
    var showAddCodeDialog by remember { mutableStateOf(false) }
    var editingSnippet by remember { mutableStateOf<CodeSnippetEntity?>(null) }
    var showAddLinkMaterialDialog by remember { mutableStateOf(false) }
    var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }
    var showAddGraphLinkDialog by remember { mutableStateOf(false) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingPdfUri = uri
        }
    }

    val currentTopic = topic
    if (currentTopic == null) {
        Scaffold(
            containerColor = ObsidianBg,
            topBar = {
                TopAppBar(
                    title = { Text("Загрузка темы...") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceLow)
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Тема не найдена", color = TextSecondary)
            }
        }
        return
    }

    // If topic type changed to non-programming while in code vault, return to hub
    LaunchedEffect(currentTopic.type, activeSection) {
        if (activeSection == TopicSection.CODE_VAULT && !currentTopic.type.isProgrammingType) {
            activeSection = null
        }
    }

    // Back gesture inside a full-screen section returns to the Topic Hub
    BackHandler(enabled = activeSection != null) {
        activeSection = null
    }

    val section = activeSection
    if (section != null) {
        when (section) {
            TopicSection.WHAT_LEARNED -> FullScreenNoteSection(
                topicTitle = currentTopic.title,
                sectionTitle = section.title,
                accentColor = CyanAccent,
                placeholder = "Запишите факты, определения, ключевые формулы и тезисы, которые вы выучили...",
                initialText = currentTopic.whatLearned,
                onBack = { draft ->
                    if (draft != currentTopic.whatLearned) {
                        viewModel.updateTopic(currentTopic.copy(whatLearned = draft))
                    }
                    activeSection = null
                },
                onSave = { draft ->
                    viewModel.updateTopic(currentTopic.copy(whatLearned = draft))
                }
            )
            TopicSection.WHAT_UNDERSTOOD -> FullScreenNoteSection(
                topicTitle = currentTopic.title,
                sectionTitle = section.title,
                accentColor = EmeraldAccent,
                placeholder = "Объясните тему простыми словами, зафиксируйте интуицию, ментальную модель и аналогии...",
                initialText = currentTopic.whatUnderstood,
                onBack = { draft ->
                    if (draft != currentTopic.whatUnderstood) {
                        viewModel.updateTopic(currentTopic.copy(whatUnderstood = draft))
                    }
                    activeSection = null
                },
                onSave = { draft ->
                    viewModel.updateTopic(currentTopic.copy(whatUnderstood = draft))
                }
            )
            TopicSection.THOUGHTS -> FullScreenNoteSection(
                topicTitle = currentTopic.title,
                sectionTitle = section.title,
                accentColor = VioletAccent,
                placeholder = "Ваши идеи, гипотезы, неожиданные связи и мысли, где это можно применить...",
                initialText = currentTopic.thoughts,
                onBack = { draft ->
                    if (draft != currentTopic.thoughts) {
                        viewModel.updateTopic(currentTopic.copy(thoughts = draft))
                    }
                    activeSection = null
                },
                onSave = { draft ->
                    viewModel.updateTopic(currentTopic.copy(thoughts = draft))
                }
            )
            TopicSection.GAPS -> FullScreenSectionScaffold(
                sectionTitle = section.title,
                topicTitle = currentTopic.title,
                accentColor = AmberAccent,
                onBack = { activeSection = null }
            ) { innerPadding ->
                TopicGapsTab(
                    topic = currentTopic,
                    gaps = gaps,
                    highlightGapId = initialGapId,
                    settings = settings,
                    onAddGap = { viewModel.addGap(topicId, it) },
                    onSaveDraft = { gapId, text -> viewModel.saveGapExplanationDraft(gapId, text) },
                    onMarkReviewed = { viewModel.markGapReviewed(it) },
                    onResolveGap = { gapId, explanation, publishTg ->
                        viewModel.resolveGapWithConfirmation(gapId, explanation, publishTg)
                    },
                    onReopenGap = { viewModel.reopenGap(it) },
                    onDeleteGap = { viewModel.deleteGap(it) },
                    onPublishGapToTelegram = { viewModel.publishExistingGapToTelegram(it) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            TopicSection.SOURCES -> FullScreenSectionScaffold(
                sectionTitle = section.title,
                topicTitle = currentTopic.title,
                accentColor = CyanAccent,
                onBack = { activeSection = null }
            ) { innerPadding ->
                TopicSourcesTab(
                    materials = materials,
                    isDriveSyncing = isDriveSyncing,
                    onImportPdfClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    onAddLinkClick = { showAddLinkMaterialDialog = true },
                    onSyncGoogleDriveClick = launchDriveSync,
                    onOpenPdf = onOpenPdf,
                    onDeleteMaterial = { viewModel.deleteMaterial(it) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            TopicSection.CODE_VAULT -> FullScreenSectionScaffold(
                sectionTitle = section.title,
                topicTitle = currentTopic.title,
                accentColor = IndigoAccent,
                onBack = { activeSection = null }
            ) { innerPadding ->
                TopicCodeVaultTab(
                    topic = currentTopic,
                    snippets = snippets,
                    onAddClick = { showAddCodeDialog = true },
                    onEditClick = { editingSnippet = it },
                    onDeleteClick = { viewModel.deleteCodeSnippet(it) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            TopicSection.AI_STUDIO -> FullScreenSectionScaffold(
                sectionTitle = section.title,
                topicTitle = currentTopic.title,
                accentColor = VioletAccent,
                onBack = { activeSection = null }
            ) { innerPadding ->
                TopicAiStudioSection(
                    topic = currentTopic,
                    gaps = gaps,
                    artifacts = aiArtifacts,
                    settings = settings,
                    isLlmBusy = isLlmBusy,
                    onRunKnowledgeCheck = { focus -> viewModel.runLlmKnowledgeCheck(currentTopic, gaps, focus) },
                    onGenerateDiagram = { instruction -> viewModel.generateOrRefineDiagram(currentTopic, instruction) },
                    onRefineDiagram = { art, instruction -> viewModel.generateOrRefineDiagram(currentTopic, instruction, art) },
                    onSaveEditedDiagram = { art, updatedSpec -> viewModel.saveEditedDiagram(art, updatedSpec) },
                    onGenerateImage = { prompt -> viewModel.generateOrRegenerateKnowledgeImage(currentTopic, prompt) },
                    onRegenerateImage = { art, feedback -> viewModel.generateOrRegenerateKnowledgeImage(currentTopic, feedback, art) },
                    onDeleteArtifact = { viewModel.deleteAiArtifact(it) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    } else {
        // Topic Hub: tappable full-screen section tabs + graph links
        val openGapsCount = gaps.count { !it.isResolved }
        val resolvedGapsCount = gaps.count { it.isResolved }
        val topicMap = remember(allTopics) { allTopics.associateBy { it.id } }

        Scaffold(
            containerColor = ObsidianBg,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentTopic.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${currentTopic.type.displayName} · Сложность ${currentTopic.difficulty}/5",
                                style = MaterialTheme.typography.labelSmall,
                                color = topicTypeColor(currentTopic.type)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("topic_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Назад",
                                tint = TextPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showEditMetaDialog = true },
                            modifier = Modifier.testTag("topic_edit_meta_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Изменить параметры темы",
                                tint = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.publishTopicSummaryToTelegram(topicId) },
                            modifier = Modifier.testTag("topic_publish_telegram_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = "Опубликовать конспект в Telegram",
                                tint = TelegramBlue
                            )
                        }
                        IconButton(
                            onClick = { showDeleteTopicConfirm = true },
                            modifier = Modifier.testTag("topic_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Удалить тему",
                                tint = CoralRedAccent
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceLow)
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "meta_summary") {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TopicTypeBadge(type = currentTopic.type)
                            DifficultyMeter(difficulty = currentTopic.difficulty)
                        }
                    }
                }

                item(key = "tab_what_learned") {
                    SectionTabCard(
                        title = TopicSection.WHAT_LEARNED.title,
                        preview = currentTopic.whatLearned.ifBlank { "Нажмите, чтобы открыть на весь экран и записать изученное" },
                        isPlaceholder = currentTopic.whatLearned.isBlank(),
                        icon = Icons.Rounded.MenuBook,
                        accent = CyanAccent,
                        badgeText = if (currentTopic.whatLearned.isNotBlank()) "${currentTopic.whatLearned.length} симв." else null,
                        onClick = { activeSection = TopicSection.WHAT_LEARNED },
                        testTag = "section_tab_what_learned"
                    )
                }

                item(key = "tab_what_understood") {
                    SectionTabCard(
                        title = TopicSection.WHAT_UNDERSTOOD.title,
                        preview = currentTopic.whatUnderstood.ifBlank { "Нажмите, чтобы сформулировать понимание своими словами" },
                        isPlaceholder = currentTopic.whatUnderstood.isBlank(),
                        icon = Icons.Rounded.Psychology,
                        accent = EmeraldAccent,
                        badgeText = if (currentTopic.whatUnderstood.isNotBlank()) "${currentTopic.whatUnderstood.length} симв." else null,
                        onClick = { activeSection = TopicSection.WHAT_UNDERSTOOD },
                        testTag = "section_tab_what_understood"
                    )
                }

                item(key = "tab_thoughts") {
                    SectionTabCard(
                        title = TopicSection.THOUGHTS.title,
                        preview = currentTopic.thoughts.ifBlank { "Нажмите, чтобы записать мысли, гипотезы и идеи" },
                        isPlaceholder = currentTopic.thoughts.isBlank(),
                        icon = Icons.Rounded.Lightbulb,
                        accent = VioletAccent,
                        badgeText = if (currentTopic.thoughts.isNotBlank()) "${currentTopic.thoughts.length} симв." else null,
                        onClick = { activeSection = TopicSection.THOUGHTS },
                        testTag = "section_tab_thoughts"
                    )
                }

                item(key = "tab_gaps") {
                    val gapPreview = when {
                        openGapsCount > 0 -> gaps.firstOrNull { !it.isResolved }?.question ?: "Открыто вопросов: $openGapsCount"
                        resolvedGapsCount > 0 -> "Все вопросы разобраны ($resolvedGapsCount)"
                        else -> "Нажмите, чтобы добавить непонятые вопросы для повторений"
                    }
                    SectionTabCard(
                        title = TopicSection.GAPS.title,
                        preview = gapPreview,
                        isPlaceholder = openGapsCount == 0 && resolvedGapsCount == 0,
                        icon = Icons.Rounded.ErrorOutline,
                        accent = if (openGapsCount > 0) CoralRedAccent else AmberAccent,
                        badgeText = if (openGapsCount > 0) "Открыто: $openGapsCount" else if (resolvedGapsCount > 0) "Закрыто: $resolvedGapsCount" else null,
                        onClick = { activeSection = TopicSection.GAPS },
                        testTag = "section_tab_gaps"
                    )
                }

                item(key = "tab_sources") {
                    val sourcePreview = if (materials.isEmpty()) {
                        "Добавьте PDF-файлы или ссылки на источники с описанием"
                    } else {
                        materials.take(2).joinToString(" · ") { it.title }
                    }
                    SectionTabCard(
                        title = TopicSection.SOURCES.title,
                        preview = sourcePreview,
                        isPlaceholder = materials.isEmpty(),
                        icon = Icons.Rounded.PictureAsPdf,
                        accent = CyanAccent,
                        badgeText = if (materials.isNotEmpty()) "${materials.size}" else null,
                        onClick = { activeSection = TopicSection.SOURCES },
                        testTag = "section_tab_sources"
                    )
                }

                // Code Vault ONLY for Программирование и Алгоритмы & Машинное обучение
                if (currentTopic.type.isProgrammingType) {
                    item(key = "tab_code_vault") {
                        val codePreview = if (snippets.isEmpty()) {
                            "Сохраняйте сниппеты кода, решения и алгоритмы"
                        } else {
                            snippets.take(2).joinToString(" · ") { "${it.title} (${it.language})" }
                        }
                        SectionTabCard(
                            title = TopicSection.CODE_VAULT.title,
                            preview = codePreview,
                            isPlaceholder = snippets.isEmpty(),
                            icon = Icons.Rounded.Code,
                            accent = IndigoAccent,
                            badgeText = if (snippets.isNotEmpty()) "${snippets.size}" else null,
                            onClick = { activeSection = TopicSection.CODE_VAULT },
                            testTag = "section_tab_code_vault"
                        )
                    }
                }

                item(key = "tab_ai_studio") {
                    val aiPreview = if (aiArtifacts.isEmpty()) {
                        "Проверка понимания LLM, редактируемые диаграммы и картинки знаний"
                    } else {
                        aiArtifacts.take(2).joinToString(" · ") { it.title }
                    }
                    SectionTabCard(
                        title = TopicSection.AI_STUDIO.title,
                        preview = aiPreview,
                        isPlaceholder = aiArtifacts.isEmpty(),
                        icon = Icons.Rounded.AutoAwesome,
                        accent = VioletAccent,
                        badgeText = if (aiArtifacts.isNotEmpty()) "${aiArtifacts.size}" else null,
                        onClick = { activeSection = TopicSection.AI_STUDIO },
                        testTag = "section_tab_ai_studio"
                    )
                }

                item(key = "graph_links_card") {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Hub, contentDescription = null, tint = IndigoAccent)
                                Text("Связи в графе (${links.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            TextButton(
                                onClick = { showAddGraphLinkDialog = true },
                                modifier = Modifier.testTag("add_topic_link_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = CyanAccent)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Связать", color = CyanAccent)
                            }
                        }

                        if (links.isEmpty()) {
                            Text(
                                text = "Свяжите эту тему с другими для отображения в графе знаний.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                links.forEach { link ->
                                    val otherId = if (link.sourceTopicId == currentTopic.id) link.targetTopicId else link.sourceTopicId
                                    val other = topicMap[otherId]
                                    if (other != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = ObsidianBg,
                                            border = BorderStroke(1.dp, BorderSubtle),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onOpenTopic(other.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = link.relationLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = IndigoAccent
                                                    )
                                                    Text(
                                                        text = other.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = TextPrimary
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.deleteTopicLink(link.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = "Удалить связь",
                                                        tint = TextMuted,
                                                        modifier = Modifier.size(18.dp)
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
    }

    if (showEditMetaDialog) {
        EditTopicMetaDialog(
            topic = currentTopic,
            onDismiss = { showEditMetaDialog = false },
            onSave = { updated ->
                viewModel.updateTopic(updated)
                showEditMetaDialog = false
            }
        )
    }

    if (showDeleteTopicConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteTopicConfirm = false },
            containerColor = SurfaceElevated,
            title = { Text("Удалить тему?", color = TextPrimary) },
            text = {
                Text(
                    "Все связанные непонятые вопросы, сниппеты кода, PDF-файлы и связи графа для «${currentTopic.title}» будут удалены.",
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteTopicConfirm = false }) { Text("Отмена") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteTopicConfirm = false
                        viewModel.deleteTopic(topicId, onDeleted = onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRedAccent)
                ) {
                    Text("Удалить")
                }
            }
        )
    }

    if (showAddCodeDialog || editingSnippet != null) {
        CodeSnippetEditorDialog(
            initial = editingSnippet,
            onDismiss = {
                showAddCodeDialog = false
                editingSnippet = null
            },
            onSave = { title, lang, code, notes ->
                val existing = editingSnippet
                if (existing != null) {
                    viewModel.updateCodeSnippet(
                        existing.copy(title = title, language = lang, code = code, notes = notes)
                    )
                } else {
                    viewModel.addCodeSnippet(topicId, title, lang, code, notes)
                }
                showAddCodeDialog = false
                editingSnippet = null
            }
        )
    }

    if (showAddLinkMaterialDialog) {
        AddLinkMaterialDialog(
            onDismiss = { showAddLinkMaterialDialog = false },
            onAdd = { title, url, description ->
                viewModel.addLinkMaterial(topicId, title, url, description)
                showAddLinkMaterialDialog = false
            }
        )
    }

    pendingPdfUri?.let { uri ->
        ImportPdfMetadataDialog(
            onDismiss = { pendingPdfUri = null },
            onConfirm = { customTitle, description ->
                viewModel.importPdfMaterial(
                    topicId = topicId,
                    uri = uri,
                    customTitle = customTitle.takeIf { it.isNotBlank() },
                    description = description
                )
                pendingPdfUri = null
            }
        )
    }

    if (showAddGraphLinkDialog) {
        AddTopicLinkDialog(
            currentTopicId = topicId,
            availableTopics = allTopics.filter { it.id != topicId },
            onDismiss = { showAddGraphLinkDialog = false },
            onCreateLink = { targetId, label ->
                viewModel.addTopicLink(topicId, targetId, label)
                showAddGraphLinkDialog = false
            }
        )
    }
}

@Composable
private fun SectionTabCard(
    title: String,
    preview: String,
    isPlaceholder: Boolean,
    icon: ImageVector,
    accent: Color,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String
) {
    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        borderColor = accent.copy(alpha = if (isPlaceholder) 0.25f else 0.55f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPlaceholder) TextMuted else TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Открыть раздел $title",
                tint = TextMuted
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullScreenSectionScaffold(
    sectionTitle: String,
    topicTitle: String,
    accentColor: Color,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = topicTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("section_fullscreen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Вернуться к теме",
                            tint = TextPrimary
                        )
                    }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceLow)
            )
        },
        content = content
    )
}

@Composable
private fun FullScreenNoteSection(
    topicTitle: String,
    sectionTitle: String,
    accentColor: Color,
    placeholder: String,
    initialText: String,
    onBack: (String) -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
    val hasChanges = draft != initialText

    BackHandler {
        onBack(draft)
    }

    FullScreenSectionScaffold(
        sectionTitle = sectionTitle,
        topicTitle = topicTitle,
        accentColor = accentColor,
        onBack = { onBack(draft) },
        actions = {
            if (hasChanges) {
                IconButton(
                    onClick = { onSave(draft) },
                    modifier = Modifier.testTag("section_note_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = "Сохранить заметку",
                        tint = accentColor
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(placeholder, color = TextMuted) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = BorderSubtle,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("section_fullscreen_editor")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Символов: ${draft.length}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Button(
                    onClick = {
                        onSave(draft)
                    },
                    enabled = hasChanges,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBg,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier.testTag("section_note_save_cta")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasChanges) "Сохранить" else "Сохранено")
                }
            }
        }
    }
}

@Composable
private fun EditTopicMetaDialog(
    topic: TopicEntity,
    onDismiss: () -> Unit,
    onSave: (TopicEntity) -> Unit
) {
    var title by remember(topic.id) { mutableStateOf(topic.title) }
    var selectedType by remember(topic.id) { mutableStateOf(topic.type) }
    var difficulty by remember(topic.id) { mutableIntStateOf(topic.difficulty) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Параметры темы", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название темы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Тип темы", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopicType.entries.forEach { type ->
                        val color = topicTypeColor(type)
                        val selected = selectedType == type
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedType = type },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) color.copy(alpha = 0.2f) else SurfaceCard,
                            border = BorderStroke(1.dp, if (selected) color else BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                    text = "Сложность: $difficulty/5 (${difficultyLabel(difficulty)})",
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
                                .clickable { difficulty = lvl },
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        topic.copy(
                            title = title.trim().ifBlank { topic.title },
                            type = selectedType,
                            difficulty = difficulty
                        )
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg)
            ) {
                Text("Сохранить")
            }
        }
    )
}

@Composable
private fun TopicGapsTab(
    topic: TopicEntity,
    gaps: List<KnowledgeGapEntity>,
    highlightGapId: Long?,
    settings: UserSettings,
    onAddGap: (String) -> Unit,
    onSaveDraft: (Long, String) -> Unit,
    onMarkReviewed: (Long) -> Unit,
    onResolveGap: (Long, String, Boolean) -> Unit,
    onReopenGap: (Long) -> Unit,
    onDeleteGap: (Long) -> Unit,
    onPublishGapToTelegram: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var newQuestion by remember { mutableStateOf("") }
    var gapPendingSelfCheck by remember { mutableStateOf<Pair<KnowledgeGapEntity, String>?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AmberAccent.copy(alpha = 0.4f)
            ) {
                Text(
                    text = "Добавить непонятый вопрос",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Приложение будет напоминать о вопросе пушами. Закрыть его можно только после написания объяснения от ${settings.minExplanationLength} символов.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = newQuestion,
                    onValueChange = { newQuestion = it },
                    placeholder = { Text("Что именно остаётся непонятным?") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_gap_question_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddGap(newQuestion)
                        newQuestion = ""
                    },
                    enabled = newQuestion.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberAccent,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_gap_submit_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Зафиксировать пробел")
                }
            }
        }

        if (gaps.isEmpty()) {
            item {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "В этой теме пока нет зафиксированных пробелов.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(gaps, key = { it.id }) { gap ->
                GapWorkCard(
                    gap = gap,
                    isHighlighted = gap.id == highlightGapId,
                    minLength = settings.minExplanationLength,
                    onSaveDraft = { onSaveDraft(gap.id, it) },
                    onMarkReviewed = { onMarkReviewed(gap.id) },
                    onRequestClose = { explanation -> gapPendingSelfCheck = gap to explanation },
                    onReopen = { onReopenGap(gap.id) },
                    onDelete = { onDeleteGap(gap.id) },
                    onPublishTelegram = { onPublishGapToTelegram(gap.id) }
                )
            }
        }
    }

    gapPendingSelfCheck?.let { (gap, explanation) ->
        GapSelfCheckCloseDialog(
            topicTitle = topic.title,
            question = gap.question,
            explanation = explanation,
            defaultPublishToTelegram = settings.autoPublishDefault,
            telegramConfigured = settings.isTelegramConfigured,
            channelLabel = settings.channelId,
            onDismiss = { gapPendingSelfCheck = null },
            onConfirmClose = { publishTg ->
                onResolveGap(gap.id, explanation, publishTg)
                gapPendingSelfCheck = null
            }
        )
    }
}

@Composable
private fun GapWorkCard(
    gap: KnowledgeGapEntity,
    isHighlighted: Boolean,
    minLength: Int,
    onSaveDraft: (String) -> Unit,
    onMarkReviewed: () -> Unit,
    onRequestClose: (String) -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
    onPublishTelegram: () -> Unit
) {
    var draftExplanation by remember(gap.id, gap.isResolved) { mutableStateOf(gap.explanation) }
    val cleanLength = draftExplanation.trim().length
    val progress = (cleanLength.toFloat() / minLength.coerceAtLeast(1)).coerceIn(0f, 1f)
    val canClose = cleanLength >= minLength

    val borderColor = when {
        isHighlighted -> CyanAccent
        gap.isResolved -> EmeraldAccent.copy(alpha = 0.4f)
        else -> CoralRedAccent.copy(alpha = 0.45f)
    }

    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gap_card_${gap.id}"),
        borderColor = borderColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (gap.isResolved) EmeraldAccent.copy(alpha = 0.16f) else CoralRedAccent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = if (gap.isResolved) "Разобрано" else "Требует объяснения",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (gap.isResolved) EmeraldAccent else CoralRedAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Повторений: ${gap.reviewedCount} · Пушей: ${gap.remindedCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Удалить вопрос",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = gap.question,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (!gap.isResolved) {
            OutlinedTextField(
                value = draftExplanation,
                onValueChange = {
                    draftExplanation = it
                    onSaveDraft(it)
                },
                label = { Text("Моё объяснение для себя") },
                placeholder = { Text("Объясните суть простыми словами, как будто учите другого...") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gap_explanation_input_${gap.id}")
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                    "Объяснение готово ($cleanLength симв.) — можно пройти самопроверку и закрыть"
                } else {
                    "Для закрытия напишите ещё ${minLength - cleanLength} симв. ($cleanLength / $minLength)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (canClose) EmeraldAccent else AmberAccent
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onMarkReviewed,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gap_review_button_${gap.id}"),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Повторил")
                }
                Button(
                    onClick = { onRequestClose(draftExplanation) },
                    enabled = canClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = ObsidianBg,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("gap_close_button_${gap.id}")
                ) {
                    Icon(
                        imageVector = if (canClose) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Закрыть")
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = gap.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (gap.publishedToTelegram) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TelegramBlue.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(14.dp))
                            Text("В Telegram", style = MaterialTheme.typography.labelSmall, color = TelegramBlue)
                        }
                    }
                } else {
                    TextButton(onClick = onPublishTelegram) {
                        Icon(Icons.Rounded.Send, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("В Telegram", color = TelegramBlue)
                    }
                }
                TextButton(onClick = onReopen) {
                    Text("Открыть снова", color = AmberAccent)
                }
            }
        }
    }
}

@Composable
private fun TopicCodeVaultTab(
    topic: TopicEntity,
    snippets: List<CodeSnippetEntity>,
    onAddClick: () -> Unit,
    onEditClick: (CodeSnippetEntity) -> Unit,
    onDeleteClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var copiedId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            kotlinx.coroutines.delay(1500)
            copiedId = null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CyanAccent.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Хранилище кода",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanAccent
                        )
                        Text(
                            text = "Решения, шаблоны алгоритмов и эксперименты по теме «${topic.title}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("add_code_snippet_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Код")
                    }
                }
            }
        }

        if (snippets.isEmpty()) {
            item {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(32.dp))
                        Text("Хранилище кода пока пусто", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            "Сохраняйте сюда эталонные решения, модели ML и сложные функции.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(snippets, key = { it.id }) { snippet ->
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = IndigoAccent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = snippet.language,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IndigoAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = snippet.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(snippet.code))
                                    copiedId = snippet.id
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Скопировать код",
                                    tint = if (copiedId == snippet.id) EmeraldAccent else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onEditClick(snippet) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Редактировать код",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteClick(snippet.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить сниппет",
                                    tint = CoralRedAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    CodeHighlightBlock(code = snippet.code, language = snippet.language)

                    if (snippet.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = snippet.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicSourcesTab(
    materials: List<TopicMaterialEntity>,
    isDriveSyncing: Boolean,
    onImportPdfClick: () -> Unit,
    onAddLinkClick: () -> Unit,
    onSyncGoogleDriveClick: () -> Unit,
    onOpenPdf: (filePath: String, title: String) -> Unit,
    onDeleteMaterial: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onImportPdfClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_pdf_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralRedAccent,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Добавить PDF")
                    }
                    OutlinedButton(
                        onClick = onAddLinkClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_link_material_button"),
                        border = BorderStroke(1.dp, CyanAccent)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ссылка", color = CyanAccent)
                    }
                }

                OutlinedButton(
                    onClick = onSyncGoogleDriveClick,
                    enabled = !isDriveSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sources_sync_drive_button"),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.75f))
                ) {
                    if (isDriveSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Синхронизация с Google Диском...", color = EmeraldAccent)
                    } else {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Синхронизировать источники с Google Диском", color = EmeraldAccent)
                    }
                }
            }
        }

        if (materials.isEmpty()) {
            item {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Прикрепите PDF-книги, статьи, лекции или ссылки с кратким описанием. PDF сохраняются локально, открываются офлайн и могут синхронизироваться с папкой «NodeMind Sources» на Google Диске.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(materials, key = { it.id }) { mat ->
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (mat.kind == MaterialKind.PDF) {
                            onOpenPdf(mat.uriOrUrl, mat.title)
                        } else {
                            val normalizedUrl = if (mat.uriOrUrl.startsWith("http://") || mat.uriOrUrl.startsWith("https://")) {
                                mat.uriOrUrl
                            } else {
                                "https://${mat.uriOrUrl}"
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)))
                            }
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (mat.kind == MaterialKind.PDF) {
                                        CoralRedAccent.copy(alpha = 0.16f)
                                    } else {
                                        CyanAccent.copy(alpha = 0.16f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (mat.kind == MaterialKind.PDF) {
                                    Icons.Rounded.PictureAsPdf
                                } else {
                                    Icons.AutoMirrored.Rounded.OpenInNew
                                },
                                contentDescription = null,
                                tint = if (mat.kind == MaterialKind.PDF) CoralRedAccent else CyanAccent
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mat.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (mat.kind == MaterialKind.PDF) {
                                    if (mat.pageCount > 0) "Локальный PDF · ${mat.pageCount} стр." else "Локальный PDF"
                                } else {
                                    mat.uriOrUrl
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (mat.driveSyncedAt != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = "Синхронизировано с Google Диском",
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "На Google Диске",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent
                                    )
                                }
                            }
                            if (mat.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mat.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteMaterial(mat.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Удалить источник",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeSnippetEditorDialog(
    initial: CodeSnippetEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, language: String, code: String, notes: String) -> Unit
) {
    val languages = listOf("Python", "Kotlin", "C++", "TypeScript", "Java", "Go", "Rust", "SQL", "Bash")
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var language by remember(initial) { mutableStateOf(initial?.language ?: "Python") }
    var code by remember(initial) { mutableStateOf(initial?.code ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (initial == null) "Новый фрагмент кода" else "Редактировать сниппет",
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название сниппета *") },
                    placeholder = { Text("Например: Бинарный поиск по ответу") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(languages) { lang ->
                        FilterChip(
                            selected = language.equals(lang, ignoreCase = true),
                            onClick = { language = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IndigoAccent.copy(alpha = 0.22f),
                                selectedLabelColor = IndigoAccent
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Код *") },
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Комментарий / сложность O(...)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, language, code, notes) },
                enabled = title.isNotBlank() && code.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg)
            ) {
                Text("Сохранить")
            }
        }
    )
}

@Composable
private fun AddLinkMaterialDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, url: String, description: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Добавить источник (ссылка)", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название источника") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL *") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Описание (опционально)") },
                    placeholder = { Text("Чем полезен этот источник, какие главы важны...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        confirmButton = {
            Button(
                onClick = { onAdd(title, url, description) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg)
            ) {
                Text("Добавить")
            }
        }
    )
}

@Composable
private fun ImportPdfMetadataDialog(
    onDismiss: () -> Unit,
    onConfirm: (customTitle: String, description: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Сохранить PDF-источник", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название (если пусто — имя файла)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Описание (опционально)") },
                    placeholder = { Text("Например: Глава 3–4, разбор теоремы...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, description) },
                colors = ButtonDefaults.buttonColors(containerColor = CoralRedAccent, contentColor = TextPrimary)
            ) {
                Text("Сохранить PDF")
            }
        }
    )
}

@Composable
fun AddTopicLinkDialog(
    currentTopicId: Long,
    availableTopics: List<TopicEntity>,
    onDismiss: () -> Unit,
    onCreateLink: (targetTopicId: Long, relationLabel: String) -> Unit
) {
    val relationPresets = listOf("связано с", "основано на", "применяется в", "расширяет", "противопоставлено")
    var selectedTargetId by remember { mutableStateOf(availableTopics.firstOrNull()?.id) }
    var relationLabel by remember { mutableStateOf(relationPresets.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Связать тему в графе", color = TextPrimary) },
        text = {
            if (availableTopics.isEmpty()) {
                Text(
                    "Создайте ещё хотя бы одну тему, чтобы связать их в графе знаний.",
                    color = TextSecondary
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Выберите целевую тему:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    availableTopics.forEach { target ->
                        val selected = selectedTargetId == target.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) CyanAccent.copy(alpha = 0.16f) else ObsidianBg,
                            border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTargetId = target.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(target.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                TopicTypeBadge(type = target.type)
                            }
                        }
                    }

                    Text("Тип связи:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(relationPresets) { preset ->
                            FilterChip(
                                selected = relationLabel == preset,
                                onClick = { relationLabel = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = relationLabel,
                        onValueChange = { relationLabel = it },
                        label = { Text("Подпись связи") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        confirmButton = {
            Button(
                onClick = {
                    val target = selectedTargetId
                    if (target != null && target != currentTopicId) {
                        onCreateLink(target, relationLabel)
                    }
                },
                enabled = selectedTargetId != null && availableTopics.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg)
            ) {
                Text("Связать")
            }
        }
    )
}
