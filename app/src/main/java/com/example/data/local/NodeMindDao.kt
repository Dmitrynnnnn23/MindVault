package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NodeMindDao {

    // Topics
    @Query("SELECT * FROM topics ORDER BY updatedAt DESC")
    fun observeAllTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics WHERE id = :topicId")
    fun observeTopic(topicId: Long): Flow<TopicEntity?>

    @Query("SELECT * FROM topics ORDER BY updatedAt DESC")
    suspend fun getAllTopicsOnce(): List<TopicEntity>

    @Query("SELECT * FROM topics WHERE id = :topicId")
    suspend fun getTopicById(topicId: Long): TopicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: TopicEntity): Long

    @Update
    suspend fun updateTopic(topic: TopicEntity)

    @Query("DELETE FROM topics WHERE id = :topicId")
    suspend fun deleteTopicById(topicId: Long)

    // Knowledge Gaps
    @Query("SELECT * FROM knowledge_gaps ORDER BY isResolved ASC, createdAt DESC")
    fun observeAllGaps(): Flow<List<KnowledgeGapEntity>>

    @Query("SELECT * FROM knowledge_gaps ORDER BY isResolved ASC, createdAt DESC")
    suspend fun getAllGapsOnce(): List<KnowledgeGapEntity>

    @Query("SELECT * FROM knowledge_gaps WHERE topicId = :topicId ORDER BY isResolved ASC, createdAt DESC")
    fun observeGapsForTopic(topicId: Long): Flow<List<KnowledgeGapEntity>>

    @Query("SELECT * FROM knowledge_gaps WHERE id = :gapId")
    fun observeGapById(gapId: Long): Flow<KnowledgeGapEntity?>

    @Query("SELECT * FROM knowledge_gaps WHERE id = :gapId")
    suspend fun getGapById(gapId: Long): KnowledgeGapEntity?

    @Query(
        """
        SELECT kg.* FROM knowledge_gaps kg
        INNER JOIN topics t ON t.id = kg.topicId
        WHERE kg.isResolved = 0
        ORDER BY COALESCE(kg.lastReviewedAt, 0) ASC, t.difficulty DESC, kg.createdAt ASC
        LIMIT 1
        """
    )
    suspend fun getNextGapForReminder(): KnowledgeGapEntity?

    @Query("SELECT COUNT(*) FROM knowledge_gaps WHERE isResolved = 0")
    suspend fun getOpenGapsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGap(gap: KnowledgeGapEntity): Long

    @Update
    suspend fun updateGap(gap: KnowledgeGapEntity)

    @Query("DELETE FROM knowledge_gaps WHERE id = :gapId")
    suspend fun deleteGapById(gapId: Long)

    // Code Snippets
    @Query("SELECT * FROM code_snippets ORDER BY createdAt DESC")
    fun observeAllSnippets(): Flow<List<CodeSnippetEntity>>

    @Query("SELECT * FROM code_snippets ORDER BY createdAt DESC")
    suspend fun getAllSnippetsOnce(): List<CodeSnippetEntity>

    @Query("SELECT * FROM code_snippets WHERE topicId = :topicId ORDER BY createdAt DESC")
    fun observeSnippetsForTopic(topicId: Long): Flow<List<CodeSnippetEntity>>

    @Query("SELECT * FROM code_snippets WHERE topicId = :topicId ORDER BY createdAt DESC")
    suspend fun getSnippetsForTopic(topicId: Long): List<CodeSnippetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: CodeSnippetEntity): Long

    @Update
    suspend fun updateSnippet(snippet: CodeSnippetEntity)

    @Query("DELETE FROM code_snippets WHERE id = :snippetId")
    suspend fun deleteSnippetById(snippetId: Long)

    // Materials & PDFs
    @Query("SELECT * FROM topic_materials ORDER BY createdAt DESC")
    fun observeAllMaterials(): Flow<List<TopicMaterialEntity>>

    @Query("SELECT * FROM topic_materials WHERE topicId = :topicId ORDER BY createdAt DESC")
    fun observeMaterialsForTopic(topicId: Long): Flow<List<TopicMaterialEntity>>

    @Query("SELECT * FROM topic_materials ORDER BY createdAt DESC")
    suspend fun getAllMaterialsOnce(): List<TopicMaterialEntity>

    @Query("SELECT * FROM topic_materials WHERE topicId = :topicId ORDER BY createdAt DESC")
    suspend fun getMaterialsForTopicOnce(topicId: Long): List<TopicMaterialEntity>

    @Query("SELECT * FROM topic_materials WHERE driveFileId = :driveFileId LIMIT 1")
    suspend fun getMaterialByDriveId(driveFileId: String): TopicMaterialEntity?

    @Query("SELECT * FROM topic_materials WHERE id = :materialId")
    suspend fun getMaterialById(materialId: Long): TopicMaterialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterial(material: TopicMaterialEntity): Long

    @Update
    suspend fun updateMaterial(material: TopicMaterialEntity)

    @Query("DELETE FROM topic_materials WHERE id = :materialId")
    suspend fun deleteMaterialById(materialId: Long)

    // AI Artifacts (Knowledge checks, Diagrams, Knowledge images)
    @Query("SELECT * FROM topic_ai_artifacts WHERE topicId = :topicId ORDER BY updatedAt DESC")
    fun observeAiArtifactsForTopic(topicId: Long): Flow<List<TopicAiArtifactEntity>>

    @Query("SELECT * FROM topic_ai_artifacts WHERE id = :artifactId")
    suspend fun getAiArtifactById(artifactId: Long): TopicAiArtifactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiArtifact(artifact: TopicAiArtifactEntity): Long

    @Update
    suspend fun updateAiArtifact(artifact: TopicAiArtifactEntity)

    @Query("DELETE FROM topic_ai_artifacts WHERE id = :artifactId")
    suspend fun deleteAiArtifactById(artifactId: Long)

    // Topic Links (Knowledge Graph)
    @Query("SELECT * FROM topic_links ORDER BY createdAt DESC")
    fun observeAllLinks(): Flow<List<TopicLinkEntity>>

    @Query("SELECT * FROM topic_links ORDER BY createdAt DESC")
    suspend fun getAllLinksOnce(): List<TopicLinkEntity>

    @Query("SELECT * FROM topic_links WHERE sourceTopicId = :topicId OR targetTopicId = :topicId ORDER BY createdAt DESC")
    fun observeLinksForTopic(topicId: Long): Flow<List<TopicLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: TopicLinkEntity): Long

    @Query("DELETE FROM topic_links WHERE id = :linkId")
    suspend fun deleteLinkById(linkId: Long)

    // Review Logs
    @Query("SELECT * FROM review_logs ORDER BY timestamp DESC")
    fun observeAllReviewLogs(): Flow<List<ReviewLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewLog(log: ReviewLogEntity): Long

    // Telegram Sync Logs
    @Query("SELECT * FROM telegram_sync_logs ORDER BY createdAt DESC")
    fun observeTelegramSyncLogs(): Flow<List<TelegramSyncLogEntity>>

    @Query("SELECT * FROM telegram_sync_logs WHERE status != 'SENT' ORDER BY createdAt ASC")
    suspend fun getUnsentTelegramLogs(): List<TelegramSyncLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTelegramSyncLog(log: TelegramSyncLogEntity): Long

    @Update
    suspend fun updateTelegramSyncLog(log: TelegramSyncLogEntity)

    @Delete
    suspend fun deleteTelegramSyncLog(log: TelegramSyncLogEntity)
}
