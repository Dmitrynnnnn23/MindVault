package com.example.ui.screens

import android.Manifest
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.ui.components.TechCard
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
    var hasNotificationPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val launchDriveAuth = rememberGoogleDriveSyncLauncher(
        onTokenReady = onSyncGoogleDriveWithToken,
        onError = onDriveAuthError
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
            Column {
                Text(
                    text = "Сервисы и Настройки",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "LLM API, Google Диск для источников, Telegram Bot API и пуш-напоминания",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // LLM API configuration & key validation card
        item(key = "llm_config_card") {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = VioletAccent.copy(alpha = 0.5f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent)
                    Text(
                        text = "LLM API (проверка, диаграммы, картинки)",
                        style = MaterialTheme.typography.titleMedium,
                        color = VioletAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Выберите провайдера и введите ваш API-ключ. При сохранении выполняется живая проверка работоспособности ключа через API.",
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
                                selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                selectedLabelColor = VioletAccent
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
                            Icon(
                                imageVector = if (showLlmKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showLlmKey) "Скрыть ключ" else "Показать ключ",
                                tint = TextSecondary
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

                // Live or persisted API key validation status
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
                        color = if (ok) EmeraldAccent.copy(alpha = 0.14f) else CoralRedAccent.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (ok) EmeraldAccent.copy(alpha = 0.45f) else CoralRedAccent.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.VerifiedUser else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) EmeraldAccent else CoralRedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) EmeraldAccent else CoralRedAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletAccent,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("llm_validate_save_button")
                ) {
                    if (isLlmBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Проверяю ключ через API...")
                    } else {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Проверить ключ и сохранить")
                    }
                }
            }
        }

        // Google Drive Sources Sync Card
        item(key = "google_drive_card") {
            val lastSyncFormatted = remember(settings.driveLastSyncedAt) {
                if (settings.driveLastSyncedAt > 0L) {
                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                        .format(Date(settings.driveLastSyncedAt))
                } else null
            }

            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = EmeraldAccent.copy(alpha = 0.45f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (settings.driveConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                        contentDescription = null,
                        tint = EmeraldAccent
                    )
                    Text(
                        text = "Google Диск — синхронизация источников",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "PDF-файлы, ссылки и их описания синхронизируются с отдельной папкой «NodeMind Sources» на вашем Google Диске. Приложение запрашивает доступ только к своим файлам.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (lastSyncFormatted != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Последняя синхронизация: $lastSyncFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }

                if (lastDriveOutcome != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val ok = lastDriveOutcome.succeeded
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (ok) EmeraldAccent.copy(alpha = 0.14f) else CoralRedAccent.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (ok) EmeraldAccent.copy(alpha = 0.4f) else CoralRedAccent.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lastDriveOutcome.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) EmeraldAccent else CoralRedAccent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = launchDriveAuth,
                    enabled = !isDriveSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_drive_sync_button")
                ) {
                    if (isDriveSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Синхронизирую источники...")
                    } else {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (settings.driveConnected) "Синхронизировать с Google Диском" else "Подключить Google Диск"
                        )
                    }
                }
            }
        }

        // Telegram Bot API card
        item(key = "telegram_config_card") {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = TelegramBlue.copy(alpha = 0.45f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, tint = TelegramBlue)
                    Text(
                        text = "Подключение Telegram-канала",
                        style = MaterialTheme.typography.titleMedium,
                        color = TelegramBlue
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
                            Icon(
                                imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showToken) "Скрыть токен" else "Показать токен",
                                tint = TextSecondary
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
                    Spacer(modifier = Modifier.height(8.dp))
                    val ok = testResult is TelegramConnectionResult.Success
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (ok) EmeraldAccent.copy(alpha = 0.14f) else CoralRedAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (ok) EmeraldAccent.copy(alpha = 0.4f) else CoralRedAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) EmeraldAccent else CoralRedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (testResult) {
                                    is TelegramConnectionResult.Success ->
                                        "Связь активна: ${testResult.botUsername} → ${testResult.chatTitle}"
                                    is TelegramConnectionResult.Error -> testResult.message
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) EmeraldAccent else CoralRedAccent
                            )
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telegram_test_button"),
                        border = BorderStroke(1.dp, TelegramBlue)
                    ) {
                        if (isTelegramBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TelegramBlue
                            )
                        } else {
                            Text("Проверить", color = TelegramBlue)
                        }
                    }
                    Button(
                        onClick = {
                            onSaveTelegramConfig(botToken, channelId, autoPublish, includeTags, includeCode)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telegram_save_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TelegramBlue,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Сохранить")
                    }
                }
            }
        }

        // Push reminders & quiet hours card
        item(key = "reminders_card") {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AmberAccent.copy(alpha = 0.4f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AmberAccent)
                    Text(
                        text = "Настойчивые пуш-напоминания",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberAccent
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralRedAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralRedAccent.copy(alpha = 0.4f)),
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
                                color = CoralRedAccent,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralRedAccent),
                                modifier = Modifier.testTag("request_notification_permission_button")
                            ) {
                                Text("Разрешить")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Включить фоновые напоминания",
                    subtitle = "Напоминать о непонятых вопросах несколько раз в день",
                    checked = remindersEnabled,
                    onCheckedChange = { remindersEnabled = it },
                    accent = AmberAccent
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
                        thumbColor = AmberAccent,
                        activeTrackColor = AmberAccent
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Тихие часы (пуши не приходят)",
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_test_push_button"),
                        border = BorderStroke(1.dp, AmberAccent)
                    ) {
                        Text("Тест пуша", color = AmberAccent)
                    }
                    Button(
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
                            .testTag("save_reminders_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberAccent,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text("Применить")
                    }
                }
            }
        }

        // Self-check explanation gate strictness
        item(key = "explanation_gate_card") {
            TechCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = EmeraldAccent.copy(alpha = 0.35f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldAccent)
                    Text(
                        text = "Порог закрытия вопроса",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Минимум символов в объяснении для разблокировки закрытия: ${minLength.roundToInt()} симв.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Slider(
                    value = minLength,
                    onValueChange = { minLength = it },
                    valueRange = 40f..300f,
                    steps = 12,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldAccent,
                        activeTrackColor = EmeraldAccent
                    )
                )
                Button(
                    onClick = { onSaveMinExplanationLength(minLength.roundToInt()) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Сохранить порог (${minLength.roundToInt()} симв.)")
                }
            }
        }

        // Sync queue & history
        item(key = "sync_queue_header") {
            TechCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Журнал и очередь Telegram",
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
                            color = if (pendingCount > 0) AmberAccent else EmeraldAccent
                        )
                    }
                    Button(
                        onClick = onSyncPending,
                        enabled = !isTelegramBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("sync_telegram_queue_button")
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Синхр.")
                    }
                }
            }
        }

        if (syncLogs.isEmpty()) {
            item(key = "empty_logs") {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "История публикаций пока пуста. Когда вы закроете непонятый вопрос с публикацией в Telegram или отправите конспект, запись появится здесь.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(syncLogs, key = { it.id }) { log ->
                val statusColor = when (log.status) {
                    SyncStatus.SENT -> EmeraldAccent
                    SyncStatus.PENDING -> AmberAccent
                    SyncStatus.FAILED -> CoralRedAccent
                }
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = statusColor.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = log.status.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Row {
                            if (log.status != SyncStatus.SENT) {
                                IconButton(
                                    onClick = { onRetryLog(log) },
                                    enabled = !isTelegramBusy
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay,
                                        contentDescription = "Повторить отправку",
                                        tint = CyanAccent
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteLog(log) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить из журнала",
                                    tint = TextMuted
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
                            color = IndigoAccent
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
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { onChange(hour - 1) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Уменьшить час", tint = TextPrimary)
                }
                Text(
                    text = String.format("%02d:00", hour),
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanAccent
                )
                IconButton(onClick = { onChange(hour + 1) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Увеличить час", tint = TextPrimary)
                }
            }
        }
    }
}
