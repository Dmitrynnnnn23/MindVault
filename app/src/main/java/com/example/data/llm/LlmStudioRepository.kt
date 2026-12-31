package com.example.data.llm

import android.content.Context
import android.util.Base64
import com.example.data.local.AiArtifactKind
import com.example.data.local.GapWithTopic
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.NodeMindDao
import com.example.data.local.NoteBlockCodec
import com.example.data.local.TopicAiArtifactEntity
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicType
import com.example.data.preferences.LlmProvider
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.util.UUID

sealed interface LlmKeyValidationResult {
    data class Valid(
        val providerLabel: String,
        val modelLabel: String,
        val detailMessage: String
    ) : LlmKeyValidationResult

    data class Invalid(val errorMessage: String) : LlmKeyValidationResult
}

data class LlmGraphBuildOutcome(
    val succeeded: Boolean,
    val addedLinksCount: Int,
    val message: String
)

data class SuggestedTopicItem(
    val id: String,
    val title: String,
    val type: TopicType,
    val difficulty: Int,
    val reason: String
)

data class DiagnosticQuestionItem(
    val id: String,
    val question: String,
    val topicId: Long?,
    val topicTitle: String,
    val focusLabel: String
)

data class LlmLearningSuggestions(
    val topics: List<SuggestedTopicItem> = emptyList(),
    val questions: List<DiagnosticQuestionItem> = emptyList(),
    val generatedAt: Long = 0L
)

data class LlmSuggestionsOutcome(
    val succeeded: Boolean,
    val suggestions: LlmLearningSuggestions?,
    val message: String
)

data class LlmOperationOutcome(
    val succeeded: Boolean,
    val message: String,
    val artifactId: Long? = null
)

private data class RawLlmTextResponse(
    val text: String,
    val resolvedModelName: String
)

private data class RawLlmImageResponse(
    val imageBytes: ByteArray,
    val resolvedModelName: String
)

class LlmStudioRepository(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val dao: NodeMindDao,
    private val settingsRepository: SettingsRepository
) {
    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()

    private fun aiImagesDir(): File = File(context.filesDir, "ai_images").apply {
        if (!exists()) mkdirs()
    }

    suspend fun validateApiKey(
        provider: LlmProvider,
        apiKey: String,
        baseUrl: String,
        textModel: String
    ): LlmKeyValidationResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = textModel.trim().ifBlank { provider.defaultTextModel }
        val cleanUrl = normalizeAndValidateBaseUrl(baseUrl.trim().ifBlank { provider.defaultBaseUrl })
            ?: return@withContext LlmKeyValidationResult.Invalid(
                "Некорректный или небезопасный Base URL (требуется публичный HTTPS-адрес)"
            )

        if (cleanKey.isBlank()) {
            return@withContext LlmKeyValidationResult.Invalid("Введите API-ключ")
        }

        try {
            when (provider) {
                LlmProvider.GEMINI -> {
                    val modelsReq = Request.Builder()
                        .url("${cleanUrl}models?pageSize=20")
                        .addHeader("x-goog-api-key", cleanKey)
                        .get()
                        .build()
                    okHttpClient.newCall(modelsReq).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            return@withContext LlmKeyValidationResult.Invalid(
                                "Ключ отклонён (${resp.code}): ${extractApiError(bodyStr)}"
                            )
                        }
                        val count = runCatching {
                            JSONObject(bodyStr).optJSONArray("models")?.length() ?: 0
                        }.getOrDefault(0)
                        LlmKeyValidationResult.Valid(
                            providerLabel = provider.displayName,
                            modelLabel = "${provider.displayName} · $cleanModel",
                            detailMessage = "Ключ активен · Доступно моделей: $count · Выбрана $cleanModel"
                        )
                    }
                }
                LlmProvider.OPENAI, LlmProvider.OPENAI_COMPATIBLE -> {
                    val modelsReq = Request.Builder()
                        .url("${cleanUrl}models")
                        .addHeader("Authorization", "Bearer $cleanKey")
                        .get()
                        .build()
                    okHttpClient.newCall(modelsReq).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (resp.isSuccessful) {
                            val count = runCatching {
                                JSONObject(bodyStr).optJSONArray("data")?.length() ?: 0
                            }.getOrDefault(0)
                            return@withContext LlmKeyValidationResult.Valid(
                                providerLabel = provider.displayName,
                                modelLabel = "${provider.displayName} · $cleanModel",
                                detailMessage = "Ключ активен · Моделей в API: $count · Модель: $cleanModel"
                            )
                        }
                        if (resp.code == 401 || resp.code == 403) {
                            return@withContext LlmKeyValidationResult.Invalid(
                                "Неверный API-ключ (${resp.code}): ${extractApiError(bodyStr)}"
                            )
                        }
                    }

                    // Fallback lightweight chat ping if provider restricts GET /models
                    val pingPayload = JSONObject().apply {
                        put("model", cleanModel)
                        put("max_tokens", 8)
                        put(
                            "messages",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("role", "user")
                                    put("content", "Reply OK")
                                }
                            )
                        )
                    }.toString()

                    val pingReq = Request.Builder()
                        .url("${cleanUrl}chat/completions")
                        .addHeader("Authorization", "Bearer $cleanKey")
                        .post(pingPayload.toRequestBody(jsonMediaType))
                        .build()

                    okHttpClient.newCall(pingReq).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            LlmKeyValidationResult.Invalid(
                                "Ошибка проверки ключа (${resp.code}): ${extractApiError(bodyStr)}"
                            )
                        } else {
                            val returnedModel = runCatching {
                                JSONObject(bodyStr).optString("model").ifBlank { cleanModel }
                            }.getOrDefault(cleanModel)
                            LlmKeyValidationResult.Valid(
                                providerLabel = provider.displayName,
                                modelLabel = "${provider.displayName} · $returnedModel",
                                detailMessage = "Ключ работает · Подтверждена модель $returnedModel"
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            LlmKeyValidationResult.Invalid(
                "Сетевая ошибка при проверке ключа: ${e.localizedMessage ?: "нет подключения"}"
            )
        }
    }

    suspend fun checkTopicKnowledge(
        topic: TopicEntity,
        gaps: List<KnowledgeGapEntity>,
        customFocus: String = ""
    ): LlmOperationOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        if (!settings.isLlmConfigured) {
            return@withContext LlmOperationOutcome(
                succeeded = false,
                message = "Сначала добавьте и проверьте API-ключ LLM в разделе «Сервисы»"
            )
        }

        val systemPrompt = """
            Ты строгий, лаконичный преподаватель. Проверь понимание темы пользователем.
            Отвечай строго на русском языке, кратко и структурированно в следующем формате:
            Оценка понимания: X/10

            Что понято верно:
            • ...
            • ...

            Пробелы и неточности:
            • ...
            • ...

            Контрольный вопрос:
            ...
        """.trimIndent()

        val gapsSummary = if (gaps.isEmpty()) {
            "Непонятых вопросов не указано."
        } else {
            gaps.take(6).joinToString("\n") { g ->
                "- ${g.question} (статус: ${if (g.isResolved) "закрыт" else "открыт"}; объяснение: ${g.explanation.take(220)})"
            }
        }

        val userPrompt = buildString {
            appendLine("Тема: ${topic.title}")
            appendLine("Категория: ${topic.type.displayName} | Сложность: ${topic.difficulty}/5")
            val learnedPlain = NoteBlockCodec.toPlainText(topic.whatLearned)
            val understoodPlain = NoteBlockCodec.toPlainText(topic.whatUnderstood)
            val thoughtsPlain = NoteBlockCodec.toPlainText(topic.thoughts)
            if (learnedPlain.isNotBlank()) {
                appendLine("\nЧто выучил:\n${learnedPlain.take(1500)}")
            }
            if (understoodPlain.isNotBlank()) {
                appendLine("\nЧто понял своими словами:\n${understoodPlain.take(1500)}")
            }
            if (thoughtsPlain.isNotBlank()) {
                appendLine("\nМои мысли:\n${thoughtsPlain.take(800)}")
            }
            appendLine("\nВопросы и пробелы:\n$gapsSummary")
            if (customFocus.isNotBlank()) {
                appendLine("\nДополнительный акцент проверки от пользователя:\n${customFocus.take(500)}")
            }
        }

        return@withContext try {
            val result = callTextLlm(settings, systemPrompt, userPrompt)
            val now = System.currentTimeMillis()
            val artifactId = dao.insertAiArtifact(
                TopicAiArtifactEntity(
                    topicId = topic.id,
                    kind = AiArtifactKind.KNOWLEDGE_CHECK,
                    title = if (customFocus.isNotBlank()) {
                        "Проверка: ${customFocus.take(45)}"
                    } else {
                        "Проверка понимания темы"
                    },
                    promptOrInput = customFocus,
                    content = result.text.trim(),
                    modelName = result.resolvedModelName,
                    createdAt = now,
                    updatedAt = now
                )
            )
            LlmOperationOutcome(
                succeeded = true,
                message = "Проверка выполнена (${result.resolvedModelName})",
                artifactId = artifactId
            )
        } catch (e: Exception) {
            LlmOperationOutcome(
                succeeded = false,
                message = "Ошибка LLM API: ${e.localizedMessage ?: "не удалось получить ответ"}"
            )
        }
    }

    suspend fun generateOrRefineDiagram(
        topic: TopicEntity,
        userInstruction: String,
        existingArtifact: TopicAiArtifactEntity? = null
    ): LlmOperationOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        if (!settings.isLlmConfigured) {
            return@withContext LlmOperationOutcome(
                succeeded = false,
                message = "Сначала добавьте и проверьте API-ключ LLM в разделе «Сервисы»"
            )
        }

        val systemPrompt = """
            Ты архитектор учебных диаграмм. Верни ТОЛЬКО валидный JSON без пояснений и без markdown-обёрток:
            {
              "title": "Короткий заголовок диаграммы",
              "layout": "FLOW",
              "nodes": [
                {"id": "n1", "label": "Короткий узел", "detail": "Пояснение 1 фраза", "colorTag": "cyan"}
              ],
              "edges": [
                {"fromId": "n1", "toId": "n2", "label": "связь"}
              ]
            }
            Правила: 5-9 узлов, короткие русские подписи (до 28 символов), colorTag из набора: cyan, indigo, emerald, amber, violet, coral. layout: FLOW, MINDMAP или HIERARCHY.
        """.trimIndent()

        val userPrompt = buildString {
            appendLine("Тема: ${topic.title} (${topic.type.displayName})")
            val learnedPlain = NoteBlockCodec.toPlainText(topic.whatLearned)
            val understoodPlain = NoteBlockCodec.toPlainText(topic.whatUnderstood)
            if (learnedPlain.isNotBlank()) appendLine("Что выучил: ${learnedPlain.take(900)}")
            if (understoodPlain.isNotBlank()) appendLine("Что понял: ${understoodPlain.take(900)}")
            if (existingArtifact != null) {
                appendLine("\nТекущий JSON диаграммы:\n${existingArtifact.content}")
                appendLine("\nПравки от пользователя (переделай диаграмму по этим замечаниям):\n$userInstruction")
            } else if (userInstruction.isNotBlank()) {
                appendLine("\nПожелания к диаграмме: $userInstruction")
            } else {
                appendLine("\nПострой наглядную концептуальную диаграмму ключевых понятий и связей этой темы.")
            }
        }

        return@withContext try {
            val result = callTextLlm(settings, systemPrompt, userPrompt)
            val parsed = DiagramSpec.fromJsonString(result.text, fallbackTitle = topic.title)
                ?: return@withContext LlmOperationOutcome(
                    succeeded = false,
                    message = "LLM вернула некорректную структуру диаграммы — попробуйте ещё раз"
                )
            val now = System.currentTimeMillis()
            val savedId = if (existingArtifact != null) {
                dao.updateAiArtifact(
                    existingArtifact.copy(
                        title = parsed.title,
                        promptOrInput = userInstruction,
                        content = parsed.toJsonString(),
                        modelName = result.resolvedModelName,
                        updatedAt = now
                    )
                )
                existingArtifact.id
            } else {
                dao.insertAiArtifact(
                    TopicAiArtifactEntity(
                        topicId = topic.id,
                        kind = AiArtifactKind.DIAGRAM,
                        title = parsed.title,
                        promptOrInput = userInstruction,
                        content = parsed.toJsonString(),
                        modelName = result.resolvedModelName,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            LlmOperationOutcome(
                succeeded = true,
                message = "Диаграмма готова (${result.resolvedModelName})",
                artifactId = savedId
            )
        } catch (e: Exception) {
            LlmOperationOutcome(
                succeeded = false,
                message = "Ошибка генерации диаграммы: ${e.localizedMessage ?: "ошибка API"}"
            )
        }
    }

    suspend fun saveEditedDiagram(
        artifact: TopicAiArtifactEntity,
        updatedSpec: DiagramSpec
    ) = withContext(Dispatchers.IO) {
        dao.updateAiArtifact(
            artifact.copy(
                title = updatedSpec.title,
                content = updatedSpec.toJsonString(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun generateOrRegenerateKnowledgeImage(
        topic: TopicEntity,
        promptInstruction: String,
        existingArtifact: TopicAiArtifactEntity? = null
    ): LlmOperationOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        if (!settings.isLlmConfigured) {
            return@withContext LlmOperationOutcome(
                succeeded = false,
                message = "Сначала добавьте и проверьте API-ключ LLM в разделе «Сервисы»"
            )
        }

        val fullPrompt = buildString {
            append("Clean modern dark-tech educational visual illustration explaining the concept: ")
            append(topic.title)
            append(" (").append(topic.type.displayName).append("). ")
            val understoodPlain = NoteBlockCodec.toPlainText(topic.whatUnderstood)
            if (understoodPlain.isNotBlank()) {
                append("Core idea: ").append(understoodPlain.take(280)).append(". ")
            }
            if (existingArtifact != null && existingArtifact.promptOrInput.isNotBlank()) {
                append("Previous visual prompt: ").append(existingArtifact.promptOrInput.take(240)).append(". ")
            }
            if (promptInstruction.isNotBlank()) {
                append("User request / revision feedback: ").append(promptInstruction.take(360)).append(". ")
            }
            append("Style: crisp geometric infographic diagram on deep dark obsidian background #0B0F17 with luminous cyan #38BDF8, indigo #818CF8, and amber #F59E0B accents, high visual clarity, minimal clean labels.")
        }

        return@withContext try {
            val imgResp = callImageLlm(settings, fullPrompt)
            val file = File(aiImagesDir(), "${UUID.randomUUID()}.png")
            file.writeBytes(imgResp.imageBytes)

            val now = System.currentTimeMillis()
            val savedId = if (existingArtifact != null) {
                deleteLocalAiImage(existingArtifact.content)
                dao.updateAiArtifact(
                    existingArtifact.copy(
                        title = promptInstruction.take(50).ifBlank { "Иллюстрация: ${topic.title}" },
                        promptOrInput = promptInstruction,
                        content = file.absolutePath,
                        modelName = imgResp.resolvedModelName,
                        updatedAt = now
                    )
                )
                existingArtifact.id
            } else {
                dao.insertAiArtifact(
                    TopicAiArtifactEntity(
                        topicId = topic.id,
                        kind = AiArtifactKind.IMAGE,
                        title = promptInstruction.take(50).ifBlank { "Картинка знаний: ${topic.title}" },
                        promptOrInput = promptInstruction,
                        content = file.absolutePath,
                        modelName = imgResp.resolvedModelName,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            LlmOperationOutcome(
                succeeded = true,
                message = "Картинка сгенерирована (${imgResp.resolvedModelName})",
                artifactId = savedId
            )
        } catch (e: Exception) {
            LlmOperationOutcome(
                succeeded = false,
                message = "Ошибка генерации картинки: ${e.localizedMessage ?: "ошибка API"}"
            )
        }
    }

    suspend fun autoBuildKnowledgeGraph(
        topics: List<TopicEntity>,
        existingLinks: List<TopicLinkEntity>
    ): LlmGraphBuildOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        if (!settings.isLlmConfigured) {
            return@withContext LlmGraphBuildOutcome(
                succeeded = false,
                addedLinksCount = 0,
                message = "Подключите LLM в разделе «Сервисы» для автопостроения графа"
            )
        }
        if (topics.size < 2) {
            return@withContext LlmGraphBuildOutcome(
                succeeded = true,
                addedLinksCount = 0,
                message = "Добавьте минимум 2 темы, чтобы LLM построила связи"
            )
        }

        val systemPrompt = """
            Ты архитектор графа знаний. Найди смысловые связи между учебными темами пользователя.
            Верни ТОЛЬКО валидный JSON без markdown и пояснений:
            {
              "links": [
                {"sourceId": 1, "targetId": 2, "relationLabel": "основано на"}
              ]
            }
            Правила:
            - Используй ТОЛЬКО существующие числовые id из списка тем.
            - Не создавай петли (sourceId != targetId) и не дублируй уже существующие связи.
            - Подписи relationLabel короткие на русском (2-3 слова): "основано на", "применяется в", "связано с", "обобщает", "усиливает", "контрастирует с".
            - Предложи до 10 наиболее содержательных новых связей.
        """.trimIndent()

        val topicsBlock = topics.take(30).joinToString("\n") { t ->
            val snippet = NoteBlockCodec.toPlainText(t.whatUnderstood)
                .ifBlank { NoteBlockCodec.toPlainText(t.whatLearned) }
                .take(160)
                .replace("\n", " ")
            "id=${t.id} | «${t.title}» | категория=${t.type.displayName} | сложность=${t.difficulty}/5" +
                if (snippet.isNotBlank()) " | суть: $snippet" else ""
        }
        val existingBlock = if (existingLinks.isEmpty()) {
            "нет"
        } else {
            existingLinks.joinToString(", ") { "${it.sourceTopicId}->${it.targetTopicId} (${it.relationLabel})" }
        }

        val userPrompt = """
            Темы:
            $topicsBlock

            Уже существующие связи:
            $existingBlock
        """.trimIndent()

        return@withContext try {
            val result = callTextLlm(settings, systemPrompt, userPrompt)
            val cleanedJson = extractJsonObjectString(result.text)
                ?: return@withContext LlmGraphBuildOutcome(
                    succeeded = false,
                    addedLinksCount = 0,
                    message = "LLM вернула некорректный формат связей графа"
                )
            val root = JSONObject(cleanedJson)
            val linksArr = root.optJSONArray("links") ?: JSONArray()
            val validIds = topics.map { it.id }.toSet()
            val existingPairs = existingLinks.map {
                minOf(it.sourceTopicId, it.targetTopicId) to maxOf(it.sourceTopicId, it.targetTopicId)
            }.toMutableSet()

            var inserted = 0
            for (i in 0 until linksArr.length()) {
                val obj = linksArr.optJSONObject(i) ?: continue
                val src = obj.optLong("sourceId", -1L)
                val dst = obj.optLong("targetId", -1L)
                val label = obj.optString("relationLabel", "связано с").trim().ifBlank { "связано с" }.take(32)
                if (src !in validIds || dst !in validIds || src == dst) continue
                val pair = minOf(src, dst) to maxOf(src, dst)
                if (pair in existingPairs) continue
                existingPairs.add(pair)
                dao.insertLink(
                    TopicLinkEntity(
                        sourceTopicId = src,
                        targetTopicId = dst,
                        relationLabel = label
                    )
                )
                inserted++
            }
            LlmGraphBuildOutcome(
                succeeded = true,
                addedLinksCount = inserted,
                message = if (inserted > 0) {
                    "LLM добавила связей в граф: $inserted"
                } else {
                    "Граф знаний уже актуален"
                }
            )
        } catch (e: Exception) {
            LlmGraphBuildOutcome(
                succeeded = false,
                addedLinksCount = 0,
                message = "Ошибка автопостроения графа: ${e.localizedMessage ?: "ошибка API"}"
            )
        }
    }

    suspend fun generateLearningSuggestions(
        topics: List<TopicEntity>,
        openGaps: List<GapWithTopic>
    ): LlmSuggestionsOutcome = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        if (!settings.isLlmConfigured) {
            return@withContext LlmSuggestionsOutcome(
                succeeded = false,
                suggestions = null,
                message = "Подключите LLM в разделе «Сервисы»"
            )
        }

        val systemPrompt = """
            Ты наставник по глубокому обучению. Проанализируй темы и пробелы ученика и верни ТОЛЬКО валидный JSON без markdown:
            {
              "suggestedTopics": [
                {
                  "title": "Короткое название новой темы",
                  "type": "ECONOMICS | PSYCHOLOGY | MATH | PROGRAMMING_ALGORITHMS | MACHINE_LEARNING",
                  "difficulty": 3,
                  "reason": "1 короткая фраза, зачем изучить эту тему следующей"
                }
              ],
              "diagnosticQuestions": [
                {
                  "question": "Конкретный вопрос для самопроверки: понимает ли ученик эту идею?",
                  "topicId": 1,
                  "topicTitle": "Название темы",
                  "focusLabel": "Проверка понимания"
                }
              ]
            }
            Правила:
            - Предложи 3 новые темы (не повторяй существующие названия), которые логично расширяют знания ученика.
            - Предложи 4 острых вопроса для самодиагностики (по существующим темам или смежным фундаментальным концепциям), на которые ученик сможет ответить «Понимаю» или «Не понимаю».
            - Если у ученика пока нет тем — предложи 3 сильные базовые темы и 4 фундаментальных вопроса для старта.
            - focusLabel: либо "Проверка понимания", либо "Вероятный пробел".
            - Пиши всё лаконично на русском.
        """.trimIndent()

        val topicsBlock = if (topics.isEmpty()) {
            "Пока нет сохранённых тем."
        } else {
            topics.take(25).joinToString("\n") { t ->
                val learned = NoteBlockCodec.toPlainText(t.whatLearned).take(140).replace("\n", " ")
                val understood = NoteBlockCodec.toPlainText(t.whatUnderstood).take(140).replace("\n", " ")
                "id=${t.id} | «${t.title}» (${t.type.name}, сложность ${t.difficulty}/5)" +
                    (if (learned.isNotBlank()) " | выучил: $learned" else "") +
                    (if (understood.isNotBlank()) " | понял: $understood" else "")
            }
        }
        val gapsBlock = if (openGaps.isEmpty()) {
            "Открытых пробелов нет."
        } else {
            openGaps.take(10).joinToString("\n") { g ->
                "- [${g.topicTitle}] ${g.gap.question.take(120)}"
            }
        }

        val userPrompt = """
            Текущие темы ученика:
            $topicsBlock

            Открытые пробелы:
            $gapsBlock
        """.trimIndent()

        return@withContext try {
            val result = callTextLlm(settings, systemPrompt, userPrompt)
            val cleanedJson = extractJsonObjectString(result.text)
                ?: return@withContext LlmSuggestionsOutcome(
                    succeeded = false,
                    suggestions = null,
                    message = "LLM вернула некорректный формат рекомендаций"
                )
            val root = JSONObject(cleanedJson)
            val topicsArr = root.optJSONArray("suggestedTopics") ?: JSONArray()
            val questionsArr = root.optJSONArray("diagnosticQuestions") ?: JSONArray()
            val validTopicIds = topics.associateBy { it.id }

            val suggestedTopics = buildList {
                for (i in 0 until topicsArr.length()) {
                    val obj = topicsArr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    val rawType = obj.optString("type").trim().uppercase()
                    val parsedType = TopicType.entries.firstOrNull { it.name == rawType }
                        ?: TopicType.PROGRAMMING_ALGORITHMS
                    val diff = obj.optInt("difficulty", 3).coerceIn(1, 5)
                    val reason = obj.optString("reason").trim().ifBlank { "Логичный следующий шаг" }
                    add(
                        SuggestedTopicItem(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            type = parsedType,
                            difficulty = diff,
                            reason = reason
                        )
                    )
                }
            }.take(4)

            val diagnosticQuestions = buildList {
                for (i in 0 until questionsArr.length()) {
                    val obj = questionsArr.optJSONObject(i) ?: continue
                    val q = obj.optString("question").trim()
                    if (q.isBlank()) continue
                    val rawTid = obj.optLong("topicId", -1L)
                    val matchedTopic = validTopicIds[rawTid]
                    val tTitle = matchedTopic?.title ?: obj.optString("topicTitle").trim().ifBlank { "Общее" }
                    val focus = obj.optString("focusLabel").trim().ifBlank { "Проверка понимания" }
                    add(
                        DiagnosticQuestionItem(
                            id = UUID.randomUUID().toString(),
                            question = q,
                            topicId = matchedTopic?.id,
                            topicTitle = tTitle,
                            focusLabel = focus
                        )
                    )
                }
            }.take(5)

            val bundle = LlmLearningSuggestions(
                topics = suggestedTopics,
                questions = diagnosticQuestions,
                generatedAt = System.currentTimeMillis()
            )
            LlmSuggestionsOutcome(
                succeeded = true,
                suggestions = bundle,
                message = "ИИ обновил рекомендации тем и вопросов"
            )
        } catch (e: Exception) {
            LlmSuggestionsOutcome(
                succeeded = false,
                suggestions = null,
                message = "Ошибка ИИ-рекомендаций: ${e.localizedMessage ?: "ошибка API"}"
            )
        }
    }

    private fun extractJsonObjectString(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        return if (start >= 0 && end > start) cleaned.substring(start, end + 1) else null
    }

    suspend fun deleteArtifact(artifact: TopicAiArtifactEntity) = withContext(Dispatchers.IO) {
        if (artifact.kind == AiArtifactKind.IMAGE) {
            deleteLocalAiImage(artifact.content)
        }
        dao.deleteAiArtifactById(artifact.id)
    }

    private fun deleteLocalAiImage(path: String) {
        runCatching {
            val f = File(path)
            if (f.exists() && f.parentFile?.name == "ai_images") {
                f.delete()
            }
        }
    }

    private fun callTextLlm(
        settings: UserSettings,
        systemPrompt: String,
        userPrompt: String
    ): RawLlmTextResponse {
        val baseUrl = normalizeAndValidateBaseUrl(settings.llmBaseUrl)
            ?: error("Некорректный HTTPS Base URL")
        val model = settings.llmTextModel.trim().ifBlank { settings.llmProvider.defaultTextModel }
        val apiKey = settings.llmApiKey.trim()

        return when (settings.llmProvider) {
            LlmProvider.GEMINI -> {
                val payload = JSONObject().apply {
                    put(
                        "systemInstruction",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", systemPrompt))
                        )
                    )
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().apply {
                                put("role", "user")
                                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                            }
                        )
                    )
                    put(
                        "generationConfig",
                        JSONObject().apply {
                            put("temperature", 0.4)
                            put("maxOutputTokens", 1400)
                        }
                    )
                }.toString()

                val req = Request.Builder()
                    .url("${baseUrl}models/${model}:generateContent")
                    .addHeader("x-goog-api-key", apiKey)
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                okHttpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}: ${extractApiError(body)}")
                    }
                    val root = JSONObject(body)
                    val resolvedModel = root.optString("modelVersion").ifBlank { model }
                    val parts = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                    val sb = StringBuilder()
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                            if (t.isNotBlank()) sb.append(t)
                        }
                    }
                    val text = sb.toString().trim()
                    if (text.isBlank()) error("Пустой ответ от модели $resolvedModel")
                    RawLlmTextResponse(
                        text = text,
                        resolvedModelName = "${settings.llmProvider.displayName} · $resolvedModel"
                    )
                }
            }

            LlmProvider.OPENAI, LlmProvider.OPENAI_COMPATIBLE -> {
                val payload = JSONObject().apply {
                    put("model", model)
                    put("temperature", 0.4)
                    put(
                        "messages",
                        JSONArray()
                            .put(JSONObject().put("role", "system").put("content", systemPrompt))
                            .put(JSONObject().put("role", "user").put("content", userPrompt))
                    )
                }.toString()

                val req = Request.Builder()
                    .url("${baseUrl}chat/completions")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                okHttpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}: ${extractApiError(body)}")
                    }
                    val root = JSONObject(body)
                    val resolvedModel = root.optString("model").ifBlank { model }
                    val text = root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                        .trim()
                    if (text.isBlank()) error("Пустой ответ от модели $resolvedModel")
                    RawLlmTextResponse(
                        text = text,
                        resolvedModelName = "${settings.llmProvider.displayName} · $resolvedModel"
                    )
                }
            }
        }
    }

    private fun callImageLlm(
        settings: UserSettings,
        prompt: String
    ): RawLlmImageResponse {
        val baseUrl = normalizeAndValidateBaseUrl(settings.llmBaseUrl)
            ?: error("Некорректный HTTPS Base URL")
        val imageModel = settings.llmImageModel.trim().ifBlank { settings.llmProvider.defaultImageModel }
        val apiKey = settings.llmApiKey.trim()

        return when (settings.llmProvider) {
            LlmProvider.GEMINI -> {
                if (imageModel.startsWith("imagen", ignoreCase = true)) {
                    val payload = JSONObject().apply {
                        put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
                        put("parameters", JSONObject().put("sampleCount", 1))
                    }.toString()
                    val req = Request.Builder()
                        .url("${baseUrl}models/${imageModel}:predict")
                        .addHeader("x-goog-api-key", apiKey)
                        .post(payload.toRequestBody(jsonMediaType))
                        .build()
                    okHttpClient.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractApiError(body)}")
                        val b64 = JSONObject(body).optJSONArray("predictions")
                            ?.optJSONObject(0)
                            ?.optString("bytesBase64Encoded")
                            .orEmpty()
                        if (b64.isBlank()) error("Модель не вернула изображение")
                        RawLlmImageResponse(
                            imageBytes = Base64.decode(b64, Base64.DEFAULT),
                            resolvedModelName = "${settings.llmProvider.displayName} · $imageModel"
                        )
                    }
                } else {
                    val payload = JSONObject().apply {
                        put(
                            "contents",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("role", "user")
                                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                                }
                            )
                        )
                        put(
                            "generationConfig",
                            JSONObject().put(
                                "responseModalities",
                                JSONArray().put("TEXT").put("IMAGE")
                            )
                        )
                    }.toString()

                    val req = Request.Builder()
                        .url("${baseUrl}models/${imageModel}:generateContent")
                        .addHeader("x-goog-api-key", apiKey)
                        .post(payload.toRequestBody(jsonMediaType))
                        .build()

                    okHttpClient.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractApiError(body)}")
                        val root = JSONObject(body)
                        val resolvedModel = root.optString("modelVersion").ifBlank { imageModel }
                        val parts = root.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                        var b64: String? = null
                        if (parts != null) {
                            for (i in 0 until parts.length()) {
                                val inline = parts.optJSONObject(i)?.optJSONObject("inlineData")
                                    ?: parts.optJSONObject(i)?.optJSONObject("inline_data")
                                val data = inline?.optString("data")
                                if (!data.isNullOrBlank()) {
                                    b64 = data
                                    break
                                }
                            }
                        }
                        if (b64.isNullOrBlank()) {
                            error("Модель $resolvedModel не вернула картинку. Проверьте выбранную модель изображений в настройках.")
                        }
                        RawLlmImageResponse(
                            imageBytes = Base64.decode(b64, Base64.DEFAULT),
                            resolvedModelName = "${settings.llmProvider.displayName} · $resolvedModel"
                        )
                    }
                }
            }

            LlmProvider.OPENAI, LlmProvider.OPENAI_COMPATIBLE -> {
                val payload = JSONObject().apply {
                    put("model", imageModel)
                    put("prompt", prompt)
                    put("n", 1)
                    put("size", "1024x1024")
                }.toString()

                val req = Request.Builder()
                    .url("${baseUrl}images/generations")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                okHttpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractApiError(body)}")
                    val first = JSONObject(body).optJSONArray("data")?.optJSONObject(0)
                        ?: error("API не вернуло изображение")
                    val b64 = first.optString("b64_json")
                    val bytes = if (b64.isNotBlank()) {
                        Base64.decode(b64, Base64.DEFAULT)
                    } else {
                        val imgUrl = first.optString("url")
                        val safeUrl = imgUrl.toHttpUrlOrNull()
                        if (safeUrl == null || safeUrl.scheme != "https" || isPrivateHost(safeUrl.host)) {
                            error("Некорректная ссылка на изображение от API")
                        }
                        val dlReq = Request.Builder().url(safeUrl).get().build()
                        okHttpClient.newCall(dlReq).execute().use { dlResp ->
                            if (!dlResp.isSuccessful) error("Не удалось скачать сгенерированное изображение")
                            dlResp.body?.bytes() ?: error("Пустое изображение")
                        }
                    }
                    RawLlmImageResponse(
                        imageBytes = bytes,
                        resolvedModelName = "${settings.llmProvider.displayName} · $imageModel"
                    )
                }
            }
        }
    }

    private fun normalizeAndValidateBaseUrl(raw: String): String? {
        val url = raw.toHttpUrlOrNull() ?: return null
        if (url.scheme != "https") return null
        if (isPrivateHost(url.host)) return null
        val normalized = url.toString()
        return if (normalized.endsWith("/")) normalized else "$normalized/"
    }

    private fun isPrivateHost(host: String): Boolean {
        val lower = host.lowercase()
        if (lower == "localhost" || lower.endsWith(".local")) return true
        val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return false
        return addr.isLoopbackAddress || addr.isAnyLocalAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress
    }

    private fun extractApiError(body: String): String {
        return runCatching {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
                ?: body.take(180)
        }.getOrDefault(body.take(180).ifBlank { "Неизвестная ошибка API" })
    }
}
