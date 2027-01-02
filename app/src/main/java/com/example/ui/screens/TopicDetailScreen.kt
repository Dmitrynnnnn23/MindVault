package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.MaterialKind
import com.example.data.local.NoteBlockCodec
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicMaterialEntity
import com.example.data.local.TopicType
import com.example.data.preferences.StudyCategory
import com.example.data.preferences.UserSettings
import com.example.ui.components.CodeEditorWithLineNumbers
import com.example.ui.components.CodeHighlightBlock
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.GapSelfCheckCloseDialog
import com.example.ui.components.HairlineDivider
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.StudyIconCatalog
import com.example.ui.components.StudyIconPickerDialog
import com.example.ui.components.StudyIconSelectorRow
import com.example.ui.components.TechCard
import com.example.ui.components.TelegramSectionGroup
import com.example.ui.components.TopicTypeBadge
import com.example.ui.components.buttonDepthShadow
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.isTopicProgramming
import com.example.ui.components.launchSavePdfsToGoogleDriveApp
import com.example.ui.components.rememberGoogleDriveSyncLauncher
import com.example.ui.components.resolveTopicCategoryName
import com.example.ui.components.resolveTopicIcon
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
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
import com.example.ui.theme.WhiteAccent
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
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = { Text("Загрузка темы...", style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            OutlinedIconRing(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Назад",
                                tint = TextPrimary,
                                ringSize = 32.dp,
                                iconSize = 17.dp
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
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

    val isCodingTopic = isTopicProgramming(currentTopic, settings.studyCategories)

    // If topic type changed to non-programming while in code vault, return to hub
    LaunchedEffect(isCodingTopic, activeSection) {
        if (activeSection == TopicSection.CODE_VAULT && !isCodingTopic) {
            activeSection = null
        }
    }

    // Back gesture inside a full-screen section returns to the Topic Hub
    BackHandler(enabled = activeSection != null) {
        activeSection = null
    }

    AnimatedContent(
        targetState = activeSection,
        transitionSpec = {
            if (targetState != null && initialState == null) {
                (slideInHorizontally(
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    initialOffsetX = { it / 4 }
                ) + fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffsetX = { -it / 10 }
                        ) + fadeOut(animationSpec = tween(170))
                    )
            } else if (targetState == null && initialState != null) {
                (slideInHorizontally(
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    initialOffsetX = { -it / 6 }
                ) + fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffsetX = { it / 4 }
                        ) + fadeOut(animationSpec = tween(170))
                    )
            } else {
                fadeIn(tween(200)) togetherWith fadeOut(tween(160))
            }
        },
        label = "topic_section_transition"
    ) { section ->
    if (section != null) {
        when (section) {
            TopicSection.WHAT_LEARNED -> FullScreenBentoNoteSection(
                topicTitle = currentTopic.title,
                sectionTitle = section.title,
                starterSentence = currentTopic.type.starterLearned,
                initialRawText = currentTopic.whatLearned,
                onBack = { encoded ->
                    if (encoded != currentTopic.whatLearned) {
                        viewModel.updateTopic(currentTopic.copy(whatLearned = encoded))
                    }
                    activeSection = null
                },
                onSave = { encoded ->
                    viewModel.updateTopic(currentTopic.copy(whatLearned = encoded))
                }
            )
            TopicSection.WHAT_UNDERSTOOD -> FullScreenBentoNoteSection(
                topicTitle = currentTopic.title,
                sectionTitle = section.title,
                starterSentence = currentTopic.type.starterUnderstood,
                initialRawText = currentTopic.whatUnderstood,
                onBack = { encoded ->
                    if (encoded != currentTopic.whatUnderstood) {
                        viewModel.updateTopic(currentTopic.copy(whatUnderstood = encoded))
                    }
                    activeSection = null
                },
                onSave = { encoded ->
                    viewModel.updateTopic(currentTopic.copy(whatUnderstood = encoded))
                }
            )
            TopicSection.THOUGHTS -> FullScreenBentoNoteSection(
                topicTitle = currentTopic.title,
                sectionTitle = section.title,
                starterSentence = currentTopic.type.starterThoughts,
                initialRawText = currentTopic.thoughts,
                onBack = { encoded ->
                    if (encoded != currentTopic.thoughts) {
                        viewModel.updateTopic(currentTopic.copy(thoughts = encoded))
                    }
                    activeSection = null
                },
                onSave = { encoded ->
                    viewModel.updateTopic(currentTopic.copy(thoughts = encoded))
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
                val localContext = LocalContext.current
                TopicSourcesTab(
                    materials = materials,
                    isDriveSyncing = isDriveSyncing,
                    onImportPdfClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    onAddLinkClick = { showAddLinkMaterialDialog = true },
                    onSharePdfsToDriveClick = {
                        viewModel.prepareShareablePdfUris(scopeTopicId = topicId) { uris ->
                            launchSavePdfsToGoogleDriveApp(localContext, uris)
                                .onSuccess {
                                    viewModel.showMessage("Открыт Google Диск для сохранения PDF (${uris.size} шт.)")
                                }
                                .onFailure { e ->
                                    viewModel.showMessage(e.localizedMessage ?: "Сначала добавьте PDF в эту тему")
                                }
                        }
                    },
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
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column {
                    TopAppBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedIconRing(
                                    imageVector = resolveTopicIcon(currentTopic, settings.studyCategories),
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    ringColor = WhiteAccent.copy(alpha = 0.36f),
                                    ringSize = 32.dp,
                                    iconSize = 16.dp,
                                    containerColor = SurfaceCard
                                )
                                Column {
                                    Text(
                                        text = currentTopic.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${resolveTopicCategoryName(currentTopic, settings.studyCategories)} · сложность ${currentTopic.difficulty}/5",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("topic_detail_back_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Назад",
                                    tint = TextPrimary,
                                    ringSize = 34.dp,
                                    iconSize = 18.dp
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showEditMetaDialog = true },
                                modifier = Modifier.testTag("topic_edit_meta_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Изменить параметры темы",
                                    tint = TextPrimary,
                                    ringSize = 34.dp,
                                    iconSize = 17.dp
                                )
                            }
                            IconButton(
                                onClick = { viewModel.publishTopicSummaryToTelegram(topicId) },
                                modifier = Modifier.testTag("topic_publish_telegram_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Send,
                                    contentDescription = "Опубликовать конспект в Telegram",
                                    tint = CyanAccent,
                                    ringSize = 34.dp,
                                    iconSize = 17.dp
                                )
                            }
                            IconButton(
                                onClick = { showDeleteTopicConfirm = true },
                                modifier = Modifier.testTag("topic_delete_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Удалить тему",
                                    tint = CoralRedAccent,
                                    ringColor = WhiteAccent.copy(alpha = 0.4f),
                                    ringSize = 34.dp,
                                    iconSize = 17.dp
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "notes_group") {
                    TelegramSectionGroup(header = "Конспект") {
                        val learnedCount = NoteBlockCodec.blockCount(currentTopic.whatLearned)
                        val understoodCount = NoteBlockCodec.blockCount(currentTopic.whatUnderstood)
                        val thoughtsCount = NoteBlockCodec.blockCount(currentTopic.thoughts)

                        SectionTabRow(
                            title = TopicSection.WHAT_LEARNED.title,
                            badgeText = if (learnedCount > 0) "$learnedCount" else null,
                            onClick = { activeSection = TopicSection.WHAT_LEARNED },
                            testTag = "section_tab_what_learned"
                        )
                        HairlineDivider(startIndent = 16.dp)
                        SectionTabRow(
                            title = TopicSection.WHAT_UNDERSTOOD.title,
                            badgeText = if (understoodCount > 0) "$understoodCount" else null,
                            onClick = { activeSection = TopicSection.WHAT_UNDERSTOOD },
                            testTag = "section_tab_what_understood"
                        )
                        HairlineDivider(startIndent = 16.dp)
                        SectionTabRow(
                            title = TopicSection.THOUGHTS.title,
                            badgeText = if (thoughtsCount > 0) "$thoughtsCount" else null,
                            onClick = { activeSection = TopicSection.THOUGHTS },
                            testTag = "section_tab_thoughts"
                        )
                        HairlineDivider(startIndent = 16.dp)
                        SectionTabRow(
                            title = TopicSection.GAPS.title,
                            badgeText = when {
                                openGapsCount > 0 -> "$openGapsCount"
                                resolvedGapsCount > 0 -> "Закрыто $resolvedGapsCount"
                                else -> null
                            },
                            highlightBadge = openGapsCount > 0,
                            onClick = { activeSection = TopicSection.GAPS },
                            testTag = "section_tab_gaps"
                        )
                    }
                }

                item(key = "materials_group") {
                    TelegramSectionGroup(header = "Материалы и практика") {
                        SectionTabRow(
                            title = TopicSection.SOURCES.title,
                            badgeText = if (materials.isNotEmpty()) "${materials.size}" else null,
                            onClick = { activeSection = TopicSection.SOURCES },
                            testTag = "section_tab_sources"
                        )
                        if (isCodingTopic) {
                            HairlineDivider(startIndent = 16.dp)
                            SectionTabRow(
                                title = TopicSection.CODE_VAULT.title,
                                badgeText = if (snippets.isNotEmpty()) "${snippets.size}" else null,
                                onClick = { activeSection = TopicSection.CODE_VAULT },
                                testTag = "section_tab_code_vault"
                            )
                        }
                        HairlineDivider(startIndent = 16.dp)
                        SectionTabRow(
                            title = TopicSection.AI_STUDIO.title,
                            badgeText = if (aiArtifacts.isNotEmpty()) "${aiArtifacts.size}" else null,
                            onClick = { activeSection = TopicSection.AI_STUDIO },
                            testTag = "section_tab_ai_studio"
                        )
                    }
                }

                item(key = "graph_links_group") {
                    TelegramSectionGroup(header = "Связи в графе") {
                        links.forEach { link ->
                            val otherId = if (link.sourceTopicId == currentTopic.id) link.targetTopicId else link.sourceTopicId
                            val other = topicMap[otherId]
                            if (other != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenTopic(other.id) }
                                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = other.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = link.relationLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteTopicLink(link.id) }) {
                                        OutlinedIconRing(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Удалить связь",
                                            tint = TextSecondary,
                                            ringColor = WhiteAccent.copy(alpha = 0.36f),
                                            ringSize = 30.dp,
                                            iconSize = 15.dp
                                        )
                                    }
                                }
                                HairlineDivider(startIndent = 16.dp)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAddGraphLinkDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("add_topic_link_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = CyanAccent,
                                ringColor = WhiteAccent.copy(alpha = 0.5f),
                                ringSize = 26.dp,
                                iconSize = 15.dp
                            )
                            Text(
                                text = "Связать с другой темой",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyanAccent
                            )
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
            categories = settings.studyCategories,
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BorderSubtle,
                        contentColor = TextPrimary
                    )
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
private fun SectionTabRow(
    title: String,
    badgeText: String?,
    highlightBadge: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeText != null) {
            Spacer(modifier = Modifier.width(10.dp))
            if (highlightBadge) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyanAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedIconRing(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = "Открыть $title",
            tint = TextSecondary,
            ringColor = WhiteAccent.copy(alpha = 0.36f),
            ringSize = 26.dp,
            iconSize = 15.dp
        )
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Column {
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topicTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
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
                            OutlinedIconRing(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Вернуться к теме",
                                tint = TextPrimary,
                                ringSize = 34.dp,
                                iconSize = 18.dp
                            )
                        }
                    },
                    actions = { actions() },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
            }
        },
        content = content
    )
}


@Composable
private fun EditTopicMetaDialog(
    topic: TopicEntity,
    categories: List<StudyCategory>,
    onDismiss: () -> Unit,
    onSave: (TopicEntity) -> Unit
) {
    var title by remember(topic.id) { mutableStateOf(topic.title) }
    var selectedCategoryId by remember(topic.id) { mutableStateOf(topic.effectiveCategoryId) }
    var selectedIconKey by remember(topic.id) { mutableStateOf(topic.iconKey) }
    var showIconPicker by remember { mutableStateOf(false) }
    var difficulty by remember(topic.id) { mutableIntStateOf(topic.difficulty) }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val fallbackIconKey = selectedCategory?.iconKey ?: StudyIconCatalog.defaultKeyForTopicType(topic.type)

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

                Text("Иконка темы", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                StudyIconSelectorRow(
                    selectedIconKey = selectedIconKey,
                    fallbackIconKey = fallbackIconKey,
                    label = if (selectedIconKey.isBlank()) "По направлению · 50 иконок" else "Выбранная иконка",
                    onClick = { showIconPicker = true },
                    modifier = Modifier.testTag("edit_topic_icon_selector")
                )

                Text("Направление", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val color = categoryAccentColor(cat, topic.type)
                        val selected = selectedCategoryId == cat.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCategoryId = cat.id },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) color.copy(alpha = 0.2f) else SurfaceCard,
                            border = BorderStroke(1.dp, if (selected) color else BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        tint = if (selected) color else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) color else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                    val mappedType = TopicType.entries.firstOrNull { it.name == selectedCategoryId }
                        ?: if (selectedCategory?.isProgramming == true) {
                            TopicType.PROGRAMMING_ALGORITHMS
                        } else {
                            topic.type
                        }
                    onSave(
                        topic.copy(
                            title = title.trim().ifBlank { topic.title },
                            type = mappedType,
                            categoryId = selectedCategoryId,
                            iconKey = selectedIconKey,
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

    if (showIconPicker) {
        StudyIconPickerDialog(
            selectedKey = selectedIconKey.ifBlank { fallbackIconKey },
            title = "Иконка темы (50)",
            allowResetToDefault = true,
            onDismiss = { showIconPicker = false },
            onSelect = { key ->
                selectedIconKey = key
                showIconPicker = false
            }
        )
    }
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
                ElevatedPrimaryButton(
                    onClick = {
                        onAddGap(newQuestion)
                        newQuestion = ""
                    },
                    enabled = newQuestion.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_gap_submit_button")
                ) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (newQuestion.isNotBlank()) ObsidianBg else TextMuted,
                        ringColor = if (newQuestion.isNotBlank()) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                        ringSize = 24.dp,
                        iconSize = 14.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Удалить вопрос",
                        tint = TextMuted,
                        ringSize = 30.dp,
                        iconSize = 16.dp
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp)
                        .testTag("gap_review_button_${gap.id}"),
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
                    onClick = { onRequestClose(draftExplanation) },
                    enabled = canClose,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("gap_close_button_${gap.id}")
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Send,
                                contentDescription = null,
                                tint = TelegramBlue,
                                ringSize = 22.dp,
                                iconSize = 12.dp
                            )
                            Text("В Telegram", style = MaterialTheme.typography.labelSmall, color = TelegramBlue)
                        }
                    }
                } else {
                    TextButton(onClick = onPublishTelegram) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = null,
                            tint = TelegramBlue,
                            ringSize = 24.dp,
                            iconSize = 13.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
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
                    ElevatedPrimaryButton(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("add_code_snippet_button")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = ObsidianBg,
                            ringColor = ObsidianBg.copy(alpha = 0.38f),
                            ringSize = 22.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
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
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 48.dp,
                            iconSize = 24.dp
                        )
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
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Скопировать код",
                                    tint = if (copiedId == snippet.id) EmeraldAccent else TextSecondary,
                                    ringSize = 30.dp,
                                    iconSize = 16.dp
                                )
                            }
                            IconButton(onClick = { onEditClick(snippet) }) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Редактировать код",
                                    tint = TextSecondary,
                                    ringSize = 30.dp,
                                    iconSize = 16.dp
                                )
                            }
                            IconButton(onClick = { onDeleteClick(snippet.id) }) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Удалить сниппет",
                                    tint = CoralRedAccent,
                                    ringSize = 30.dp,
                                    iconSize = 16.dp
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
    onSharePdfsToDriveClick: () -> Unit,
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
                    ElevatedPrimaryButton(
                        onClick = onImportPdfClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_pdf_button")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = ObsidianBg,
                            ringColor = ObsidianBg.copy(alpha = 0.38f),
                            ringSize = 24.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF / Диск")
                    }
                    OutlinedButton(
                        onClick = onAddLinkClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp)
                            .testTag("add_link_material_button"),
                        border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.7f))
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringColor = WhiteAccent.copy(alpha = 0.5f),
                            ringSize = 24.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ссылка", color = CyanAccent)
                    }
                }

                OutlinedButton(
                    onClick = onSharePdfsToDriveClick,
                    enabled = !isDriveSyncing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp)
                        .testTag("sources_sync_drive_button"),
                    border = BorderStroke(0.75.dp, WhiteAccent.copy(alpha = 0.35f))
                ) {
                    if (isDriveSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyanAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Синхронизация с Google Диском...", color = TextPrimary)
                    } else {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringColor = WhiteAccent.copy(alpha = 0.5f),
                            ringSize = 24.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Сохранить PDF на Google Диск", color = TextPrimary)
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
                        OutlinedIconRing(
                            imageVector = if (mat.kind == MaterialKind.PDF) {
                                Icons.Outlined.PictureAsPdf
                            } else {
                                Icons.AutoMirrored.Outlined.OpenInNew
                            },
                            contentDescription = null,
                            tint = if (mat.kind == MaterialKind.PDF) CoralRedAccent else CyanAccent,
                            ringSize = 40.dp,
                            iconSize = 20.dp,
                            containerColor = ObsidianBg.copy(alpha = 0.55f)
                        )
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
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    OutlinedIconRing(
                                        imageVector = Icons.Outlined.CloudDone,
                                        contentDescription = "Синхронизировано с Google Диском",
                                        tint = EmeraldAccent,
                                        ringSize = 20.dp,
                                        iconSize = 11.dp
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
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Удалить источник",
                                tint = TextMuted,
                                ringSize = 30.dp,
                                iconSize = 16.dp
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
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (initial == null) "Новый фрагмент кода" else "Редактировать сниппет",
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
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название сниппета *") },
                    placeholder = { Text("Например: Бинарный поиск по ответу") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(languages) { lang ->
                        FilterChip(
                            selected = language.equals(lang, ignoreCase = true),
                            onClick = { language = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccent
                            )
                        )
                    }
                }
                CodeEditorWithLineNumbers(
                    value = code,
                    onValueChange = { code = it },
                    language = language,
                    placeholder = "// Введите код — строки нумеруются автоматически",
                    minHeight = 200.dp,
                    maxHeight = 320.dp
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Комментарий / сложность O(...)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = TextSecondary) }
        },
        confirmButton = {
            ElevatedPrimaryButton(
                onClick = { onSave(title, language, code, notes) },
                enabled = title.isNotBlank() && code.isNotBlank()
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
                colors = ButtonDefaults.buttonColors(containerColor = TextPrimary, contentColor = ObsidianBg)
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
