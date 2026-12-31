package com.example.data.telegram

import com.example.data.local.CodeSnippetEntity
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.NodeMindDao
import com.example.data.local.NoteBlockCodec
import com.example.data.local.SyncStatus
import com.example.data.local.TelegramSyncLogEntity
import com.example.data.local.TopicEntity
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.UserSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface TelegramConnectionResult {
    data class Success(val botUsername: String, val chatTitle: String) : TelegramConnectionResult
    data class Error(val message: String) : TelegramConnectionResult
}

data class TelegramPublishOutcome(
    val succeeded: Boolean,
    val message: String,
    val telegramMessageId: Long? = null
)

data class TelegramBatchSyncOutcome(
    val sentCount: Int,
    val failedCount: Int,
    val lastError: String?
)

class TelegramSyncRepository(
    private val api: TelegramBotApi,
    private val dao: NodeMindDao,
    private val settingsRepository: SettingsRepository,
    private val moshi: Moshi
) {

    suspend fun testConnection(botToken: String, channelId: String): TelegramConnectionResult =
        withContext(Dispatchers.IO) {
            val cleanToken = botToken.trim()
            val cleanChannel = channelId.trim()
            if (cleanToken.isBlank() || cleanChannel.isBlank()) {
                return@withContext TelegramConnectionResult.Error(
                    "Укажите Bot Token и ID/@username канала"
                )
            }
            try {
                val meResp = api.getMe(cleanToken)
                val meBody = meResp.body()
                if (!meResp.isSuccessful || meBody == null || !meBody.ok || meBody.result == null) {
                    val err = parseErrorMessage(meResp.errorBody()?.string(), meBody?.description)
                    return@withContext TelegramConnectionResult.Error("Ошибка токена бота: $err")
                }

                val chatResp = api.getChat(cleanToken, cleanChannel)
                val chatBody = chatResp.body()
                if (!chatResp.isSuccessful || chatBody == null || !chatBody.ok || chatBody.result == null) {
                    val err = parseErrorMessage(chatResp.errorBody()?.string(), chatBody?.description)
                    return@withContext TelegramConnectionResult.Error("Канал недоступен боту: $err")
                }

                val botName = meBody.result.username?.let { "@$it" } ?: meBody.result.firstName
                val chatTitle = chatBody.result.title
                    ?: chatBody.result.username?.let { "@$it" }
                    ?: cleanChannel
                TelegramConnectionResult.Success(botUsername = botName, chatTitle = chatTitle)
            } catch (e: Exception) {
                TelegramConnectionResult.Error("Сетевая ошибка: ${e.localizedMessage ?: "нет подключения"}")
            }
        }

    fun formatGapPost(
        topic: TopicEntity,
        gap: KnowledgeGapEntity,
        snippets: List<CodeSnippetEntity>,
        settings: UserSettings
    ): String {
        val sb = StringBuilder()
        sb.append("<b>").append(escapeHtml(topic.title)).append("</b>\n")
        sb.append("Сложность: ").append(difficultyBar(topic.difficulty))
            .append(" (").append(topic.difficulty).append("/5)\n\n")
        sb.append("<b>Вопрос, который разбирал:</b>\n")
        sb.append("<i>").append(escapeHtml(gap.question)).append("</i>\n\n")
        sb.append("<b>Моё объяснение:</b>\n")
        sb.append(escapeHtml(gap.explanation.trim()))

        if (settings.includeCodeSnippetInPost && topic.type.isProgrammingType && snippets.isNotEmpty()) {
            val first = snippets.first()
            val trimmedCode = first.code.trim().take(1200)
            sb.append("\n\n<b>Код (").append(escapeHtml(first.language)).append(") — ")
                .append(escapeHtml(first.title)).append(":</b>\n")
            sb.append("<pre><code>").append(escapeHtml(trimmedCode)).append("</code></pre>")
        }

        if (settings.includeTopicTags) {
            sb.append("\n\n#").append(topic.type.tag).append(" #NodeMind")
        }
        return sb.toString().take(4090)
    }

    fun formatTopicSummaryPost(
        topic: TopicEntity,
        snippets: List<CodeSnippetEntity>,
        settings: UserSettings
    ): String {
        val sb = StringBuilder()
        sb.append("<b>").append(escapeHtml(topic.title)).append("</b>\n")
        sb.append("Тип: ").append(escapeHtml(topic.type.displayName))
            .append(" · Сложность: ").append(topic.difficulty).append("/5\n")

        val learnedPlain = NoteBlockCodec.toPlainText(topic.whatLearned)
        val understoodPlain = NoteBlockCodec.toPlainText(topic.whatUnderstood)
        val thoughtsPlain = NoteBlockCodec.toPlainText(topic.thoughts)
        if (learnedPlain.isNotBlank()) {
            sb.append("\n<b>Что выучил:</b>\n").append(escapeHtml(learnedPlain))
        }
        if (understoodPlain.isNotBlank()) {
            sb.append("\n\n<b>Ключевое понимание:</b>\n").append(escapeHtml(understoodPlain))
        }
        if (thoughtsPlain.isNotBlank()) {
            sb.append("\n\n<b>Мои мысли:</b>\n").append(escapeHtml(thoughtsPlain))
        }
        if (settings.includeCodeSnippetInPost && snippets.isNotEmpty()) {
            val first = snippets.first()
            sb.append("\n\n<b>Код (").append(escapeHtml(first.language)).append("):</b>\n")
            sb.append("<pre><code>").append(escapeHtml(first.code.trim().take(1200))).append("</code></pre>")
        }
        if (settings.includeTopicTags) {
            sb.append("\n\n#").append(topic.type.tag).append(" #NodeMind")
        }
        return sb.toString().take(4090)
    }

    suspend fun publishGapExplanation(
        topic: TopicEntity,
        gap: KnowledgeGapEntity,
        snippets: List<CodeSnippetEntity>
    ): TelegramPublishOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        val payload = formatGapPost(topic, gap, snippets, settings)
        val logId = dao.insertTelegramSyncLog(
            TelegramSyncLogEntity(
                topicId = topic.id,
                gapId = gap.id,
                title = "${topic.title}: ${gap.question.take(60)}",
                formattedPayload = payload,
                status = SyncStatus.PENDING
            )
        )
        val log = TelegramSyncLogEntity(
            id = logId,
            topicId = topic.id,
            gapId = gap.id,
            title = "${topic.title}: ${gap.question.take(60)}",
            formattedPayload = payload,
            status = SyncStatus.PENDING
        )
        dispatchLog(log, settings)
    }

    suspend fun publishTopicSummary(
        topic: TopicEntity,
        snippets: List<CodeSnippetEntity>
    ): TelegramPublishOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        val payload = formatTopicSummaryPost(topic, snippets, settings)
        val logId = dao.insertTelegramSyncLog(
            TelegramSyncLogEntity(
                topicId = topic.id,
                gapId = null,
                title = "Конспект: ${topic.title}",
                formattedPayload = payload,
                status = SyncStatus.PENDING
            )
        )
        val log = TelegramSyncLogEntity(
            id = logId,
            topicId = topic.id,
            gapId = null,
            title = "Конспект: ${topic.title}",
            formattedPayload = payload,
            status = SyncStatus.PENDING
        )
        dispatchLog(log, settings)
    }

    suspend fun retryLog(log: TelegramSyncLogEntity): TelegramPublishOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        dispatchLog(log, settings)
    }

    suspend fun syncAllPending(): TelegramBatchSyncOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        val unsent = dao.getUnsentTelegramLogs()
        if (unsent.isEmpty()) {
            return@withContext TelegramBatchSyncOutcome(0, 0, null)
        }
        var sent = 0
        var failed = 0
        var lastError: String? = null
        for (item in unsent) {
            val res = dispatchLog(item, settings)
            if (res.succeeded) {
                sent++
            } else {
                failed++
                lastError = res.message
            }
        }
        TelegramBatchSyncOutcome(sentCount = sent, failedCount = failed, lastError = lastError)
    }

    suspend fun deleteLog(log: TelegramSyncLogEntity) = withContext(Dispatchers.IO) {
        dao.deleteTelegramSyncLog(log)
    }

    private suspend fun dispatchLog(
        log: TelegramSyncLogEntity,
        settings: UserSettings
    ): TelegramPublishOutcome {
        if (!settings.isTelegramConfigured) {
            val msg = "Telegram не настроен: пост сохранён в очереди синхронизации"
            dao.updateTelegramSyncLog(
                log.copy(
                    status = SyncStatus.PENDING,
                    errorMessage = msg
                )
            )
            return TelegramPublishOutcome(succeeded = false, message = msg)
        }
        return try {
            val response = api.sendMessage(
                token = settings.botToken.trim(),
                request = SendMessageRequest(
                    chatId = settings.channelId.trim(),
                    text = log.formattedPayload,
                    parseMode = "HTML"
                )
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.ok && body.result != null) {
                val msgId = body.result.messageId
                dao.updateTelegramSyncLog(
                    log.copy(
                        status = SyncStatus.SENT,
                        errorMessage = null,
                        telegramMessageId = msgId,
                        sentAt = System.currentTimeMillis()
                    )
                )
                log.gapId?.let { gapId ->
                    dao.getGapById(gapId)?.let { gap ->
                        dao.updateGap(gap.copy(publishedToTelegram = true, telegramMessageId = msgId))
                    }
                }
                TelegramPublishOutcome(
                    succeeded = true,
                    message = "Опубликовано в Telegram (#$msgId)",
                    telegramMessageId = msgId
                )
            } else {
                val err = parseErrorMessage(response.errorBody()?.string(), body?.description)
                dao.updateTelegramSyncLog(
                    log.copy(
                        status = SyncStatus.FAILED,
                        errorMessage = err
                    )
                )
                TelegramPublishOutcome(succeeded = false, message = "Telegram API: $err")
            }
        } catch (e: Exception) {
            val err = e.localizedMessage ?: "Нет подключения к сети"
            dao.updateTelegramSyncLog(
                log.copy(
                    status = SyncStatus.FAILED,
                    errorMessage = err
                )
            )
            TelegramPublishOutcome(succeeded = false, message = "Ошибка отправки (сохранено в очередь): $err")
        }
    }

    private fun parseErrorMessage(rawErrorBody: String?, fallback: String?): String {
        if (!fallback.isNullOrBlank()) return fallback
        if (!rawErrorBody.isNullOrBlank()) {
            runCatching {
                val type = Types.newParameterizedType(TelegramApiResponse::class.java, Any::class.java)
                val adapter = moshi.adapter<TelegramApiResponse<Any>>(type)
                adapter.fromJson(rawErrorBody)?.description
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return "Неизвестная ошибка API"
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    private fun difficultyBar(level: Int): String {
        val clamped = level.coerceIn(1, 5)
        return "●".repeat(clamped) + "○".repeat(5 - clamped)
    }
}
