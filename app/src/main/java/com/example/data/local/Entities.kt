package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TopicType(
    val displayName: String,
    val tag: String,
    val isProgrammingType: Boolean
) {
    ECONOMICS("Экономика", "экономика", false),
    PSYCHOLOGY("Психология", "психология", false),
    MATH("Математика", "математика", false),
    PROGRAMMING_ALGORITHMS("Программирование и Алгоритмы", "программирование_алгоритмы", true),
    MACHINE_LEARNING("Машинное обучение", "машинное_обучение", true);

    companion object {
        fun fromName(value: String): TopicType =
            entries.firstOrNull { it.name == value } ?: when (value) {
                "PROGRAMMING", "ALGORITHMS", "ARCHITECTURE" -> PROGRAMMING_ALGORITHMS
                else -> ECONOMICS
            }
    }
}

enum class MaterialKind {
    PDF,
    LINK;

    companion object {
        fun fromName(value: String): MaterialKind =
            entries.firstOrNull { it.name == value } ?: LINK
    }
}

enum class ReviewActionType {
    REVIEWED,
    RESOLVED,
    PUSH_REMINDED;

    companion object {
        fun fromName(value: String): ReviewActionType =
            entries.firstOrNull { it.name == value } ?: REVIEWED
    }
}

enum class SyncStatus(val displayName: String) {
    PENDING("В очереди"),
    SENT("Опубликовано"),
    FAILED("Ошибка");

    companion object {
        fun fromName(value: String): SyncStatus =
            entries.firstOrNull { it.name == value } ?: PENDING
    }
}

enum class AiArtifactKind(val displayName: String) {
    KNOWLEDGE_CHECK("Проверка знаний"),
    DIAGRAM("Диаграмма"),
    IMAGE("Картинка знаний");

    companion object {
        fun fromName(value: String): AiArtifactKind =
            entries.firstOrNull { it.name == value } ?: KNOWLEDGE_CHECK
    }
}

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val type: TopicType = TopicType.PROGRAMMING_ALGORITHMS,
    val difficulty: Int = 3, // 1..5
    val whatLearned: String = "",
    val whatUnderstood: String = "",
    val thoughts: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "knowledge_gaps",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("topicId"), Index("isResolved")]
)
data class KnowledgeGapEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long,
    val question: String,
    val explanation: String = "",
    val isResolved: Boolean = false,
    val remindedCount: Int = 0,
    val reviewedCount: Int = 0,
    val lastReviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
    val publishedToTelegram: Boolean = false,
    val telegramMessageId: Long? = null
)

@Entity(
    tableName = "code_snippets",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("topicId")]
)
data class CodeSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long,
    val title: String,
    val language: String = "Kotlin",
    val code: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "topic_materials",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("topicId")]
)
data class TopicMaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long,
    val title: String,
    val description: String = "",
    val kind: MaterialKind = MaterialKind.LINK,
    val uriOrUrl: String,
    val pageCount: Int = 0,
    val driveFileId: String? = null,
    val driveSyncedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "topic_ai_artifacts",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("topicId"), Index("kind")]
)
data class TopicAiArtifactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long,
    val kind: AiArtifactKind,
    val title: String,
    val promptOrInput: String = "",
    val content: String,
    val modelName: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "topic_links",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceTopicId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetTopicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sourceTopicId"), Index("targetTopicId")]
)
data class TopicLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceTopicId: Long,
    val targetTopicId: Long,
    val relationLabel: String = "связано с",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "review_logs",
    indices = [Index("gapId"), Index("topicId"), Index("timestamp")]
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gapId: Long?,
    val topicId: Long,
    val actionType: ReviewActionType,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "telegram_sync_logs",
    indices = [Index("status"), Index("createdAt")]
)
data class TelegramSyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val topicId: Long?,
    val gapId: Long?,
    val title: String,
    val formattedPayload: String,
    val status: SyncStatus = SyncStatus.PENDING,
    val errorMessage: String? = null,
    val telegramMessageId: Long? = null,
    val sentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class TopicWithCounts(
    val topic: TopicEntity,
    val openGapsCount: Int,
    val resolvedGapsCount: Int,
    val snippetsCount: Int,
    val materialsCount: Int,
    val linksCount: Int
)

data class GapWithTopic(
    val gap: KnowledgeGapEntity,
    val topicTitle: String,
    val topicType: TopicType,
    val topicDifficulty: Int
)

class NodeMindConverters {
    @TypeConverter
    fun fromTopicType(value: TopicType): String = value.name

    @TypeConverter
    fun toTopicType(value: String): TopicType = TopicType.fromName(value)

    @TypeConverter
    fun fromMaterialKind(value: MaterialKind): String = value.name

    @TypeConverter
    fun toMaterialKind(value: String): MaterialKind = MaterialKind.fromName(value)

    @TypeConverter
    fun fromReviewActionType(value: ReviewActionType): String = value.name

    @TypeConverter
    fun toReviewActionType(value: String): ReviewActionType = ReviewActionType.fromName(value)

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.fromName(value)

    @TypeConverter
    fun fromAiArtifactKind(value: AiArtifactKind): String = value.name

    @TypeConverter
    fun toAiArtifactKind(value: String): AiArtifactKind = AiArtifactKind.fromName(value)
}
