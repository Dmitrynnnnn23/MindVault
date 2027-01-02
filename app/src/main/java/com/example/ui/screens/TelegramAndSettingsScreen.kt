package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.drive.DriveSyncOutcome
import com.example.data.llm.LlmKeyValidationResult
import com.example.data.local.SyncStatus
import com.example.data.local.TelegramSyncLogEntity
import com.example.data.preferences.LlmProvider
import com.example.data.preferences.UserSettings
import com.example.data.telegram.TelegramConnectionResult
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.TechCard
import com.example.ui.components.getAppSigningSha1
import com.example.ui.components.launchSavePdfsToGoogleDriveApp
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
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WhiteAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TelegramAndSettingsScreen(
    settings: UserSettings,
    syncLogs: List<TelegramSyncLogEntity>,
    testResult: TelegramConnectionResult?,
    isTelegramBusy: Boolean,
    llmValidationResult: LlmKeyValidationResult?,
    isLlmBusy: Boolean,
    isDriveSyncing: Boolean,
    lastDriveOutcome: DriveSyncOutcome?,
    onValidateAndSaveLlmConfig: (
        provider: LlmProvider,
        apiKey: String,
        baseUrl: String,
        textModel: String,
        imageModel: String
    ) -> Unit,
    onSyncGoogleDriveWithToken: (accessToken: String) -> Unit,
    onExportDriveBackup: (Uri) -> Unit,
    onImportDriveBackup: (Uri) -> Unit,
    onRequestSharePdfsToDrive: (onReady: (List<Uri>) -> Unit) -> Unit,
    onDriveAuthError: (String) -> Unit,
    onSaveTelegramConfig: (
        botToken: String,
        channelId: String,
        autoPublish: Boolean,
        includeTags: Boolean,
        includeCode: Boolean
    ) -> Unit,
    onTestConnection: (botToken: String, channelId: String) -> Unit,
    onSyncPending: () -> Unit,
    onRetryLog: (TelegramSyncLogEntity) -> Unit,
    onDeleteLog: (TelegramSyncLogEntity) -> Unit,
    onSaveReminderSettings: (
        enabled: Boolean,
        perDay: Int,
        quietStart: Int,
        quietEnd: Int
    ) -> Unit,
    onSendTestPush: () -> Unit,
    onSaveMinExplanationLength: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appSha1 = remember(context) { getAppSigningSha1(context) }
    var showAdvancedDriveApi by remember { mutableStateOf(false) }
    var manualDriveToken by remember { mutableStateOf("") }
    var lastDriveAuthErr by remember { mutableStateOf<String?>(null) }

    var hasNotificationPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val createDriveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            lastDriveAuthErr = null
            onExportDriveBackup(uri)
        }
    }

    val importDriveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lastDriveAuthErr = null
            onImportDriveBackup(uri)
        }
    }

    val launchDriveAuth = rememberGoogleDriveSyncLauncher(
        onTokenReady = { token ->
            lastDriveAuthErr = null
            onSyncGoogleDriveWithToken(token)
        },
        onError = { err ->
            lastDriveAuthErr = err
            showAdvancedDriveApi = true
            onDriveAuthError(err)
        }
    )

    var llmProvider by remember { mutableStateOf(settings.llmProvider) }
    var llmApiKey by remember { mutableStateOf(settings.llmApiKey) }
    var showLlmKey by remember { mutableStateOf(false) }
    var llmBaseUrl by remember { mutableStateOf(settings.llmBaseUrl) }
    var llmTextModel by remember { mutableStateOf(settings.llmTextModel) }
    var llmImageModel by remember { mutableStateOf(settings.llmImageModel) }

    var botToken by remember { mutableStateOf(settings.botToken) }
    var channelId by remember { mutableStateOf(settings.channelId) }
    var showToken by remember { mutableStateOf(false) }
    var autoPublish by remember { mutableStateOf(settings.autoPublishDefault) }
    var includeTags by remember { mutableStateOf(settings.includeTopicTags) }
    var includeCode by remember { mutableStateOf(settings.includeCodeSnippetInPost) }

    var remindersEnabled by remember { mutableStateOf(settings.remindersEnabled) }
    var remindersPerDay by remember { mutableFloatStateOf(settings.remindersPerDay.toFloat()) }
    var quietStart by remember { mutableIntStateOf(settings.quietHoursStart) }
    var quietEnd by remember { mutableIntStateOf(settings.quietHoursEnd) }
    var minLength by remember { mutableFloatStateOf(settings.minExplanationLength.toFloat()) }

    LaunchedEffect(settings) {
        llmProvider = settings.llmProvider
        llmApiKey = settings.llmApiKey
        llmBaseUrl = settings.llmBaseUrl
        llmTextModel = settings.llmTextModel
        llmImageModel = settings.llmImageModel
        botToken = settings.botToken
        channelId = settings.channelId
        autoPublish = settings.autoPublishDefault
        includeTags = settings.includeTopicTags
        includeCode = settings.includeCodeSnippetInPost
        remindersEnabled = settings.remindersEnabled
        remindersPerDay = settings.remindersPerDay.toFloat()
        quietStart = settings.quietHoursStart
        quietEnd = settings.quietHoursEnd
        minLength = settings.minExplanationLength.toFloat()
    }

    val pendingCount = remember(syncLogs) { syncLogs.count { it.status != SyncStatus.SENT } }
    val intervalMinutes = ReminderScheduler.calculateIntervalMinutes(
        remindersPerDay = remindersPerDay.roundToInt(),
        quietStart = quietStart,
        quietEnd = quietEnd
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Сервисы",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "LLM API · Google Диск · Telegram · Уведомления",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        // LLM API configuration & key validation card
        item(key = "llm_config_card") {
            Column {
                Text(
                    text = "Интеграции",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = BorderSubtle
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 32.dp,
                            iconSize = 17.dp
                        )
                        Text(
                            text = "LLM API",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Проверка знаний, редактируемые диаграммы и картинки. При сохранении выполняется живая проверка ключа.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LlmProvider.entries) { provider ->
                        val selected = llmProvider == provider
                        FilterChip(
                            selected = selected,
                            onClick = {
                                llmProvider = provider
                                llmBaseUrl = provider.defaultBaseUrl
                                llmTextModel = provider.defaultTextModel
                                llmImageModel = provider.defaultImageModel
                            },
                            label = { Text(provider.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TextPrimary,
                                selectedLabelColor = ObsidianBg,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("llm_provider_${provider.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = llmApiKey,
                    onValueChange = { llmApiKey = it },
                    label = { Text("API-ключ *") },
                    placeholder = {
                        Text(
                            when (llmProvider) {
                                LlmProvider.GEMINI -> "AIza..."
                                LlmProvider.OPENAI -> "sk-..."
                                LlmProvider.OPENAI_COMPATIBLE -> "sk-or-..."
                            }
                        )
                    },
                    singleLine = true,
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    visualTransformation = if (showLlmKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showLlmKey = !showLlmKey }) {
                            OutlinedIconRing(
                                imageVector = if (showLlmKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showLlmKey) "Скрыть ключ" else "Показать ключ",
                                tint = TextSecondary,
                                ringSize = 30.dp,
                                iconSize = 16.dp
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("llm_api_key_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = llmTextModel,
                    onValueChange = { llmTextModel = it },
                    label = { Text("Модель для проверки и диаграмм") },
                    singleLine = true,
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("llm_text_model_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = llmImageModel,
                    onValueChange = { llmImageModel = it },
                    label = { Text("Модель для картинок знаний") },
                    singleLine = true,
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("llm_image_model_input")
                )

                if (llmProvider == LlmProvider.OPENAI_COMPATIBLE) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = llmBaseUrl,
                        onValueChange = { llmBaseUrl = it },
                        label = { Text("HTTPS Base URL") },
                        placeholder = { Text("https://openrouter.ai/api/v1/") },
                        singleLine = true,
                        textStyle = CodeTextStyle.copy(color = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("llm_base_url_input")
                    )
                }

                val statusBanner: Pair<Boolean, String>? = when (llmValidationResult) {
                    is LlmKeyValidationResult.Valid -> true to llmValidationResult.detailMessage
                    is LlmKeyValidationResult.Invalid -> false to llmValidationResult.errorMessage
                    null -> if (settings.llmKeyVerified && settings.llmApiKey.isNotBlank()) {
                        true to "Ключ проверен и работает (${settings.llmVerifiedLabel})"
                    } else null
                }

                if (statusBanner != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val (ok, msg) = statusBanner
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg,
                        border = BorderStroke(0.5.dp, if (ok) CyanAccent.copy(alpha = 0.5f) else BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = if (ok) Icons.Outlined.VerifiedUser else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) CyanAccent else TextSecondary,
                                ringSize = 28.dp,
                                iconSize = 15.dp
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) TextPrimary else TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ElevatedPrimaryButton(
                    onClick = {
                        onValidateAndSaveLlmConfig(
                            llmProvider,
                            llmApiKey,
                            llmBaseUrl,
                            llmTextModel,
                            llmImageModel
                        )
                    },
                    enabled = !isLlmBusy && llmApiKey.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("llm_validate_save_button")
                ) {
                    if (isLlmBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Проверяю ключ...")
                    } else {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = ObsidianBg,
                            ringColor = ObsidianBg.copy(alpha = 0.38f),
                            ringSize = 24.dp,
                            iconSize = 14.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Проверить ключ и сохранить")
                    }
                }
            }
            }
        }

        // Google Drive Sync Card — Zero-Setup Local APK mode + Optional API OAuth
        item(key = "google_drive_card") {
            val lastSyncFormatted = remember(settings.driveLastSyncedAt) {
                if (settings.driveLastSyncedAt > 0L) {
                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                        .format(Date(settings.driveLastSyncedAt))
                } else null
            }

            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = BorderSubtle
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedIconRing(
                        imageVector = if (settings.driveConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudSync,
                        contentDescription = null,
                        tint = CyanAccent,
                        ringSize = 32.dp,
                        iconSize = 17.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Диск",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Работает в локальном APK без SHA-1 и OAuth",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Сохраняйте и восстанавливайте всю базу тем, заметок, формул и ссылок прямо через Google Диск на телефоне — достаточно выбрать Google Диск в системном окне.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (lastSyncFormatted != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Последний обмен: $lastSyncFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }

                val driveMessage = lastDriveAuthErr ?: lastDriveOutcome?.message
                if (!driveMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val ok = lastDriveAuthErr == null && lastDriveOutcome?.succeeded == true
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg,
                        border = BorderStroke(0.5.dp, if (ok) CyanAccent.copy(alpha = 0.5f) else BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = driveMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) TextPrimary else TextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ElevatedPrimaryButton(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        createDriveBackupLauncher.launch("NodeMind_backup_$stamp.json")
                    },
                    enabled = !isDriveSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_drive_export_backup_button")
                ) {
                    if (isDriveSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Синхронизация...")
                    } else {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = ObsidianBg,
                            ringColor = ObsidianBg.copy(alpha = 0.38f),
                            ringSize = 24.dp,
                            iconSize = 15.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Сохранить базу на Google Диск")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            importDriveBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        enabled = !isDriveSyncing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("google_drive_import_backup_button")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 22.dp,
                            iconSize = 15.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Загрузить", color = TextPrimary, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            onRequestSharePdfsToDrive { uris ->
                                launchSavePdfsToGoogleDriveApp(context, uris)
                                    .onSuccess {
                                        onDriveAuthError("Открыт Google Диск для сохранения PDF (${uris.size} шт.)")
                                    }
                                    .onFailure { e ->
                                        onDriveAuthError(e.localizedMessage ?: "Нет локальных PDF для отправки")
                                    }
                            }
                        },
                        enabled = !isDriveSyncing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, BorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("google_drive_share_pdfs_button")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = TextPrimary,
                            ringSize = 22.dp,
                            iconSize = 15.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF на Диск", color = TextPrimary, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showAdvancedDriveApi = !showAdvancedDriveApi },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.5.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_drive_sha1_toggle")
                ) {
                    Text(
                        text = if (showAdvancedDriveApi) {
                            "Скрыть расширенную синхронизацию API"
                        } else {
                            "Прямая синхронизация API (OAuth / токен)"
                        },
                        color = TextSecondary
                    )
                }

                if (showAdvancedDriveApi) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianBg,
                        border = BorderStroke(0.5.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = launchDriveAuth,
                                enabled = !isDriveSyncing,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_drive_sync_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.CloudSync,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    ringSize = 22.dp,
                                    iconSize = 14.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Войти через Google Play Services", color = TextPrimary)
                            }

                            Text(
                                text = "Или вставьте временный OAuth-токен (например, из Google OAuth Playground со scope drive.file) — работает на локальном APK без настройки SHA-1:",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            OutlinedTextField(
                                value = manualDriveToken,
                                onValueChange = { manualDriveToken = it },
                                label = { Text("OAuth Access Token (ya29...)") },
                                singleLine = true,
                                textStyle = CodeTextStyle.copy(color = TextPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_drive_manual_token_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    val cleanToken = manualDriveToken.trim().removePrefix("Bearer ").trim()
                                    if (cleanToken.isNotBlank()) {
                                        lastDriveAuthErr = null
                                        onSyncGoogleDriveWithToken(cleanToken)
                                    }
                                },
                                enabled = !isDriveSyncing && manualDriveToken.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.5.dp, BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_drive_manual_token_sync_button")
                            ) {
                                Text("Синхронизировать по токену", color = CyanAccent)
                            }

                            if (appSha1.isNotBlank()) {
                                Text(
                                    text = "Package: ${context.packageName}",
                                    style = CodeTextStyle.copy(color = TextSecondary)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "SHA-1: $appSha1",
                                        style = CodeTextStyle.copy(color = CyanAccent),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(appSha1))
                                            onDriveAuthError("SHA-1 скопирован в буфер обмена")
                                        },
                                        modifier = Modifier.testTag("copy_sha1_button")
                                    ) {
                                        OutlinedIconRing(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Скопировать SHA-1",
                                            tint = TextPrimary,
                                            ringSize = 30.dp,
                                            iconSize = 15.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Telegram Bot API card
        item(key = "telegram_config_card") {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = BorderSubtle
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Send,
                        contentDescription = null,
                        tint = CyanAccent,
                        ringSize = 32.dp,
                        iconSize = 17.dp
                    )
                    Text(
                        text = "Подключение Telegram-канала",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "1. Создайте бота через @BotFather и скопируйте токен.\n2. Добавьте бота администратором вашего канала с правом публикации.\n3. Укажите @username канала или его ID (например, -1001234567890).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = botToken,
                    onValueChange = { botToken = it },
                    label = { Text("Bot Token") },
                    placeholder = { Text("123456789:AAH...") },
                    singleLine = true,
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            OutlinedIconRing(
                                imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showToken) "Скрыть токен" else "Показать токен",
                                tint = TextSecondary,
                                ringSize = 30.dp,
                                iconSize = 16.dp
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("telegram_bot_token_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = channelId,
                    onValueChange = { channelId = it },
                    label = { Text("ID или @username канала") },
                    placeholder = { Text("@my_knowledge_channel") },
                    singleLine = true,
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("telegram_channel_id_input")
                )

                Spacer(modifier = Modifier.height(12.dp))
                SettingsToggleRow(
                    title = "Автопубликация при закрытии",
                    subtitle = "По умолчанию предлагать публикацию в диалоге самопроверки",
                    checked = autoPublish,
                    onCheckedChange = { autoPublish = it },
                    accent = TelegramBlue
                )
                SettingsToggleRow(
                    title = "Хэштеги по типу темы",
                    subtitle = "Добавлять #экономика, #машинное_обучение, #NodeMind",
                    checked = includeTags,
                    onCheckedChange = { includeTags = it },
                    accent = TelegramBlue
                )
                SettingsToggleRow(
                    title = "Прикреплять сниппет кода",
                    subtitle = "Вставлять первый фрагмент кода темы в пост",
                    checked = includeCode,
                    onCheckedChange = { includeCode = it },
                    accent = TelegramBlue
                )

                if (testResult != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val ok = testResult is TelegramConnectionResult.Success
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg,
                        border = BorderStroke(
                            width = 0.85.dp,
                            color = if (ok) CyanAccent.copy(alpha = 0.55f) else AmberAccent.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("telegram_diagnostic_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedIconRing(
                                    imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) CyanAccent else TextPrimary,
                                    ringSize = 26.dp,
                                    iconSize = 16.dp
                                )
                                Text(
                                    text = when (testResult) {
                                        is TelegramConnectionResult.Success ->
                                            "Связь активна: ${testResult.botUsername} → ${testResult.chatTitle}"
                                        is TelegramConnectionResult.Error -> testResult.title
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (ok) CyanAccent else TextPrimary
                                )
                            }

                            when (testResult) {
                                is TelegramConnectionResult.Success -> {
                                    Text(
                                        text = "Бот найден ✓ · Канал найден ✓ · Права публикации подтверждены ✓",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                is TelegramConnectionResult.Error -> {
                                    Text(
                                        text = testResult.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SurfaceCard,
                                        border = BorderStroke(0.5.dp, CyanAccent.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Что исправить:",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CyanAccent
                                            )
                                            Text(
                                                text = testResult.fixHint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestConnection(botToken, channelId) },
                        enabled = !isTelegramBusy && botToken.isNotBlank() && channelId.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telegram_test_button"),
                        border = BorderStroke(0.5.dp, BorderSubtle)
                    ) {
                        if (isTelegramBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CyanAccent
                            )
                        } else {
                            Text("Проверить", color = TextPrimary)
                        }
                    }
                    ElevatedPrimaryButton(
                        onClick = {
                            onSaveTelegramConfig(botToken, channelId, autoPublish, includeTags, includeCode)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telegram_save_button")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = null,
                            tint = ObsidianBg,
                            ringColor = ObsidianBg.copy(alpha = 0.38f),
                            ringSize = 22.dp,
                            iconSize = 13.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Сохранить")
                    }
                }
            }
        }

        // Push reminders & quiet hours card
        item(key = "reminders_card") {
            Column {
                Text(
                    text = "Напоминания и контроль",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = BorderSubtle
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 32.dp,
                            iconSize = 17.dp
                        )
                        Text(
                            text = "Пуш-напоминания",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianBg,
                            border = BorderStroke(0.5.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Нужно разрешение на показ уведомлений",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                ElevatedPrimaryButton(
                                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier.testTag("request_notification_permission_button")
                                ) {
                                    Text("Разрешить")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Фоновые напоминания",
                        subtitle = "Напоминать о непонятых вопросах несколько раз в день",
                        checked = remindersEnabled,
                        onCheckedChange = { remindersEnabled = it },
                        accent = CyanAccent
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Частота: ${remindersPerDay.roundToInt()} раз(а) в день (~каждые ${intervalMinutes / 60} ч. ${intervalMinutes % 60} мин.)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Slider(
                        value = remindersPerDay,
                        onValueChange = { remindersPerDay = it },
                        valueRange = 2f..8f,
                        steps = 5,
                        enabled = remindersEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = CyanAccent
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Тихие часы",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HourStepper(
                            label = "Начало",
                            hour = quietStart,
                            onChange = { quietStart = (it + 24) % 24 },
                            modifier = Modifier.weight(1f)
                        )
                        HourStepper(
                            label = "Конец",
                            hour = quietEnd,
                            onChange = { quietEnd = (it + 24) % 24 },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestPush()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_test_push_button"),
                            border = BorderStroke(0.5.dp, BorderSubtle)
                        ) {
                            Text("Тест пуша", color = TextPrimary)
                        }
                        ElevatedPrimaryButton(
                            onClick = {
                                onSaveReminderSettings(
                                    remindersEnabled,
                                    remindersPerDay.roundToInt(),
                                    quietStart,
                                    quietEnd
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_reminders_button")
                        ) {
                            Text("Применить")
                        }
                    }
                }
            }
        }

        // Self-check explanation gate strictness
        item(key = "explanation_gate_card") {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = BorderSubtle
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = CyanAccent,
                        ringSize = 32.dp,
                        iconSize = 17.dp
                    )
                    Text(
                        text = "Порог закрытия вопроса",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Минимум символов в объяснении: ${minLength.roundToInt()} симв.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Slider(
                    value = minLength,
                    onValueChange = { minLength = it },
                    valueRange = 40f..300f,
                    steps = 12,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = CyanAccent
                    )
                )
                ElevatedPrimaryButton(
                    onClick = { onSaveMinExplanationLength(minLength.roundToInt()) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Сохранить порог (${minLength.roundToInt()} симв.)")
                }
            }
        }

        // Sync queue & history
        item(key = "sync_queue_header") {
            Column {
                Text(
                    text = "Журнал Telegram",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Очередь публикаций",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (pendingCount > 0) {
                                    "Ожидают отправки: $pendingCount"
                                } else {
                                    "Все посты синхронизированы"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pendingCount > 0) CyanAccent else TextSecondary
                            )
                        }
                        ElevatedPrimaryButton(
                            onClick = onSyncPending,
                            enabled = !isTelegramBusy,
                            modifier = Modifier.testTag("sync_telegram_queue_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.CloudSync,
                                contentDescription = null,
                                tint = ObsidianBg,
                                ringColor = ObsidianBg.copy(alpha = 0.38f),
                                ringSize = 22.dp,
                                iconSize = 13.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Синхр.")
                        }
                    }
                }
            }
        }

        if (syncLogs.isEmpty()) {
            item(key = "empty_logs") {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "История публикаций пока пуста.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(syncLogs, key = { it.id }) { log ->
                val statusColor = when (log.status) {
                    SyncStatus.SENT -> CyanAccent
                    SyncStatus.PENDING -> TextSecondary
                    SyncStatus.FAILED -> CoralRedAccent
                }
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = BorderSubtle
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianBg
                        ) {
                            Text(
                                text = log.status.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Row {
                            if (log.status != SyncStatus.SENT) {
                                IconButton(
                                    onClick = { onRetryLog(log) },
                                    enabled = !isTelegramBusy
                                ) {
                                    OutlinedIconRing(
                                        imageVector = Icons.Outlined.Replay,
                                        contentDescription = "Повторить отправку",
                                        tint = CyanAccent,
                                        ringSize = 30.dp,
                                        iconSize = 16.dp
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteLog(log) }) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Удалить из журнала",
                                    tint = TextMuted,
                                    ringSize = 30.dp,
                                    iconSize = 16.dp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!log.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = log.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralRedAccent
                        )
                    } else if (log.telegramMessageId != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Telegram Message ID: #${log.telegramMessageId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun HourStepper(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg,
        border = BorderStroke(0.5.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { onChange(hour - 1) }) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Уменьшить час",
                        tint = TextPrimary,
                        ringSize = 30.dp,
                        iconSize = 16.dp
                    )
                }
                Text(
                    text = String.format("%02d:00", hour),
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanAccent
                )
                IconButton(onClick = { onChange(hour + 1) }) {
                    OutlinedIconRing(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Увеличить час",
                        tint = TextPrimary,
                        ringSize = 30.dp,
                        iconSize = 16.dp
                    )
                }
            }
        }
    }
}
