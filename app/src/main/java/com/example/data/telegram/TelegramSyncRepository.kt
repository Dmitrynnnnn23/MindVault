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

enum class TelegramErrorKind {
    MISSING_FIELDS,
    INVALID_TOKEN_FORMAT,
    BOT_NOT_FOUND,
    CHANNEL_NOT_FOUND,
    NO_BOT_RIGHTS,
    NETWORK_ERROR,
    UNKNOWN
}

sealed interface TelegramConnectionResult {
    data class Success(
        val botUsername: String,
        val chatTitle: String,
        val normalizedChannel: String
    ) : TelegramConnectionResult

    data class Error(
        val kind: TelegramErrorKind,
        val title: String,
        val message: String,
        val fixHint: String
    ) : TelegramConnectionResult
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

    companion object {
        private const val API_ORIGIN = "https://api.telegram.org"
        private val TOKEN_REGEX = Regex("^\\d{6,15}:[A-Za-z0-9_-]{20,100}$")
    }

    private fun normalizeToken(raw: String): String {
        val trimmed = raw.trim().replace("\\s+".toRegex(), "")
        return if (trimmed.startsWith("bot", ignoreCase = true) && trimmed.contains(":")) {
            trimmed.substring(3)
        } else {
            trimmed
        }
    }

    private fun normalizeChannelId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        // Handle pasted links like https://t.me/nodemind_notes or t.me/nodemind_notes
        val linkMatch = Regex("^(?:https?://)?(?:www\\.)?(?:t\\.me|telegram\\.me)/([A-Za-z0-9_]{3,})/?$")
            .matchEntire(trimmed)
        if (linkMatch != null) {
            return "@${linkMatch.groupValues[1]}"
        }
        // Numeric chat ID (e.g. -1001234567890)
        if (trimmed.matches(Regex("^-?\\d+$"))) {
            return trimmed
        }
        // Public channel username without leading @
        return if (trimmed.startsWith("@")) trimmed else "@$trimmed"
    }

    private fun botEndpoint(token: String, method: String): String =
        "$API_ORIGIN/bot$token/$method"

    private fun sanitizeSensitiveText(text: String, token: String): String {
        var result = text
        if (token.isNotBlank()) {
            result = result.replace(token, "***")
        }
        return result.replace(Regex("bot\\d{6,15}:[A-Za-z0-9_-]+"), "bot***")
    }

    suspend fun testConnection(botToken: String, channelId: String): TelegramConnectionResult =
        withContext(Dispatchers.IO) {
            val cleanToken = normalizeToken(botToken)
            val cleanChannel = normalizeChannelId(channelId)

            if (cleanToken.isBlank() || cleanChannel.isBlank()) {
                return@withContext TelegramConnectionResult.Error(
                    kind = TelegramErrorKind.MISSING_FIELDS,
                    title = "Не заполнены поля",
                    message = "Укажите Bot Token и ID или @username канала.",
                    fixHint = "Скопируйте токен у @BotFather и введите @username канала (или ID вида -100...)."
                )
            }

            if (!TOKEN_REGEX.matches(cleanToken)) {
                return@withContext TelegramConnectionResult.Error(
                    kind = TelegramErrorKind.INVALID_TOKEN_FORMAT,
                    title = "Неверный формат токена бота",
                    message = "Токен должен выглядеть примерно так: 123456789:AAH...",
                    fixHint = "Откройте @BotFather → /mybots → выберите бота → API Token и скопируйте токен целиком без пробелов."
                )
            }

            try {
                // Step 1: Verify bot exists via getMe
                val meResp = api.getMe(botEndpoint(cleanToken, "getMe"))
                val meBody = meResp.body()
                if (!meResp.isSuccessful || meBody == null || !meBody.ok || meBody.result == null) {
                    val rawErr = parseErrorMessage(meResp.errorBody()?.string(), meBody?.description)
                    return@withContext TelegramConnectionResult.Error(
                        kind = TelegramErrorKind.BOT_NOT_FOUND,
                        title = "Бот не существует или токен неверный",
                        message = "Telegram отклонил токен (${meResp.code()}: $rawErr).",
                        fixHint = "Проверьте токен в @BotFather (/mybots → API Token). Если токен перевыпускали — вставьте новый."
                    )
                }

                val botUser = meBody.result
                val botName = botUser.username?.let { "@$it" } ?: botUser.firstName

                // Step 2: Verify channel exists and is visible to the bot via getChat
                val chatResp = api.getChat(botEndpoint(cleanToken, "getChat"), cleanChannel)
                val chatBody = chatResp.body()
                if (!chatResp.isSuccessful || chatBody == null || !chatBody.ok || chatBody.result == null) {
                    val rawErr = parseErrorMessage(chatResp.errorBody()?.string(), chatBody?.description)
                    val lower = rawErr.lowercase()
                    val isRightsIssue = chatResp.code() == 403 ||
                        lower.contains("kicked") ||
                        lower.contains("forbidden") ||
                        lower.contains("not a member")

                    return@withContext if (isRightsIssue) {
                        TelegramConnectionResult.Error(
                            kind = TelegramErrorKind.NO_BOT_RIGHTS,
                            title = "У бота $botName нет доступа к каналу",
                            message = "Бот найден, но Telegram запретил доступ к каналу $cleanChannel.",
                            fixHint = "Добавьте бота $botName в администраторы канала $cleanChannel и включите право «Публикация сообщений»."
                        )
                    } else {
                        TelegramConnectionResult.Error(
                            kind = TelegramErrorKind.CHANNEL_NOT_FOUND,
                            title = "Канал $cleanChannel не найден",
                            message = "Бот $botName работает, но канал не существует или скрыт ($rawErr).",
                            fixHint = "1) Проверьте правильность @username публичного канала.\n2) Если канал приватный — укажите его числовой ID (начинается с -100...) и сначала добавьте $botName администратором канала."
                        )
                    }
                }

                val chat = chatBody.result
                val chatTitle = chat.title
                    ?: chat.username?.let { "@$it" }
                    ?: cleanChannel

                // Step 3: Verify bot has administrator & posting permissions via getChatMember
                val memberResp = api.getChatMember(
                    fullUrl = botEndpoint(cleanToken, "getChatMember"),
                    chatId = cleanChannel,
                    userId = botUser.id
                )
                val memberBody = memberResp.body()
                if (!memberResp.isSuccessful || memberBody == null || !memberBody.ok || memberBody.result == null) {
                    val rawErr = parseErrorMessage(memberResp.errorBody()?.string(), memberBody?.description)
                    return@withContext TelegramConnectionResult.Error(
                        kind = TelegramErrorKind.NO_BOT_RIGHTS,
                        title = "У бота нет прав в канале «$chatTitle»",
                        message = "Бот $botName и канал «$chatTitle» найдены, но бот не добавлен администратором ($rawErr).",
                        fixHint = "Откройте «$chatTitle» в Telegram → Управление каналом → Администраторы → Добавить администратора → выберите $botName и включите «Публикация сообщений»."
                    )
                }

                val member = memberBody.result
                val status = member.status.lowercase()
                val isChannel = chat.type.equals("channel", ignoreCase = true)

                val hasRights = when {
                    status == "creator" -> true
                    status == "administrator" -> {
                        if (isChannel) {
                            member.canPostMessages != false
                        } else {
                            member.canSendMessages != false
                        }
                    }
                    !isChannel && status == "member" -> true
                    else -> false
                }

                if (!hasRights) {
                    val detail = when {
                        status == "left" || status == "kicked" ->
                            "Бот $botName не состоит в канале «$chatTitle»."
                        status == "administrator" && isChannel && member.canPostMessages == false ->
                            "Бот $botName добавлен администратором «$chatTitle», но право «Публикация сообщений» выключено."
                        status == "member" && isChannel ->
                            "Бот $botName обычный подписчик канала «$chatTitle», а для публикации нужны права администратора."
                        else ->
                            "Статус бота в «$chatTitle»: $status — недостаточно прав для отправки сообщений."
                    }
                    return@withContext TelegramConnectionResult.Error(
                        kind = TelegramErrorKind.NO_BOT_RIGHTS,
                        title = "У бота нет прав публикации в «$chatTitle»",
                        message = detail,
                        fixHint = "Откройте «$chatTitle» в Telegram → Настройки канала → Администраторы → выберите $botName → включите «Публикация сообщений» и сохраните."
                    )
                }

                TelegramConnectionResult.Success(
                    botUsername = botName,
                    chatTitle = chatTitle,
                    normalizedChannel = cleanChannel
                )
            } catch (e: Exception) {
                val safeMsg = sanitizeSensitiveText(e.localizedMessage ?: "нет подключения к api.telegram.org", cleanToken)
                TelegramConnectionResult.Error(
                    kind = TelegramErrorKind.NETWORK_ERROR,
                    title = "Не удалось связаться с Telegram",
                    message = "Сетевая ошибка: $safeMsg",
                    fixHint = "Проверьте интернет-соединение на телефоне. Если Telegram API ограничен провайдером, включите VPN."
                )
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
        val cleanToken = normalizeToken(settings.botToken)
        val cleanChannel = normalizeChannelId(settings.channelId)
        if (cleanToken.isBlank() || cleanChannel.isBlank()) {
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
                fullUrl = botEndpoint(cleanToken, "sendMessage"),
                request = SendMessageRequest(
                    chatId = cleanChannel,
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
                val rawErr = parseErrorMessage(response.errorBody()?.string(), body?.description)
                val friendlyErr = formatPublishError(response.code(), rawErr, cleanChannel)
                dao.updateTelegramSyncLog(
                    log.copy(
                        status = SyncStatus.FAILED,
                        errorMessage = friendlyErr
                    )
                )
                TelegramPublishOutcome(succeeded = false, message = friendlyErr)
            }
        } catch (e: Exception) {
            val err = sanitizeSensitiveText(e.localizedMessage ?: "Нет подключения к сети", cleanToken)
            dao.updateTelegramSyncLog(
                log.copy(
                    status = SyncStatus.FAILED,
                    errorMessage = err
                )
            )
            TelegramPublishOutcome(succeeded = false, message = "Ошибка отправки (сохранено в очередь): $err")
        }
    }

    private fun formatPublishError(httpCode: Int, rawErr: String, channel: String): String {
        val lower = rawErr.lowercase()
        return when {
            httpCode == 401 || httpCode == 404 || lower.contains("unauthorized") ->
                "Бот не найден или неверный токен. Проверьте Bot Token в настройках Telegram."
            lower.contains("chat not found") ->
                "Канал $channel не существует или бот не добавлен в него. Проверьте @username / ID канала."
            httpCode == 403 || lower.contains("not enough rights") ||
                lower.contains("have no rights") || lower.contains("not a member") ||
                lower.contains("need administrator rights") || lower.contains("kicked") ->
                "У бота нет прав публикации в канале $channel. Добавьте бота администратором с правом «Публикация сообщений»."
            else -> "Ошибка Telegram ($httpCode): $rawErr"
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
