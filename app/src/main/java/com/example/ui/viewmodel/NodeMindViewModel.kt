package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.drive.DriveSyncOutcome
import com.example.data.llm.DiagnosticQuestionItem
import com.example.data.llm.DiagramSpec
import com.example.data.llm.LlmKeyValidationResult
import com.example.data.llm.LlmLearningSuggestions
import com.example.data.llm.SuggestedTopicItem
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.GapWithTopic
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.ReviewActionType
import com.example.data.local.ReviewLogEntity
import com.example.data.local.SyncStatus
import com.example.data.local.TelegramSyncLogEntity
import com.example.data.local.TopicAiArtifactEntity
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicMaterialEntity
import com.example.data.local.TopicType
import com.example.data.local.TopicWithCounts
import com.example.data.preferences.LlmProvider
import com.example.data.preferences.UserSettings
import com.example.data.telegram.TelegramConnectionResult
import com.example.di.AppContainer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class DailyActivityPoint(
    val dayLabel: String,
    val reviewedCount: Int,
    val resolvedCount: Int,
    val remindedCount: Int
)

data class MasteryStats(
    val totalTopics: Int = 0,
    val openGaps: Int = 0,
    val resolvedGaps: Int = 0,
    val totalReviews: Int = 0,
    val totalRemindersSent: Int = 0,
    val currentStreakDays: Int = 0,
    val averageHoursToResolve: Double = 0.0,
    val dailyActivity: List<DailyActivityPoint> = emptyList(),
    val stubbornGaps: List<GapWithTopic> = emptyList(),
    val countByType: Map<TopicType, Int> = emptyMap(),
    val countByDifficulty: Map<Int, Int> = emptyMap()
)

class NodeMindViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repo = container.knowledgeRepository
    private val telegramRepo = container.telegramSyncRepository
    private val driveRepo = container.googleDriveSyncRepository
    private val llmRepo = container.llmStudioRepository
    private val settingsRepo = container.settingsRepository
    private val reminderScheduler = container.reminderScheduler

    val topicsWithCounts: StateFlow<List<TopicWithCounts>> = repo.topicsWithCounts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allTopics: StateFlow<List<TopicEntity>> = repo.allTopics
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allGapsWithTopic: StateFlow<List<GapWithTopic>> = repo.allGapsWithTopic
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allLinks: StateFlow<List<TopicLinkEntity>> = repo.allLinks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val telegramSyncLogs: StateFlow<List<TelegramSyncLogEntity>> = repo.telegramSyncLogs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val masteryStats: StateFlow<MasteryStats> = combine(
        repo.allTopics,
        repo.allGapsWithTopic,
        repo.allReviewLogs
    ) { topics, gapsWithTopic, logs ->
        computeMasteryStats(topics, gapsWithTopic, logs)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MasteryStats())

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _telegramTestState = MutableStateFlow<TelegramConnectionResult?>(null)
    val telegramTestState: StateFlow<TelegramConnectionResult?> = _telegramTestState.asStateFlow()

    private val _isTelegramBusy = MutableStateFlow(false)
    val isTelegramBusy: StateFlow<Boolean> = _isTelegramBusy.asStateFlow()

    private val _llmValidationState = MutableStateFlow<LlmKeyValidationResult?>(null)
    val llmValidationState: StateFlow<LlmKeyValidationResult?> = _llmValidationState.asStateFlow()

    private val _isLlmBusy = MutableStateFlow(false)
    val isLlmBusy: StateFlow<Boolean> = _isLlmBusy.asStateFlow()

    private val _isDriveSyncing = MutableStateFlow(false)
    val isDriveSyncing: StateFlow<Boolean> = _isDriveSyncing.asStateFlow()

    private val _lastDriveOutcome = MutableStateFlow<DriveSyncOutcome?>(null)
    val lastDriveOutcome: StateFlow<DriveSyncOutcome?> = _lastDriveOutcome.asStateFlow()

    private val _isAutoGraphBusy = MutableStateFlow(false)
    val isAutoGraphBusy: StateFlow<Boolean> = _isAutoGraphBusy.asStateFlow()

    private val _learningSuggestions = MutableStateFlow(LlmLearningSuggestions())
    val learningSuggestions: StateFlow<LlmLearningSuggestions> = _learningSuggestions.asStateFlow()

    private val _isSuggestionsBusy = MutableStateFlow(false)
    val isSuggestionsBusy: StateFlow<Boolean> = _isSuggestionsBusy.asStateFlow()

    private var lastAutoGraphSignature: String = ""

    fun observeTopic(topicId: Long): Flow<TopicEntity?> = repo.observeTopic(topicId)
    fun observeGapsForTopic(topicId: Long): Flow<List<KnowledgeGapEntity>> = repo.observeGapsForTopic(topicId)
    fun observeSnippetsForTopic(topicId: Long): Flow<List<CodeSnippetEntity>> = repo.observeSnippetsForTopic(topicId)
    fun observeMaterialsForTopic(topicId: Long): Flow<List<TopicMaterialEntity>> = repo.observeMaterialsForTopic(topicId)
    fun observeLinksForTopic(topicId: Long): Flow<List<TopicLinkEntity>> = repo.observeLinksForTopic(topicId)
    fun observeAiArtifactsForTopic(topicId: Long): Flow<List<TopicAiArtifactEntity>> = repo.observeAiArtifactsForTopic(topicId)

    fun createTopic(
        title: String,
        type: TopicType,
        difficulty: Int,
        categoryId: String = type.name,
        iconKey: String = "",
        onCreated: (Long) -> Unit = {}
    ) {
        if (title.isBlank()) {
            emitMessage("Введите название темы")
            return
        }
        viewModelScope.launch {
            val id = repo.createTopic(
                title = title,
                type = type,
                difficulty = difficulty,
                whatLearned = "",
                whatUnderstood = "",
                thoughts = "",
                categoryId = categoryId.ifBlank { type.name },
                iconKey = iconKey
            )
            emitMessage("Тема «${title.trim()}» создана")
            onCreated(id)
            if (settings.value.isLlmConfigured) {
                autoBuildGraphIfLlmConnected(force = false, silent = true)
            }
        }
    }

    fun addStudyCategory(
        name: String,
        iconKey: String,
        isProgramming: Boolean,
        onAdded: (com.example.data.preferences.StudyCategory) -> Unit = {}
    ) {
        if (name.isBlank()) {
            emitMessage("Введите название направления")
            return
        }
        viewModelScope.launch {
            val created = settingsRepo.addStudyCategory(name, iconKey, isProgramming)
            emitMessage("Направление «${created.name}» добавлено")
            onAdded(created)
        }
    }

    fun updateStudyCategory(
        id: String,
        name: String,
        iconKey: String,
        isProgramming: Boolean
    ) {
        if (name.isBlank()) {
            emitMessage("Название направления не может быть пустым")
            return
        }
        viewModelScope.launch {
            settingsRepo.updateStudyCategory(id, name, iconKey, isProgramming)
            emitMessage("Направление «${name.trim()}» обновлено")
        }
    }

    fun deleteStudyCategory(id: String) {
        viewModelScope.launch {
            val name = settings.value.studyCategories.firstOrNull { it.id == id }?.name
            settingsRepo.deleteStudyCategory(id)
            emitMessage(
                if (name != null) "Направление «$name» удалено" else "Направление удалено"
            )
        }
    }

    fun updateTopic(topic: TopicEntity) {
        viewModelScope.launch {
            repo.updateTopic(topic)
            emitMessage("Изменения сохранены")
        }
    }

    fun deleteTopic(topicId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteTopic(topicId)
            emitMessage("Тема удалена")
            onDeleted()
        }
    }

    fun addGap(topicId: Long, question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            repo.addGap(topicId, question)
            emitMessage("Вопрос добавлен в список непонятого")
        }
    }

    fun saveGapExplanationDraft(gapId: Long, explanation: String) {
        viewModelScope.launch {
            repo.saveGapExplanationDraft(gapId, explanation)
        }
    }

    fun markGapReviewed(gapId: Long) {
        viewModelScope.launch {
            repo.markGapReviewed(gapId)
            emitMessage("Повторение засчитано в статистику")
        }
    }

    fun resolveGapWithConfirmation(
        gapId: Long,
        explanation: String,
        publishToTelegram: Boolean
    ) {
        viewModelScope.launch {
            val minLen = settings.value.minExplanationLength
            if (explanation.trim().length < minLen) {
                emitMessage("Нужно объяснение минимум $minLen символов")
                return@launch
            }
            val resolved = repo.resolveGap(gapId, explanation) ?: return@launch
            if (publishToTelegram) {
                val topic = repo.getTopicById(resolved.topicId)
                if (topic != null) {
                    val snippets = repo.getSnippetsForTopic(topic.id)
                    val outcome = telegramRepo.publishGapExplanation(topic, resolved, snippets)
                    emitMessage(
                        if (outcome.succeeded) {
                            "Вопрос закрыт, записан в знания и опубликован в Telegram!"
                        } else {
                            "Вопрос закрыт и записан в знания. ${outcome.message}"
                        }
                    )
                } else {
                    emitMessage("Вопрос закрыт и записан в знания")
                }
            } else {
                emitMessage("Вопрос закрыт и записан в знания («Что понял»)")
            }
        }
    }

    fun reopenGap(gapId: Long) {
        viewModelScope.launch {
            repo.reopenGap(gapId)
            emitMessage("Вопрос снова открыт для повторений")
        }
    }

    fun deleteGap(gapId: Long) {
        viewModelScope.launch {
            repo.deleteGap(gapId)
            emitMessage("Вопрос удалён")
        }
    }

    fun publishExistingGapToTelegram(gapId: Long) {
        viewModelScope.launch {
            val gap = repo.getGapById(gapId) ?: return@launch
            val topic = repo.getTopicById(gap.topicId) ?: return@launch
            val snippets = repo.getSnippetsForTopic(topic.id)
            _isTelegramBusy.value = true
            val outcome = telegramRepo.publishGapExplanation(topic, gap, snippets)
            _isTelegramBusy.value = false
            emitMessage(outcome.message)
        }
    }

    fun publishTopicSummaryToTelegram(topicId: Long) {
        viewModelScope.launch {
            val topic = repo.getTopicById(topicId) ?: return@launch
            val snippets = repo.getSnippetsForTopic(topicId)
            _isTelegramBusy.value = true
            val outcome = telegramRepo.publishTopicSummary(topic, snippets)
            _isTelegramBusy.value = false
            emitMessage(outcome.message)
        }
    }

    fun addCodeSnippet(
        topicId: Long,
        title: String,
        language: String,
        code: String,
        notes: String
    ) {
        if (title.isBlank() || code.isBlank()) {
            emitMessage("Заполните заголовок и код сниппета")
            return
        }
        viewModelScope.launch {
            repo.addCodeSnippet(topicId, title, language, code, notes)
            emitMessage("Сниппет добавлен в хранилище кода")
        }
    }

    fun updateCodeSnippet(snippet: CodeSnippetEntity) {
        viewModelScope.launch {
            repo.updateCodeSnippet(snippet)
            emitMessage("Сниппет обновлён")
        }
    }

    fun deleteCodeSnippet(snippetId: Long) {
        viewModelScope.launch {
            repo.deleteCodeSnippet(snippetId)
            emitMessage("Сниппет удалён")
        }
    }

    fun addLinkMaterial(topicId: Long, title: String, url: String, description: String = "") {
        if (url.isBlank()) {
            emitMessage("Укажите ссылку на источник")
            return
        }
        viewModelScope.launch {
            repo.addLinkMaterial(topicId, title, url, description)
            emitMessage("Источник добавлен")
        }
    }

    fun importPdfMaterial(
        topicId: Long,
        uri: Uri,
        customTitle: String? = null,
        description: String = ""
    ) {
        viewModelScope.launch {
            val res = repo.importPdfMaterial(topicId, uri, customTitle, description)
            if (res.isSuccess) {
                emitMessage("PDF сохранён локально в источниках")
            } else {
                emitMessage("Ошибка импорта PDF: ${res.exceptionOrNull()?.localizedMessage ?: "неизвестно"}")
            }
        }
    }

    fun deleteMaterial(materialId: Long) {
        viewModelScope.launch {
            repo.deleteMaterial(materialId)
            emitMessage("Материал удалён")
        }
    }

    fun addTopicLink(sourceTopicId: Long, targetTopicId: Long, relationLabel: String) {
        if (sourceTopicId == targetTopicId) {
            emitMessage("Нельзя связать тему саму с собой")
            return
        }
        viewModelScope.launch {
            repo.addTopicLink(sourceTopicId, targetTopicId, relationLabel)
            emitMessage("Связь добавлена на граф знаний")
        }
    }

    fun deleteTopicLink(linkId: Long) {
        viewModelScope.launch {
            repo.deleteTopicLink(linkId)
            emitMessage("Связь удалена")
        }
    }

    fun saveTelegramSettings(
        botToken: String,
        channelId: String,
        autoPublishDefault: Boolean,
        includeTopicTags: Boolean,
        includeCodeSnippetInPost: Boolean
    ) {
        viewModelScope.launch {
            settingsRepo.saveTelegramConfig(
                botToken = botToken,
                channelId = channelId,
                autoPublishDefault = autoPublishDefault,
                includeTopicTags = includeTopicTags,
                includeCodeSnippetInPost = includeCodeSnippetInPost
            )
            emitMessage("Настройки Telegram сохранены")
        }
    }

    fun testTelegramConnection(botToken: String, channelId: String) {
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val result = telegramRepo.testConnection(botToken, channelId)
            _telegramTestState.value = result
            _isTelegramBusy.value = false
            when (result) {
                is TelegramConnectionResult.Success ->
                    emitMessage("Подключено: ${result.botUsername} → ${result.chatTitle}")
                is TelegramConnectionResult.Error ->
                    emitMessage(result.title)
            }
        }
    }

    fun syncAllPendingTelegram() {
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val outcome = telegramRepo.syncAllPending()
            _isTelegramBusy.value = false
            val msg = when {
                outcome.sentCount == 0 && outcome.failedCount == 0 ->
                    "Очередь синхронизации пуста — всё актуально"
                outcome.failedCount == 0 ->
                    "Синхронизировано постов: ${outcome.sentCount}"
                else ->
                    "Отправлено: ${outcome.sentCount}, ошибок: ${outcome.failedCount}. ${outcome.lastError.orEmpty()}"
            }
            emitMessage(msg)
        }
    }

    fun retryTelegramLog(log: TelegramSyncLogEntity) {
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val outcome = telegramRepo.retryLog(log)
            _isTelegramBusy.value = false
            emitMessage(outcome.message)
        }
    }

    fun deleteTelegramLog(log: TelegramSyncLogEntity) {
        viewModelScope.launch {
            telegramRepo.deleteLog(log)
            emitMessage("Запись удалена из журнала")
        }
    }

    fun saveReminderSettings(
        remindersEnabled: Boolean,
        remindersPerDay: Int,
        quietHoursStart: Int,
        quietHoursEnd: Int
    ) {
        viewModelScope.launch {
            settingsRepo.saveReminderSettings(
                remindersEnabled = remindersEnabled,
                remindersPerDay = remindersPerDay,
                quietHoursStart = quietHoursStart,
                quietHoursEnd = quietHoursEnd
            )
            val updated = settingsRepo.getSettingsOnce()
            reminderScheduler.syncSchedule(updated)
            emitMessage(
                if (remindersEnabled) {
                    "Напоминания: $remindersPerDay раз/день, тихие часы $quietHoursStart:00–$quietHoursEnd:00"
                } else {
                    "Напоминания отключены"
                }
            )
        }
    }

    fun saveMinExplanationLength(length: Int) {
        viewModelScope.launch {
            settingsRepo.saveMinExplanationLength(length)
            emitMessage("Минимальный порог объяснения: $length символов")
        }
    }

    fun sendTestPushNotification() {
        viewModelScope.launch {
            val resultMessage = reminderScheduler.triggerTestReminderNow()
            emitMessage(resultMessage)
        }
    }

    // Google Drive Sync for Sources (OAuth API + Zero-Setup Local APK SAF & Share-to-Drive)
    fun syncSourcesWithGoogleDrive(accessToken: String, scopeTopicId: Long? = null) {
        viewModelScope.launch {
            _isDriveSyncing.value = true
            val outcome = driveRepo.syncSources(accessToken = accessToken, scopeTopicId = scopeTopicId)
            _lastDriveOutcome.value = outcome
            _isDriveSyncing.value = false
            emitMessage(outcome.message)
        }
    }

    fun exportDriveBackupToUri(destinationUri: Uri) {
        viewModelScope.launch {
            _isDriveSyncing.value = true
            val outcome = driveRepo.exportBackupToUri(destinationUri)
            _lastDriveOutcome.value = outcome
            _isDriveSyncing.value = false
            emitMessage(outcome.message)
        }
    }

    fun importDriveBackupFromUri(sourceUri: Uri) {
        viewModelScope.launch {
            _isDriveSyncing.value = true
            val outcome = driveRepo.importBackupFromUri(sourceUri)
            _lastDriveOutcome.value = outcome
            _isDriveSyncing.value = false
            emitMessage(outcome.message)
        }
    }

    fun prepareShareablePdfUris(scopeTopicId: Long? = null, onReady: (List<Uri>) -> Unit) {
        viewModelScope.launch {
            val uris = driveRepo.getShareablePdfUris(scopeTopicId)
            onReady(uris)
        }
    }

    fun showMessage(message: String) {
        emitMessage(message)
    }

    // LLM API Key Validation & Save
    fun validateAndSaveLlmConfig(
        provider: LlmProvider,
        apiKey: String,
        baseUrl: String,
        textModel: String,
        imageModel: String
    ) {
        viewModelScope.launch {
            _isLlmBusy.value = true
            val validation = llmRepo.validateApiKey(
                provider = provider,
                apiKey = apiKey,
                baseUrl = baseUrl,
                textModel = textModel
            )
            _llmValidationState.value = validation
            when (validation) {
                is LlmKeyValidationResult.Valid -> {
                    settingsRepo.saveLlmConfig(
                        provider = provider,
                        apiKey = apiKey,
                        baseUrl = baseUrl,
                        textModel = textModel,
                        imageModel = imageModel,
                        verified = true,
                        verifiedLabel = validation.modelLabel
                    )
                    emitMessage("API-ключ работает и сохранён (${validation.modelLabel})")
                }
                is LlmKeyValidationResult.Invalid -> {
                    settingsRepo.saveLlmConfig(
                        provider = provider,
                        apiKey = apiKey,
                        baseUrl = baseUrl,
                        textModel = textModel,
                        imageModel = imageModel,
                        verified = false,
                        verifiedLabel = ""
                    )
                    emitMessage(validation.errorMessage)
                }
            }
            _isLlmBusy.value = false
        }
    }

    // LLM Knowledge Verification
    fun runLlmKnowledgeCheck(topic: TopicEntity, gaps: List<KnowledgeGapEntity>, customFocus: String = "") {
        viewModelScope.launch {
            _isLlmBusy.value = true
            val outcome = llmRepo.checkTopicKnowledge(topic, gaps, customFocus)
            _isLlmBusy.value = false
            emitMessage(outcome.message)
        }
    }

    // LLM Diagram Generation & Refinement
    fun generateOrRefineDiagram(
        topic: TopicEntity,
        instruction: String,
        existingArtifact: TopicAiArtifactEntity? = null
    ) {
        viewModelScope.launch {
            _isLlmBusy.value = true
            val outcome = llmRepo.generateOrRefineDiagram(topic, instruction, existingArtifact)
            _isLlmBusy.value = false
            emitMessage(outcome.message)
        }
    }

    fun saveEditedDiagram(artifact: TopicAiArtifactEntity, spec: DiagramSpec) {
        viewModelScope.launch {
            llmRepo.saveEditedDiagram(artifact, spec)
            emitMessage("Правки диаграммы сохранены")
        }
    }

    // LLM Knowledge Image Generation & Regeneration
    fun generateOrRegenerateKnowledgeImage(
        topic: TopicEntity,
        promptInstruction: String,
        existingArtifact: TopicAiArtifactEntity? = null
    ) {
        viewModelScope.launch {
            _isLlmBusy.value = true
            val outcome = llmRepo.generateOrRegenerateKnowledgeImage(topic, promptInstruction, existingArtifact)
            _isLlmBusy.value = false
            emitMessage(outcome.message)
        }
    }

    fun deleteAiArtifact(artifact: TopicAiArtifactEntity) {
        viewModelScope.launch {
            llmRepo.deleteArtifact(artifact)
            emitMessage("Удалено")
        }
    }

    // Stoic Ambient & YouTube Music controls
    fun setStoicMusicEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setStoicMusicEnabled(enabled)
        }
    }

    fun setActiveMusicTrack(trackId: String) {
        viewModelScope.launch {
            settingsRepo.setActiveMusicTrackId(trackId)
        }
    }

    fun addYoutubeMusicTrack(title: String, url: String, videoId: String) {
        viewModelScope.launch {
            settingsRepo.addYoutubeTrack(title = title, url = url, videoId = videoId)
            emitMessage("Трек «$title» добавлен и включён")
        }
    }

    fun removeYoutubeMusicTrack(trackId: String) {
        viewModelScope.launch {
            settingsRepo.removeYoutubeTrack(trackId)
            emitMessage("Трек удалён")
        }
    }

    // Automatic LLM Knowledge Graph Builder (only active when LLM is connected)
    fun autoBuildGraphIfLlmConnected(force: Boolean = false, silent: Boolean = false) {
        val currentSettings = settings.value
        if (!currentSettings.isLlmConfigured || _isAutoGraphBusy.value) return
        val currentTopics = allTopics.value
        if (currentTopics.size < 2) return
        val signature = currentTopics.joinToString("|") { "${it.id}:${it.title}" }
        if (!force && signature == lastAutoGraphSignature) return

        viewModelScope.launch {
            _isAutoGraphBusy.value = true
            val outcome = llmRepo.autoBuildKnowledgeGraph(
                topics = allTopics.value,
                existingLinks = allLinks.value
            )
            if (outcome.succeeded) {
                lastAutoGraphSignature = signature
            }
            _isAutoGraphBusy.value = false
            if (!silent || outcome.addedLinksCount > 0) {
                emitMessage(outcome.message)
            }
        }
    }

    // LLM Suggestions: recommended topics & self-check diagnostic questions (only if LLM is connected)
    fun refreshLlmSuggestions(silent: Boolean = false) {
        if (!settings.value.isLlmConfigured || _isSuggestionsBusy.value) return
        viewModelScope.launch {
            _isSuggestionsBusy.value = true
            val openGaps = allGapsWithTopic.value.filter { !it.gap.isResolved }
            val outcome = llmRepo.generateLearningSuggestions(
                topics = allTopics.value,
                openGaps = openGaps
            )
            _isSuggestionsBusy.value = false
            if (outcome.succeeded && outcome.suggestions != null) {
                _learningSuggestions.value = outcome.suggestions
            }
            if (!silent || !outcome.succeeded) {
                emitMessage(outcome.message)
            }
        }
    }

    fun acceptSuggestedTopic(item: SuggestedTopicItem, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.createTopic(
                title = item.title,
                type = item.type,
                difficulty = item.difficulty,
                whatLearned = "",
                whatUnderstood = "",
                thoughts = ""
            )
            _learningSuggestions.value = _learningSuggestions.value.copy(
                topics = _learningSuggestions.value.topics.filterNot { it.id == item.id }
            )
            emitMessage("Тема «${item.title}» добавлена")
            onCreated(id)
            if (settings.value.isLlmConfigured) {
                autoBuildGraphIfLlmConnected(force = false, silent = true)
            }
        }
    }

    fun dismissSuggestedTopic(itemId: String) {
        _learningSuggestions.value = _learningSuggestions.value.copy(
            topics = _learningSuggestions.value.topics.filterNot { it.id == itemId }
        )
    }

    fun markDiagnosticQuestionUnderstood(questionId: String) {
        _learningSuggestions.value = _learningSuggestions.value.copy(
            questions = _learningSuggestions.value.questions.filterNot { it.id == questionId }
        )
        emitMessage("Отмечено как понятое")
    }

    fun markDiagnosticQuestionNotUnderstood(item: DiagnosticQuestionItem) {
        viewModelScope.launch {
            val targetTopicId = item.topicId
                ?: allTopics.value.firstOrNull { it.title.equals(item.topicTitle, ignoreCase = true) }?.id
                ?: allTopics.value.firstOrNull()?.id
                ?: repo.createTopic(
                    title = item.topicTitle.ifBlank { "Диагностика знаний" },
                    type = TopicType.PROGRAMMING_ALGORITHMS,
                    difficulty = 3,
                    whatLearned = "",
                    whatUnderstood = "",
                    thoughts = ""
                )
            repo.addGap(targetTopicId, item.question)
            _learningSuggestions.value = _learningSuggestions.value.copy(
                questions = _learningSuggestions.value.questions.filterNot { it.id == item.id }
            )
            emitMessage("Вопрос добавлен в «Пробелы» для повторений")
        }
    }

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun computeMasteryStats(
        topics: List<TopicEntity>,
        gapsWithTopic: List<GapWithTopic>,
        logs: List<ReviewLogEntity>
    ): MasteryStats {
        val openGaps = gapsWithTopic.count { !it.gap.isResolved }
        val resolvedGapsList = gapsWithTopic.filter { it.gap.isResolved }
        val totalReviews = logs.count {
            it.actionType == ReviewActionType.REVIEWED || it.actionType == ReviewActionType.RESOLVED
        }
        val totalReminders = logs.count { it.actionType == ReviewActionType.PUSH_REMINDED }

        val avgHours = resolvedGapsList.mapNotNull { item ->
            val resolvedAt = item.gap.resolvedAt ?: return@mapNotNull null
            ((resolvedAt - item.gap.createdAt).coerceAtLeast(0L)).toDouble() / TimeUnit.HOURS.toMillis(1)
        }.takeIf { it.isNotEmpty() }?.average() ?: 0.0

        // Last 7 days daily breakdown
        val dayBuckets = mutableListOf<DailyActivityPoint>()
        val activeDayKeys = logs
            .filter { it.actionType != ReviewActionType.PUSH_REMINDED }
            .map { dayKeyForMillis(it.timestamp) }
            .toSet()

        val logsByDay = logs.groupBy { dayKeyForMillis(it.timestamp) }
        val dayLabels = arrayOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")

        for (offset in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = dayKeyForCalendar(cal)
            val dayLogs = logsByDay[key].orEmpty()
            val label = dayLabels[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            dayBuckets.add(
                DailyActivityPoint(
                    dayLabel = label,
                    reviewedCount = dayLogs.count { it.actionType == ReviewActionType.REVIEWED },
                    resolvedCount = dayLogs.count { it.actionType == ReviewActionType.RESOLVED },
                    remindedCount = dayLogs.count { it.actionType == ReviewActionType.PUSH_REMINDED }
                )
            )
        }

        // Streak calculation
        var streak = 0
        val cal = Calendar.getInstance()
        val todayKey = dayKeyForCalendar(cal)
        if (todayKey !in activeDayKeys) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (dayKeyForCalendar(cal) in activeDayKeys) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val stubbornGaps = gapsWithTopic
            .filter { !it.gap.isResolved }
            .sortedByDescending { it.gap.remindedCount * 2 + it.gap.reviewedCount + it.topicDifficulty }
            .take(5)

        val countByType = topics.groupingBy { it.type }.eachCount()
        val countByDifficulty = topics.groupingBy { it.difficulty.coerceIn(1, 5) }.eachCount()

        return MasteryStats(
            totalTopics = topics.size,
            openGaps = openGaps,
            resolvedGaps = resolvedGapsList.size,
            totalReviews = totalReviews,
            totalRemindersSent = totalReminders,
            currentStreakDays = streak,
            averageHoursToResolve = avgHours,
            dailyActivity = dayBuckets,
            stubbornGaps = stubbornGaps,
            countByType = countByType,
            countByDifficulty = countByDifficulty
        )
    }

    private fun dayKeyForMillis(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return dayKeyForCalendar(cal)
    }

    private fun dayKeyForCalendar(cal: Calendar): Int {
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NodeMindViewModel(container) as T
        }
    }
}
