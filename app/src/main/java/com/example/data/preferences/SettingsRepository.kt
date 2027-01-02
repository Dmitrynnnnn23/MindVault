package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nodemind_settings")

enum class LlmProvider(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultTextModel: String,
    val defaultImageModel: String
) {
    GEMINI(
        displayName = "Google Gemini API",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/",
        defaultTextModel = "gemini-2.5-flash",
        defaultImageModel = "gemini-2.5-flash-image"
    ),
    OPENAI(
        displayName = "OpenAI API",
        defaultBaseUrl = "https://api.openai.com/v1/",
        defaultTextModel = "gpt-4o-mini",
        defaultImageModel = "gpt-image-1"
    ),
    OPENAI_COMPATIBLE(
        displayName = "OpenAI-совместимый API",
        defaultBaseUrl = "https://openrouter.ai/api/v1/",
        defaultTextModel = "openai/gpt-4o-mini",
        defaultImageModel = "openai/gpt-image-1"
    );

    companion object {
        fun fromName(value: String?): LlmProvider =
            entries.firstOrNull { it.name == value } ?: GEMINI
    }
}

data class YoutubeMusicTrack(
    val id: String,
    val title: String,
    val url: String,
    val videoId: String
)

data class StudyCategory(
    val id: String,
    val name: String,
    val iconKey: String,
    val isProgramming: Boolean = false
)

fun defaultStudyCategories(): List<StudyCategory> = listOf(
    StudyCategory(
        id = "ECONOMICS",
        name = "Экономика",
        iconKey = "show_chart",
        isProgramming = false
    ),
    StudyCategory(
        id = "PSYCHOLOGY",
        name = "Психология",
        iconKey = "psychology",
        isProgramming = false
    ),
    StudyCategory(
        id = "MATH",
        name = "Математика",
        iconKey = "calculate",
        isProgramming = false
    ),
    StudyCategory(
        id = "PROGRAMMING_ALGORITHMS",
        name = "Алгоритмы",
        iconKey = "code",
        isProgramming = true
    ),
    StudyCategory(
        id = "MACHINE_LEARNING",
        name = "ML",
        iconKey = "hub",
        isProgramming = true
    )
)

data class UserSettings(
    val botToken: String = "",
    val channelId: String = "",
    val autoPublishDefault: Boolean = true,
    val includeTopicTags: Boolean = true,
    val includeCodeSnippetInPost: Boolean = true,
    val remindersEnabled: Boolean = true,
    val remindersPerDay: Int = 4,
    val quietHoursStart: Int = 22,
    val quietHoursEnd: Int = 9,
    val minExplanationLength: Int = 80,
    val llmProvider: LlmProvider = LlmProvider.GEMINI,
    val llmApiKey: String = "",
    val llmBaseUrl: String = LlmProvider.GEMINI.defaultBaseUrl,
    val llmTextModel: String = LlmProvider.GEMINI.defaultTextModel,
    val llmImageModel: String = LlmProvider.GEMINI.defaultImageModel,
    val llmKeyVerified: Boolean = false,
    val llmVerifiedLabel: String = "",
    val driveConnected: Boolean = false,
    val driveLastSyncedAt: Long = 0L,
    val stoicMusicEnabled: Boolean = true,
    val activeMusicTrackId: String = AMBIENT_TRACK_ID,
    val youtubeTracks: List<YoutubeMusicTrack> = emptyList(),
    val studyCategories: List<StudyCategory> = defaultStudyCategories()
) {
    val isTelegramConfigured: Boolean
        get() = botToken.isNotBlank() && channelId.isNotBlank()

    val isLlmConfigured: Boolean
        get() = llmApiKey.isNotBlank() && llmTextModel.isNotBlank()

    companion object {
        const val AMBIENT_TRACK_ID = "ambient"
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BOT_TOKEN = stringPreferencesKey("telegram_bot_token")
        val CHANNEL_ID = stringPreferencesKey("telegram_channel_id")
        val AUTO_PUBLISH_DEFAULT = booleanPreferencesKey("auto_publish_default")
        val INCLUDE_TOPIC_TAGS = booleanPreferencesKey("include_topic_tags")
        val INCLUDE_CODE_IN_POST = booleanPreferencesKey("include_code_in_post")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDERS_PER_DAY = intPreferencesKey("reminders_per_day")
        val QUIET_HOURS_START = intPreferencesKey("quiet_hours_start")
        val QUIET_HOURS_END = intPreferencesKey("quiet_hours_end")
        val MIN_EXPLANATION_LENGTH = intPreferencesKey("min_explanation_length")

        val LLM_PROVIDER = stringPreferencesKey("llm_provider")
        val LLM_API_KEY = stringPreferencesKey("llm_api_key")
        val LLM_BASE_URL = stringPreferencesKey("llm_base_url")
        val LLM_TEXT_MODEL = stringPreferencesKey("llm_text_model")
        val LLM_IMAGE_MODEL = stringPreferencesKey("llm_image_model")
        val LLM_KEY_VERIFIED = booleanPreferencesKey("llm_key_verified")
        val LLM_VERIFIED_LABEL = stringPreferencesKey("llm_verified_label")

        val DRIVE_CONNECTED = booleanPreferencesKey("drive_connected")
        val DRIVE_LAST_SYNCED_AT = longPreferencesKey("drive_last_synced_at")

        val STOIC_MUSIC_ENABLED = booleanPreferencesKey("stoic_music_enabled")
        val ACTIVE_MUSIC_TRACK_ID = stringPreferencesKey("active_music_track_id")
        val YOUTUBE_TRACKS_JSON = stringPreferencesKey("youtube_tracks_json")
        val STUDY_CATEGORIES_JSON = stringPreferencesKey("study_categories_json")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val provider = LlmProvider.fromName(prefs[Keys.LLM_PROVIDER])
        val tracks = decodeYoutubeTracks(prefs[Keys.YOUTUBE_TRACKS_JSON].orEmpty())
        val rawCategories = prefs[Keys.STUDY_CATEGORIES_JSON]
        val categories = if (rawCategories == null) {
            defaultStudyCategories()
        } else {
            decodeStudyCategories(rawCategories)
        }
        UserSettings(
            botToken = prefs[Keys.BOT_TOKEN] ?: "",
            channelId = prefs[Keys.CHANNEL_ID] ?: "",
            autoPublishDefault = prefs[Keys.AUTO_PUBLISH_DEFAULT] ?: true,
            includeTopicTags = prefs[Keys.INCLUDE_TOPIC_TAGS] ?: true,
            includeCodeSnippetInPost = prefs[Keys.INCLUDE_CODE_IN_POST] ?: true,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            remindersPerDay = (prefs[Keys.REMINDERS_PER_DAY] ?: 4).coerceIn(2, 8),
            quietHoursStart = (prefs[Keys.QUIET_HOURS_START] ?: 22).coerceIn(0, 23),
            quietHoursEnd = (prefs[Keys.QUIET_HOURS_END] ?: 9).coerceIn(0, 23),
            minExplanationLength = (prefs[Keys.MIN_EXPLANATION_LENGTH] ?: 80).coerceIn(40, 300),
            llmProvider = provider,
            llmApiKey = prefs[Keys.LLM_API_KEY] ?: "",
            llmBaseUrl = prefs[Keys.LLM_BASE_URL]?.ifBlank { provider.defaultBaseUrl } ?: provider.defaultBaseUrl,
            llmTextModel = prefs[Keys.LLM_TEXT_MODEL]?.ifBlank { provider.defaultTextModel } ?: provider.defaultTextModel,
            llmImageModel = prefs[Keys.LLM_IMAGE_MODEL]?.ifBlank { provider.defaultImageModel } ?: provider.defaultImageModel,
            llmKeyVerified = prefs[Keys.LLM_KEY_VERIFIED] ?: false,
            llmVerifiedLabel = prefs[Keys.LLM_VERIFIED_LABEL] ?: "",
            driveConnected = prefs[Keys.DRIVE_CONNECTED] ?: false,
            driveLastSyncedAt = prefs[Keys.DRIVE_LAST_SYNCED_AT] ?: 0L,
            stoicMusicEnabled = prefs[Keys.STOIC_MUSIC_ENABLED] ?: true,
            activeMusicTrackId = prefs[Keys.ACTIVE_MUSIC_TRACK_ID] ?: UserSettings.AMBIENT_TRACK_ID,
            youtubeTracks = tracks,
            studyCategories = categories
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun saveTelegramConfig(
        botToken: String,
        channelId: String,
        autoPublishDefault: Boolean,
        includeTopicTags: Boolean,
        includeCodeSnippetInPost: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BOT_TOKEN] = botToken.trim()
            prefs[Keys.CHANNEL_ID] = channelId.trim()
            prefs[Keys.AUTO_PUBLISH_DEFAULT] = autoPublishDefault
            prefs[Keys.INCLUDE_TOPIC_TAGS] = includeTopicTags
            prefs[Keys.INCLUDE_CODE_IN_POST] = includeCodeSnippetInPost
        }
    }

    suspend fun saveReminderSettings(
        remindersEnabled: Boolean,
        remindersPerDay: Int,
        quietHoursStart: Int,
        quietHoursEnd: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = remindersEnabled
            prefs[Keys.REMINDERS_PER_DAY] = remindersPerDay.coerceIn(2, 8)
            prefs[Keys.QUIET_HOURS_START] = quietHoursStart.coerceIn(0, 23)
            prefs[Keys.QUIET_HOURS_END] = quietHoursEnd.coerceIn(0, 23)
        }
    }

    suspend fun saveMinExplanationLength(length: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MIN_EXPLANATION_LENGTH] = length.coerceIn(40, 300)
        }
    }

    suspend fun saveLlmConfig(
        provider: LlmProvider,
        apiKey: String,
        baseUrl: String,
        textModel: String,
        imageModel: String,
        verified: Boolean,
        verifiedLabel: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LLM_PROVIDER] = provider.name
            prefs[Keys.LLM_API_KEY] = apiKey.trim()
            prefs[Keys.LLM_BASE_URL] = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
            prefs[Keys.LLM_TEXT_MODEL] = textModel.trim().ifBlank { provider.defaultTextModel }
            prefs[Keys.LLM_IMAGE_MODEL] = imageModel.trim().ifBlank { provider.defaultImageModel }
            prefs[Keys.LLM_KEY_VERIFIED] = verified
            prefs[Keys.LLM_VERIFIED_LABEL] = verifiedLabel
        }
    }

    suspend fun saveDriveSyncState(connected: Boolean, syncedAt: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = connected
            if (syncedAt > 0L) {
                prefs[Keys.DRIVE_LAST_SYNCED_AT] = syncedAt
            }
        }
    }

    suspend fun setStoicMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STOIC_MUSIC_ENABLED] = enabled
        }
    }

    suspend fun setActiveMusicTrackId(trackId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MUSIC_TRACK_ID] = trackId
        }
    }

    suspend fun addYoutubeTrack(title: String, url: String, videoId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeYoutubeTracks(prefs[Keys.YOUTUBE_TRACKS_JSON].orEmpty())
            val newTrack = YoutubeMusicTrack(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                url = url.trim(),
                videoId = videoId.trim()
            )
            prefs[Keys.YOUTUBE_TRACKS_JSON] = encodeYoutubeTracks(current + newTrack)
            prefs[Keys.ACTIVE_MUSIC_TRACK_ID] = newTrack.id
            prefs[Keys.STOIC_MUSIC_ENABLED] = true
        }
    }

    suspend fun removeYoutubeTrack(trackId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeYoutubeTracks(prefs[Keys.YOUTUBE_TRACKS_JSON].orEmpty())
            val updated = current.filterNot { it.id == trackId }
            prefs[Keys.YOUTUBE_TRACKS_JSON] = encodeYoutubeTracks(updated)
            if (prefs[Keys.ACTIVE_MUSIC_TRACK_ID] == trackId) {
                prefs[Keys.ACTIVE_MUSIC_TRACK_ID] = UserSettings.AMBIENT_TRACK_ID
            }
        }
    }

    suspend fun addStudyCategory(
        name: String,
        iconKey: String,
        isProgramming: Boolean
    ): StudyCategory {
        val created = StudyCategory(
            id = "cat_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            iconKey = iconKey.ifBlank { "lightbulb" },
            isProgramming = isProgramming
        )
        context.dataStore.edit { prefs ->
            val raw = prefs[Keys.STUDY_CATEGORIES_JSON]
            val current = if (raw == null) defaultStudyCategories() else decodeStudyCategories(raw)
            prefs[Keys.STUDY_CATEGORIES_JSON] = encodeStudyCategories(current + created)
        }
        return created
    }

    suspend fun updateStudyCategory(
        id: String,
        name: String,
        iconKey: String,
        isProgramming: Boolean
    ) {
        context.dataStore.edit { prefs ->
            val raw = prefs[Keys.STUDY_CATEGORIES_JSON]
            val current = if (raw == null) defaultStudyCategories() else decodeStudyCategories(raw)
            val updated = current.map { cat ->
                if (cat.id == id) {
                    cat.copy(
                        name = name.trim().ifBlank { cat.name },
                        iconKey = iconKey.ifBlank { cat.iconKey },
                        isProgramming = isProgramming
                    )
                } else cat
            }
            prefs[Keys.STUDY_CATEGORIES_JSON] = encodeStudyCategories(updated)
        }
    }

    suspend fun deleteStudyCategory(id: String) {
        context.dataStore.edit { prefs ->
            val raw = prefs[Keys.STUDY_CATEGORIES_JSON]
            val current = if (raw == null) defaultStudyCategories() else decodeStudyCategories(raw)
            val updated = current.filterNot { it.id == id }
            prefs[Keys.STUDY_CATEGORIES_JSON] = encodeStudyCategories(updated)
        }
    }

    private fun decodeStudyCategories(raw: String): List<StudyCategory> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val iconKey = obj.optString("iconKey", "lightbulb")
                    val isProg = obj.optBoolean("isProgramming", false)
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(StudyCategory(id = id, name = name, iconKey = iconKey, isProgramming = isProg))
                    }
                }
            }
        }.getOrElse { defaultStudyCategories() }
    }

    private fun encodeStudyCategories(categories: List<StudyCategory>): String {
        val arr = JSONArray()
        categories.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("iconKey", c.iconKey)
                    put("isProgramming", c.isProgramming)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeYoutubeTracks(raw: String): List<YoutubeMusicTrack> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    val url = obj.optString("url")
                    val videoId = obj.optString("videoId")
                    if (id.isNotBlank() && videoId.isNotBlank()) {
                        add(YoutubeMusicTrack(id = id, title = title, url = url, videoId = videoId))
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun encodeYoutubeTracks(tracks: List<YoutubeMusicTrack>): String {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("url", t.url)
                    put("videoId", t.videoId)
                }
            )
        }
        return arr.toString()
    }
}
