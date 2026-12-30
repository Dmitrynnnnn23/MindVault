package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import com.example.ui.screens.GapsAndStatsScreen
import com.example.ui.screens.KnowledgeGraphScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.TelegramAndSettingsScreen
import com.example.ui.screens.TopicDetailScreen
import com.example.ui.screens.TopicsScreen
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.TOPICS, "Темы", Icons.Rounded.Book, Icons.Outlined.Book),
    TopLevelDestination(Routes.GRAPH, "Граф", Icons.Rounded.Hub, Icons.Outlined.Hub),
    TopLevelDestination(Routes.GAPS, "Пробелы", Icons.Rounded.Quiz, Icons.Outlined.Quiz),
    TopLevelDestination(Routes.TELEGRAM, "Сервисы", Icons.Rounded.Tune, Icons.Outlined.Tune)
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
                    NavigationBar(
                        containerColor = SurfaceLow,
                        contentColor = TextPrimary
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                icon = {
                                    if (dest.route == Routes.GAPS && stats.openGaps > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = CoralRedAccent, contentColor = TextPrimary) {
                                                    Text(stats.openGaps.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanAccent,
                                    selectedTextColor = CyanAccent,
                                    indicatorColor = SurfaceElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = SurfaceLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                                icon = {
                                    if (dest.route == Routes.GAPS && stats.openGaps > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = CoralRedAccent, contentColor = TextPrimary) {
                                                    Text(stats.openGaps.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanAccent,
                                    selectedTextColor = CyanAccent,
                                    indicatorColor = SurfaceElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.TOPICS,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Routes.TOPICS) {
                            TopicsScreen(
                                topics = topicsWithCounts,
                                stats = stats,
                                onTopicClick = { id ->
                                    navController.navigate(Routes.topicDetail(id))
                                },
                                onCreateTopic = { title, type, difficulty ->
                                    viewModel.createTopic(
                                        title = title,
                                        type = type,
                                        difficulty = difficulty,
                                        onCreated = { newTopicId ->
                                            navController.navigate(Routes.topicDetail(newTopicId))
                                        }
                                    )
                                }
                            )
                        }

                        composable(Routes.GRAPH) {
                            KnowledgeGraphScreen(
                                topics = topicsWithCounts,
                                links = allLinks,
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
                            )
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
                            )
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
            }
        }
    }
}
