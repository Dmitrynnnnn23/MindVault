package com.example.data.repository

import android.net.Uri
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.GapWithTopic
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.MaterialKind
import com.example.data.local.NodeMindDao
import com.example.data.local.NoteBlockCodec
import com.example.data.local.NoteBlockData
import com.example.data.local.NoteBlockRevision
import com.example.data.local.PdfStorageHelper
import com.example.data.local.ReviewActionType
import com.example.data.local.ReviewLogEntity
import com.example.data.local.TelegramSyncLogEntity
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicMaterialEntity
import com.example.data.local.TopicType
import com.example.data.local.TopicWithCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class KnowledgeRepository(
    private val dao: NodeMindDao,
    private val pdfStorageHelper: PdfStorageHelper
) {
    val allTopics: Flow<List<TopicEntity>> = dao.observeAllTopics()
    val allGaps: Flow<List<KnowledgeGapEntity>> = dao.observeAllGaps()
    val allLinks: Flow<List<TopicLinkEntity>> = dao.observeAllLinks()
    val allReviewLogs: Flow<List<ReviewLogEntity>> = dao.observeAllReviewLogs()
    val telegramSyncLogs: Flow<List<TelegramSyncLogEntity>> = dao.observeTelegramSyncLogs()

    val topicsWithCounts: Flow<List<TopicWithCounts>> = combine(
        dao.observeAllTopics(),
        dao.observeAllGaps(),
        dao.observeAllSnippets(),
        dao.observeAllMaterials(),
        dao.observeAllLinks()
    ) { topics, gaps, snippets, materials, links ->
        val gapsByTopic = gaps.groupBy { it.topicId }
        val snippetsByTopic = snippets.groupBy { it.topicId }
        val materialsByTopic = materials.groupBy { it.topicId }
        topics.map { topic ->
            val topicGaps = gapsByTopic[topic.id].orEmpty()
            val linkCount = links.count { it.sourceTopicId == topic.id || it.targetTopicId == topic.id }
            TopicWithCounts(
                topic = topic,
                openGapsCount = topicGaps.count { !it.isResolved },
                resolvedGapsCount = topicGaps.count { it.isResolved },
                snippetsCount = snippetsByTopic[topic.id]?.size ?: 0,
                materialsCount = materialsByTopic[topic.id]?.size ?: 0,
                linksCount = linkCount
            )
        }
    }

    val allGapsWithTopic: Flow<List<GapWithTopic>> = combine(
        dao.observeAllGaps(),
        dao.observeAllTopics()
    ) { gaps, topics ->
        val topicMap = topics.associateBy { it.id }
        gaps.mapNotNull { gap ->
            val topic = topicMap[gap.topicId] ?: return@mapNotNull null
            GapWithTopic(
                gap = gap,
                topicTitle = topic.title,
                topicType = topic.type,
                topicDifficulty = topic.difficulty
            )
        }
    }

    fun observeTopic(topicId: Long): Flow<TopicEntity?> = dao.observeTopic(topicId)
    fun observeGapsForTopic(topicId: Long): Flow<List<KnowledgeGapEntity>> = dao.observeGapsForTopic(topicId)
    fun observeGapById(gapId: Long): Flow<KnowledgeGapEntity?> = dao.observeGapById(gapId)
    fun observeSnippetsForTopic(topicId: Long): Flow<List<CodeSnippetEntity>> = dao.observeSnippetsForTopic(topicId)
    fun observeMaterialsForTopic(topicId: Long): Flow<List<TopicMaterialEntity>> = dao.observeMaterialsForTopic(topicId)
    fun observeLinksForTopic(topicId: Long): Flow<List<TopicLinkEntity>> = dao.observeLinksForTopic(topicId)
    fun observeAiArtifactsForTopic(topicId: Long): Flow<List<com.example.data.local.TopicAiArtifactEntity>> =
        dao.observeAiArtifactsForTopic(topicId)

    suspend fun getTopicById(topicId: Long): TopicEntity? = dao.getTopicById(topicId)
    suspend fun getGapById(gapId: Long): KnowledgeGapEntity? = dao.getGapById(gapId)
    suspend fun getSnippetsForTopic(topicId: Long): List<CodeSnippetEntity> = dao.getSnippetsForTopic(topicId)

    suspend fun createTopic(
        title: String,
        type: TopicType,
        difficulty: Int,
        whatLearned: String,
        whatUnderstood: String,
        thoughts: String,
        categoryId: String = type.name,
        iconKey: String = ""
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertTopic(
            TopicEntity(
                title = title.trim(),
                type = type,
                categoryId = categoryId.ifBlank { type.name },
                iconKey = iconKey.trim(),
                difficulty = difficulty.coerceIn(1, 5),
                whatLearned = whatLearned.trim(),
                whatUnderstood = whatUnderstood.trim(),
                thoughts = thoughts.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateTopic(topic: TopicEntity) {
        dao.updateTopic(topic.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTopic(topicId: Long) {
        dao.deleteTopicById(topicId)
    }

    suspend fun addGap(topicId: Long, question: String): Long {
        val id = dao.insertGap(
            KnowledgeGapEntity(
                topicId = topicId,
                question = question.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
        touchTopic(topicId)
        return id
    }

    suspend fun saveGapExplanationDraft(gapId: Long, explanation: String) {
        val existing = dao.getGapById(gapId) ?: return
        dao.updateGap(existing.copy(explanation = explanation))
        touchTopic(existing.topicId)
    }

    suspend fun markGapReviewed(gapId: Long) {
        val existing = dao.getGapById(gapId) ?: return
        val now = System.currentTimeMillis()
        dao.updateGap(
            existing.copy(
                reviewedCount = existing.reviewedCount + 1,
                lastReviewedAt = now
            )
        )
        dao.insertReviewLog(
            ReviewLogEntity(
                gapId = gapId,
                topicId = existing.topicId,
                actionType = ReviewActionType.REVIEWED,
                timestamp = now
            )
        )
    }

    suspend fun resolveGap(gapId: Long, explanation: String): KnowledgeGapEntity? {
        val existing = dao.getGapById(gapId) ?: return null
        val now = System.currentTimeMillis()
        val cleanExplanation = explanation.trim()
        val updated = existing.copy(
            explanation = cleanExplanation,
            isResolved = true,
            reviewedCount = existing.reviewedCount + 1,
            lastReviewedAt = now,
            resolvedAt = now
        )
        dao.updateGap(updated)
        dao.insertReviewLog(
            ReviewLogEntity(
                gapId = gapId,
                topicId = existing.topicId,
                actionType = ReviewActionType.RESOLVED,
                timestamp = now
            )
        )
        val topic = dao.getTopicById(existing.topicId)
        if (topic != null) {
            val questionHeader = "• ${existing.question.trim()}"
            val formattedAnswer = cleanExplanation
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n") { line ->
                    if (line.startsWith("– ") || line.startsWith("- ") || line.startsWith("• ")) {
                        "  $line"
                    } else {
                        "  – $line"
                    }
                }
            val blockText = if (formattedAnswer.isNotEmpty()) {
                "$questionHeader\n$formattedAnswer"
            } else {
                questionHeader
            }

            val blocks = NoteBlockCodec.decodeRich(topic.whatUnderstood).toMutableList()
            val existingIdx = blocks.indexOfFirst { block ->
                block.text.lineSequence().firstOrNull()?.trim() == questionHeader
            }
            if (existingIdx >= 0) {
                val prev = blocks[existingIdx]
                val updatedRevs = if (prev.text.trim() != blockText.trim()) {
                    listOf(
                        NoteBlockRevision(
                            label = "Закрытый вопрос",
                            text = blockText,
                            dateMillis = now,
                            savedAt = now
                        )
                    ) + prev.revisions
                } else {
                    prev.revisions
                }
                blocks[existingIdx] = prev.copy(
                    text = blockText,
                    dateMillis = now,
                    revisions = updatedRevs
                )
            } else {
                blocks.add(
                    NoteBlockData(
                        text = blockText,
                        dateMillis = now,
                        revisions = listOf(
                            NoteBlockRevision(
                                label = "Закрытый вопрос",
                                text = blockText,
                                dateMillis = now,
                                savedAt = now
                            )
                        )
                    )
                )
            }
            val encodedKnowledge = NoteBlockCodec.encodeRich(blocks)
            dao.updateTopic(
                topic.copy(
                    whatUnderstood = encodedKnowledge,
                    updatedAt = now
                )
            )
        } else {
            touchTopic(existing.topicId)
        }
        return updated
    }

    suspend fun reopenGap(gapId: Long) {
        val existing = dao.getGapById(gapId) ?: return
        dao.updateGap(existing.copy(isResolved = false, resolvedAt = null))
        touchTopic(existing.topicId)
    }

    suspend fun markGapPublished(gapId: Long, messageId: Long?) {
        val existing = dao.getGapById(gapId) ?: return
        dao.updateGap(existing.copy(publishedToTelegram = true, telegramMessageId = messageId))
    }

    suspend fun deleteGap(gapId: Long) {
        dao.deleteGapById(gapId)
    }

    suspend fun addCodeSnippet(
        topicId: Long,
        title: String,
        language: String,
        code: String,
        notes: String
    ): Long {
        val id = dao.insertSnippet(
            CodeSnippetEntity(
                topicId = topicId,
                title = title.trim(),
                language = language.trim().ifBlank { "Kotlin" },
                code = code,
                notes = notes.trim()
            )
        )
        touchTopic(topicId)
        return id
    }

    suspend fun updateCodeSnippet(snippet: CodeSnippetEntity) {
        dao.updateSnippet(snippet)
        touchTopic(snippet.topicId)
    }

    suspend fun deleteCodeSnippet(snippetId: Long) {
        dao.deleteSnippetById(snippetId)
    }

    suspend fun addLinkMaterial(
        topicId: Long,
        title: String,
        url: String,
        description: String = ""
    ): Long {
        val id = dao.insertMaterial(
            TopicMaterialEntity(
                topicId = topicId,
                title = title.trim().ifBlank { url.trim() },
                description = description.trim(),
                kind = MaterialKind.LINK,
                uriOrUrl = url.trim()
            )
        )
        touchTopic(topicId)
        return id
    }

    suspend fun importPdfMaterial(
        topicId: Long,
        uri: Uri,
        customTitle: String? = null,
        description: String = ""
    ): Result<Long> {
        return pdfStorageHelper.importPdf(uri).map { imported ->
            val id = dao.insertMaterial(
                TopicMaterialEntity(
                    topicId = topicId,
                    title = customTitle?.takeIf { it.isNotBlank() } ?: imported.displayName,
                    description = description.trim(),
                    kind = MaterialKind.PDF,
                    uriOrUrl = imported.localFilePath,
                    pageCount = imported.pageCount
                )
            )
            touchTopic(topicId)
            id
        }
    }

    suspend fun deleteMaterial(materialId: Long) {
        val existing = dao.getMaterialById(materialId)
        if (existing?.kind == MaterialKind.PDF) {
            pdfStorageHelper.deleteLocalPdf(existing.uriOrUrl)
        }
        dao.deleteMaterialById(materialId)
    }

    suspend fun addTopicLink(sourceTopicId: Long, targetTopicId: Long, relationLabel: String): Long? {
        if (sourceTopicId == targetTopicId) return null
        val id = dao.insertLink(
            TopicLinkEntity(
                sourceTopicId = sourceTopicId,
                targetTopicId = targetTopicId,
                relationLabel = relationLabel.trim().ifBlank { "связано с" }
            )
        )
        touchTopic(sourceTopicId)
        return id
    }

    suspend fun deleteTopicLink(linkId: Long) {
        dao.deleteLinkById(linkId)
    }

    suspend fun recordPushReminder(gap: KnowledgeGapEntity) {
        val now = System.currentTimeMillis()
        dao.updateGap(gap.copy(remindedCount = gap.remindedCount + 1))
        dao.insertReviewLog(
            ReviewLogEntity(
                gapId = gap.id,
                topicId = gap.topicId,
                actionType = ReviewActionType.PUSH_REMINDED,
                timestamp = now
            )
        )
    }

    suspend fun getNextGapForReminder(): KnowledgeGapEntity? = dao.getNextGapForReminder()
    suspend fun getOpenGapsCount(): Int = dao.getOpenGapsCount()

    private suspend fun touchTopic(topicId: Long) {
        val topic = dao.getTopicById(topicId) ?: return
        dao.updateTopic(topic.copy(updatedAt = System.currentTimeMillis()))
    }
}
