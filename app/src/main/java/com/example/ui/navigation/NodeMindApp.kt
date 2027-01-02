package com.example.ui.navigation

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.StoicMusicDialog
import com.example.ui.components.StoicMusicHost
import com.example.ui.screens.GapsAndStatsScreen
import com.example.ui.screens.KnowledgeGraphScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.TelegramAndSettingsScreen
import com.example.ui.screens.TopicDetailScreen
import com.example.ui.screens.TopicsScreen
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WhiteAccent
import com.example.ui.viewmodel.NodeMindViewModel
import kotlinx.coroutines.flow.collectLatest

object Routes {
    const val TOPICS = "topics"
    const val GRAPH = "graph"
    const val GAPS = "gaps"
    const val TELEGRAM = "telegram"
    const val TOPIC_DETAIL = "topic/{topicId}?gapId={gapId}"
    const val PDF_VIEWER = "pdf?path={path}&title={title}"

    fun topicDetail(topicId: Long, gapId: Long? = null): String =
        if (gapId != null) "topic/$topicId?gapId=$gapId" else "topic/$topicId?gapId=-1"

    fun pdfViewer(path: String, title: String): String =
        "pdf?path=${Uri.encode(path)}&title=${Uri.encode(title)}"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.TOPICS, "Темы", Icons.Outlined.Folder),
    TopLevelDestination(Routes.GRAPH, "Граф", Icons.Outlined.Hub),
    TopLevelDestination(Routes.GAPS, "Пробелы", Icons.Outlined.HelpOutline),
    TopLevelDestination(Routes.TELEGRAM, "Сервисы", Icons.Outlined.Tune)
)

@Composable
fun NodeMindApp(
    viewModel: NodeMindViewModel,
    deepLinkTopicId: Long?,
    deepLinkGapId: Long?,
    onDeepLinkConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val topicsWithCounts by viewModel.topicsWithCounts.collectAsStateWithLifecycle()
    val allGapsWithTopic by viewModel.allGapsWithTopic.collectAsStateWithLifecycle()
    val allLinks by viewModel.allLinks.collectAsStateWithLifecycle()
    val stats by viewModel.masteryStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncLogs by viewModel.telegramSyncLogs.collectAsStateWithLifecycle()
    val testResult by viewModel.telegramTestState.collectAsStateWithLifecycle()
    val isTelegramBusy by viewModel.isTelegramBusy.collectAsStateWithLifecycle()
    val llmValidationResult by viewModel.llmValidationState.collectAsStateWithLifecycle()
    val isLlmBusy by viewModel.isLlmBusy.collectAsStateWithLifecycle()
    val isDriveSyncing by viewModel.isDriveSyncing.collectAsStateWithLifecycle()
    val lastDriveOutcome by viewModel.lastDriveOutcome.collectAsStateWithLifecycle()
    val isAutoGraphBusy by viewModel.isAutoGraphBusy.collectAsStateWithLifecycle()
    val learningSuggestions by viewModel.learningSuggestions.collectAsStateWithLifecycle()
    val isSuggestionsBusy by viewModel.isSuggestionsBusy.collectAsStateWithLifecycle()

    var showMusicDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(deepLinkTopicId, deepLinkGapId) {
        if (deepLinkTopicId != null && deepLinkTopicId > 0L) {
            navController.navigate(Routes.topicDetail(deepLinkTopicId, deepLinkGapId)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in setOf(
        Routes.TOPICS,
        Routes.GRAPH,
        Routes.GAPS,
        Routes.TELEGRAM
    )

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    Surface(
                        color = SurfaceLow,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(68.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val iconTint by animateColorAsState(
                                        targetValue = if (selected) CyanAccent else TextMuted,
                                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                                        label = "nav_icon_tint"
                                    )
                                    val indicatorWidth by animateDpAsState(
                                        targetValue = if (selected) 42.dp else 0.dp,
                                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                                        label = "nav_indicator_width"
                                    )
                                    val interactionSource = remember { MutableInteractionSource() }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(
                                                interactionSource = interactionSource,
                                                indication = ripple(bounded = true, color = CyanAccent.copy(alpha = 0.18f)),
                                                onClick = { navigateTopLevel(dest.route) }
                                            )
                                            .testTag("nav_${dest.route}")
                                    ) {
                                        // Google AI Studio-style sleek rounded top accent bar
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 1.dp)
                                                .width(indicatorWidth)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(CyanAccent)
                                        )

                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(34.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = dest.icon,
                                                contentDescription = dest.label,
                                                tint = iconTint,
                                                modifier = Modifier.size(25.dp)
                                            )
                                            if (dest.route == Routes.GAPS && stats.openGaps > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(CyanAccent)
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
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = SurfaceLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val iconTint by animateColorAsState(
                                targetValue = if (selected) CyanAccent else TextMuted,
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                label = "rail_icon_tint"
                            )
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                alwaysShowLabel = false,
                                modifier = Modifier.testTag("rail_${dest.route}"),
                                icon = {
                                    Box(
                                        modifier = Modifier.size(28.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = dest.label,
                                            tint = iconTint,
                                            modifier = Modifier.size(23.dp)
                                        )
                                        if (dest.route == Routes.GAPS && stats.openGaps > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(CyanAccent)
                                            )
                                        }
                                    }
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanAccent,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = TextMuted
                                )
                            )
                        }
                    }
                    VerticalDivider(thickness = 0.5.dp, color = DividerHairline)
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.TOPICS,
                            enterTransition = {
                                fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                    scaleIn(
                                        initialScale = 0.985f,
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    )
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(170, easing = FastOutSlowInEasing))
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing))
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = tween(170, easing = FastOutSlowInEasing))
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(Routes.TOPICS) {
                                TopicsScreen(
                                    topics = topicsWithCounts,
                                    stats = stats,
                                    settings = settings,
                                    suggestions = learningSuggestions,
                                    isSuggestionsBusy = isSuggestionsBusy,
                                    onOpenMusicDialog = { showMusicDialog = true },
                                    onRefreshSuggestions = { silent -> viewModel.refreshLlmSuggestions(silent = silent) },
                                    onAcceptSuggestedTopic = { item ->
                                        viewModel.acceptSuggestedTopic(item)
                                    },
                                    onDismissSuggestedTopic = { itemId ->
                                        viewModel.dismissSuggestedTopic(itemId)
                                    },
                                    onQuestionUnderstood = { questionId ->
                                        viewModel.markDiagnosticQuestionUnderstood(questionId)
                                    },
                                    onQuestionNotUnderstood = { item ->
                                        viewModel.markDiagnosticQuestionNotUnderstood(item)
                                    },
                                    onTopicClick = { id ->
                                        navController.navigate(Routes.topicDetail(id))
                                    },
                                    onCreateTopic = { title, type, categoryId, iconKey, difficulty ->
                                        viewModel.createTopic(
                                            title = title,
                                            type = type,
                                            categoryId = categoryId,
                                            iconKey = iconKey,
                                            difficulty = difficulty,
                                            onCreated = { newTopicId ->
                                                navController.navigate(Routes.topicDetail(newTopicId))
                                            }
                                        )
                                    },
                                    onAddCategory = { name, iconKey, isProgramming, onAdded ->
                                        viewModel.addStudyCategory(name, iconKey, isProgramming, onAdded)
                                    },
                                    onUpdateCategory = { id, name, iconKey, isProgramming ->
                                        viewModel.updateStudyCategory(id, name, iconKey, isProgramming)
                                    },
                                    onDeleteCategory = { id ->
                                        viewModel.deleteStudyCategory(id)
                                    }
                                )
                            }

                            composable(Routes.GRAPH) {
                                KnowledgeGraphScreen(
                                    topics = topicsWithCounts,
                                    links = allLinks,
                                    categories = settings.studyCategories,
                                    isLlmConfigured = settings.isLlmConfigured,
                                    isAutoGraphBusy = isAutoGraphBusy,
                                    stoicMusicEnabled = settings.stoicMusicEnabled,
                                    onAutoBuildGraph = { force ->
                                        viewModel.autoBuildGraphIfLlmConnected(force = force, silent = !force)
                                    },
                                    onOpenMusicDialog = { showMusicDialog = true },
                                    onOpenTopic = { id ->
                                        navController.navigate(Routes.topicDetail(id))
                                    },
                                    onCreateLink = { src, dst, label ->
                                        viewModel.addTopicLink(src, dst, label)
                                    },
                                    onDeleteLink = { linkId ->
                                        viewModel.deleteTopicLink(linkId)
                                    }
                                )
                            }

                        composable(Routes.GAPS) {
                            GapsAndStatsScreen(
                                gaps = allGapsWithTopic,
                                stats = stats,
                                settings = settings,
                                onOpenTopicGap = { topicId, gapId ->
                                    navController.navigate(Routes.topicDetail(topicId, gapId))
                                },
                                onSaveDraft = { gapId, text ->
                                    viewModel.saveGapExplanationDraft(gapId, text)
                                },
                                onMarkReviewed = { gapId ->
                                    viewModel.markGapReviewed(gapId)
                                },
                                onResolveGap = { gapId, explanation, publishTg ->
                                    viewModel.resolveGapWithConfirmation(gapId, explanation, publishTg)
                                },
                                onPublishGapToTelegram = { gapId ->
                                    viewModel.publishExistingGapToTelegram(gapId)
                                }
                            )
                        }

                        composable(Routes.TELEGRAM) {
                            TelegramAndSettingsScreen(
                                settings = settings,
                                syncLogs = syncLogs,
                                testResult = testResult,
                                isTelegramBusy = isTelegramBusy,
                                llmValidationResult = llmValidationResult,
                                isLlmBusy = isLlmBusy,
                                isDriveSyncing = isDriveSyncing,
                                lastDriveOutcome = lastDriveOutcome,
                                onValidateAndSaveLlmConfig = { provider, apiKey, baseUrl, textModel, imageModel ->
                                    viewModel.validateAndSaveLlmConfig(
                                        provider = provider,
                                        apiKey = apiKey,
                                        baseUrl = baseUrl,
                                        textModel = textModel,
                                        imageModel = imageModel
                                    )
                                },
                                onSyncGoogleDriveWithToken = { token ->
                                    viewModel.syncSourcesWithGoogleDrive(accessToken = token)
                                },
                                onExportDriveBackup = { uri ->
                                    viewModel.exportDriveBackupToUri(uri)
                                },
                                onImportDriveBackup = { uri ->
                                    viewModel.importDriveBackupFromUri(uri)
                                },
                                onRequestSharePdfsToDrive = { onReady ->
                                    viewModel.prepareShareablePdfUris(scopeTopicId = null, onReady = onReady)
                                },
                                onDriveAuthError = { err -> viewModel.showMessage(err) },
                                onSaveTelegramConfig = { token, channel, autoPub, tags, code ->
                                    viewModel.saveTelegramSettings(token, channel, autoPub, tags, code)
                                },
                                onTestConnection = { token, channel ->
                                    viewModel.testTelegramConnection(token, channel)
                                },
                                onSyncPending = { viewModel.syncAllPendingTelegram() },
                                onRetryLog = { viewModel.retryTelegramLog(it) },
                                onDeleteLog = { viewModel.deleteTelegramLog(it) },
                                onSaveReminderSettings = { enabled, perDay, qStart, qEnd ->
                                    viewModel.saveReminderSettings(enabled, perDay, qStart, qEnd)
                                },
                                onSendTestPush = { viewModel.sendTestPushNotification() },
                                onSaveMinExplanationLength = { viewModel.saveMinExplanationLength(it) }
                            )
                        }

                        composable(
                            route = Routes.TOPIC_DETAIL,
                            arguments = listOf(
                                navArgument("topicId") { type = NavType.LongType },
                                navArgument("gapId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            ),
                            enterTransition = {
                                slideInHorizontally(
                                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    initialOffsetX = { it / 4 }
                                ) + fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing))
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    targetOffsetX = { -it / 10 }
                                ) + fadeOut(animationSpec = tween(180))
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    initialOffsetX = { -it / 8 }
                                ) + fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    targetOffsetX = { it / 4 }
                                ) + fadeOut(animationSpec = tween(180))
                            }
                        ) { entry ->
                            val topicId = entry.arguments?.getLong("topicId") ?: return@composable
                            val gapId = entry.arguments?.getLong("gapId")?.takeIf { it > 0L }
                            TopicDetailScreen(
                                topicId = topicId,
                                initialGapId = gapId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenTopic = { otherId ->
                                    navController.navigate(Routes.topicDetail(otherId))
                                },
                                onOpenPdf = { path, title ->
                                    navController.navigate(Routes.pdfViewer(path, title))
                                }
                            )
                        }

                        composable(
                            route = Routes.PDF_VIEWER,
                            arguments = listOf(
                                navArgument("path") { type = NavType.StringType },
                                navArgument("title") { type = NavType.StringType }
                            ),
                            enterTransition = {
                                slideInHorizontally(
                                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    initialOffsetX = { it / 4 }
                                ) + fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing))
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    targetOffsetX = { it / 4 }
                                ) + fadeOut(animationSpec = tween(180))
                            }
                        ) { entry ->
                            val path = entry.arguments?.getString("path").orEmpty()
                            val title = entry.arguments?.getString("title").orEmpty()
                            PdfReaderScreen(
                                filePath = path,
                                title = title,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    }

                    // Persistent Stoic ambient synthesizer + collapsible YouTube bar
                    StoicMusicHost(
                        settings = settings,
                        onDisableMusic = { viewModel.setStoicMusicEnabled(false) },
                        onOpenMusicManager = { showMusicDialog = true }
                    )
                }
            }
        }
    }

    if (showMusicDialog) {
        StoicMusicDialog(
            settings = settings,
            onToggleEnabled = { viewModel.setStoicMusicEnabled(it) },
            onSelectTrack = { viewModel.setActiveMusicTrack(it) },
            onAddYoutubeTrack = { title, url, videoId ->
                viewModel.addYoutubeMusicTrack(title, url, videoId)
            },
            onRemoveYoutubeTrack = { viewModel.removeYoutubeMusicTrack(it) },
            onDismiss = { showMusicDialog = false }
        )
    }
}
