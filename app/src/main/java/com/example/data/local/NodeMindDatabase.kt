package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TopicEntity::class,
        KnowledgeGapEntity::class,
        CodeSnippetEntity::class,
        TopicMaterialEntity::class,
        TopicLinkEntity::class,
        ReviewLogEntity::class,
        TelegramSyncLogEntity::class,
        TopicAiArtifactEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(NodeMindConverters::class)
abstract class NodeMindDatabase : RoomDatabase() {
    abstract fun nodeMindDao(): NodeMindDao

    companion object {
        @Volatile
        private var INSTANCE: NodeMindDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE topic_materials ADD COLUMN description TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE topic_materials ADD COLUMN driveFileId TEXT")
                db.execSQL("ALTER TABLE topic_materials ADD COLUMN driveSyncedAt INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS topic_ai_artifacts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        topicId INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        promptOrInput TEXT NOT NULL DEFAULT '',
                        content TEXT NOT NULL,
                        modelName TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(topicId) REFERENCES topics(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_topic_ai_artifacts_topicId ON topic_ai_artifacts(topicId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_topic_ai_artifacts_kind ON topic_ai_artifacts(kind)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE topics ADD COLUMN categoryId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE topics ADD COLUMN iconKey TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): NodeMindDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NodeMindDatabase::class.java,
                    "nodemind_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
