package com.example.data.drive

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.MaterialKind
import com.example.data.local.NodeMindDao
import com.example.data.local.TopicEntity
import com.example.data.local.TopicLinkEntity
import com.example.data.local.TopicMaterialEntity
import com.example.data.local.TopicType
import com.example.data.preferences.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class DriveSyncOutcome(
    val succeeded: Boolean,
    val uploadedCount: Int = 0,
    val downloadedCount: Int = 0,
    val message: String
)

class GoogleDriveSyncRepository(
    private val context: Context,
    private val api: GoogleDriveApi,
    private val dao: NodeMindDao,
    private val settingsRepository: SettingsRepository
) {

    companion object {
        const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        private const val FOLDER_NAME = "NodeMind Sources"
        private const val INDEX_FILE_NAME = "nodemind_sources_index.json"
    }

    suspend fun syncSources(
        accessToken: String,
        scopeTopicId: Long? = null
    ): DriveSyncOutcome = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext DriveSyncOutcome(
                succeeded = false,
                message = "Нет OAuth-токена Google Диска. Нажмите «Подключить Google Диск»."
            )
        }
        val auth = "Bearer $accessToken"
        try {
            val folderResult = findOrCreateFolder(auth)
            val folderId = folderResult.first
                ?: return@withContext DriveSyncOutcome(
                    succeeded = false,
                    message = folderResult.second
                )

            val allTopics = dao.getAllTopicsOnce()
            val topicMap = allTopics.associateBy { it.id }
            val materialsToSync = if (scopeTopicId != null) {
                dao.getMaterialsForTopicOnce(scopeTopicId)
            } else {
                dao.getAllMaterialsOnce()
            }

            var uploaded = 0
            val now = System.currentTimeMillis()

            // 1. Upload local PDFs that do not have driveFileId yet
            for (mat in materialsToSync) {
                if (mat.kind == MaterialKind.PDF && mat.driveFileId.isNullOrBlank()) {
                    val file = File(mat.uriOrUrl)
                    if (file.exists()) {
                        val safeName = sanitizeDriveFileName(mat.title, fallback = "source_${mat.id}.pdf")
                        val topicTitle = topicMap[mat.topicId]?.title ?: ""
                        val metaJson = JSONObject().apply {
                            put("name", safeName)
                            put("parents", JSONArray().put(folderId))
                            put(
                                "description",
                                JSONObject().apply {
                                    put("topicId", mat.topicId)
                                    put("topicTitle", topicTitle)
                                    put("title", mat.title)
                                    put("description", mat.description)
                                }.toString()
                            )
                        }.toString()

                        val metaPart = MultipartBody.Part.createFormData(
                            "metadata",
                            null,
                            metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
                        )
                        val mediaPart = MultipartBody.Part.createFormData(
                            "file",
                            safeName,
                            file.asRequestBody("application/pdf".toMediaType())
                        )
                        val resp = api.uploadMultipart(auth, metaPart, mediaPart)
                        val created = resp.body()
                        if (resp.isSuccessful && created != null) {
                            dao.updateMaterial(
                                mat.copy(driveFileId = created.id, driveSyncedAt = now)
                            )
                            uploaded++
                        }
                    }
                }
            }

            // 2. Sync JSON index of all links + PDF descriptions to Drive
            val allMaterialsFresh = dao.getAllMaterialsOnce()
            val indexJson = buildSourcesIndexJson(allMaterialsFresh, topicMap)
            val existingIndexResp = api.listFiles(
                authHeader = auth,
                query = "name = '$INDEX_FILE_NAME' and '$folderId' in parents and trashed = false"
            )
            val existingIndex = existingIndexResp.body()?.files?.firstOrNull()
            if (existingIndex != null) {
                api.updateMedia(
                    authHeader = auth,
                    fileId = existingIndex.id,
                    body = indexJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
                )
            } else {
                val metaJson = JSONObject().apply {
                    put("name", INDEX_FILE_NAME)
                    put("parents", JSONArray().put(folderId))
                    put("mimeType", "application/json")
                }.toString()
                api.uploadMultipart(
                    authHeader = auth,
                    metadata = MultipartBody.Part.createFormData(
                        "metadata",
                        null,
                        metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
                    ),
                    media = MultipartBody.Part.createFormData(
                        "file",
                        INDEX_FILE_NAME,
                        indexJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
                    )
                )
            }

            // Mark link materials as synced
            for (mat in materialsToSync) {
                if (mat.kind == MaterialKind.LINK) {
                    dao.updateMaterial(mat.copy(driveSyncedAt = now))
                }
            }

            // 3. Download remote PDFs in NodeMind Sources that are missing locally
            var downloaded = 0
            val remotePdfResp = api.listFiles(
                authHeader = auth,
                query = "'$folderId' in parents and mimeType = 'application/pdf' and trashed = false"
            )
            val remotePdfs = remotePdfResp.body()?.files.orEmpty()
            val fallbackTopicId = scopeTopicId ?: allTopics.firstOrNull()?.id

            if (fallbackTopicId != null) {
                val pdfDir = File(context.filesDir, "pdfs").apply { if (!exists()) mkdirs() }
                for (remote in remotePdfs) {
                    if (dao.getMaterialByDriveId(remote.id) != null) continue
                    val parsedMeta = runCatching { JSONObject(remote.description.orEmpty()) }.getOrNull()
                    val targetTopicId = parsedMeta?.optLong("topicId", -1L)
                        ?.takeIf { it > 0L && topicMap.containsKey(it) }
                        ?: fallbackTopicId
                    if (scopeTopicId != null && targetTopicId != scopeTopicId) continue

                    val downloadResp = api.downloadFile(auth, remote.id)
                    val body = downloadResp.body()
                    if (downloadResp.isSuccessful && body != null) {
                        val localFile = File(pdfDir, "${UUID.randomUUID()}.pdf")
                        body.byteStream().use { input ->
                            localFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        val pages = countPages(localFile)
                        dao.insertMaterial(
                            TopicMaterialEntity(
                                topicId = targetTopicId,
                                title = parsedMeta?.optString("title").takeIf { !it.isNullOrBlank() }
                                    ?: remote.name,
                                description = parsedMeta?.optString("description").orEmpty(),
                                kind = MaterialKind.PDF,
                                uriOrUrl = localFile.absolutePath,
                                pageCount = pages,
                                driveFileId = remote.id,
                                driveSyncedAt = now
                            )
                        )
                        downloaded++
                    }
                }
            }

            settingsRepository.saveDriveSyncState(connected = true, syncedAt = now)
            DriveSyncOutcome(
                succeeded = true,
                uploadedCount = uploaded,
                downloadedCount = downloaded,
                message = "Google Диск синхронизирован: загружено PDF — $uploaded, скачано — $downloaded, индекс ссылок обновлён"
            )
        } catch (e: Exception) {
            DriveSyncOutcome(
                succeeded = false,
                message = "Ошибка синхронизации Google Диска: ${e.localizedMessage ?: "проверьте сеть и доступ"}"
            )
        }
    }

    private suspend fun findOrCreateFolder(authHeader: String): Pair<String?, String> {
        val listResp = api.listFiles(
            authHeader = authHeader,
            query = "mimeType = 'application/vnd.google-apps.folder' and name = '$FOLDER_NAME' and trashed = false"
        )
        if (!listResp.isSuccessful) {
            return null to formatDriveHttpError(listResp.code(), listResp.errorBody()?.string())
        }
        val existing = listResp.body()?.files?.firstOrNull()
        if (existing != null) return existing.id to ""

        val createResp = api.createFolder(
            authHeader = authHeader,
            request = DriveCreateFolderRequest(name = FOLDER_NAME)
        )
        if (!createResp.isSuccessful) {
            return null to formatDriveHttpError(createResp.code(), createResp.errorBody()?.string())
        }
        val createdId = createResp.body()?.id
        return if (!createdId.isNullOrBlank()) {
            createdId to ""
        } else {
            null to "Google Диск не вернул ID папки «$FOLDER_NAME». Попробуйте снова."
        }
    }

    private fun formatDriveHttpError(code: Int, rawError: String?): String {
        val body = rawError.orEmpty()
        return when (code) {
            401 -> "Токен Google Диска недействителен или истёк (HTTP 401). Нажмите «Подключить Google Диск» ещё раз."
            403 -> {
                if (body.contains("accessNotConfigured", ignoreCase = true) ||
                    body.contains("has not been used", ignoreCase = true) ||
                    body.contains("disabled", ignoreCase = true)
                ) {
                    "Google Drive API отключён в проекте gen-lang-client-0923140266 (HTTP 403). Включите «Google Drive API» в Google Cloud Console → APIs & Services → Library."
                } else {
                    "Нет доступа к Google Диску (HTTP 403). Проверьте, что включён Google Drive API и ваш аккаунт добавлен в Test users."
                }
            }
            else -> "Ошибка Google Drive API (HTTP $code). Проверьте сеть и настройки доступа."
        }
    }

    private fun buildSourcesIndexJson(
        materials: List<TopicMaterialEntity>,
        topicMap: Map<Long, com.example.data.local.TopicEntity>
    ): String {
        val arr = JSONArray()
        for (m in materials) {
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("topicId", m.topicId)
                    put("topicTitle", topicMap[m.topicId]?.title ?: "")
                    put("title", m.title)
                    put("description", m.description)
                    put("kind", m.kind.name)
                    put("uriOrUrl", if (m.kind == MaterialKind.LINK) m.uriOrUrl else "")
                    put("driveFileId", m.driveFileId ?: "")
                    put("pageCount", m.pageCount)
                }
            )
        }
        return JSONObject().apply {
            put("app", "NodeMind")
            put("updatedAt", System.currentTimeMillis())
            put("sources", arr)
        }.toString(2)
    }

    private fun sanitizeDriveFileName(title: String, fallback: String): String {
        val clean = title.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_").take(80)
        val base = clean.ifBlank { fallback }
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    /**
     * Zero-setup Google Drive export via Android Storage Access Framework (SAF).
     * Works immediately on any locally built APK without SHA-1 or OAuth setup.
     */
    suspend fun exportBackupToUri(destinationUri: Uri): DriveSyncOutcome = withContext(Dispatchers.IO) {
        try {
            val topics = dao.getAllTopicsOnce()
            val gaps = dao.getAllGapsOnce()
            val snippets = dao.getAllSnippetsOnce()
            val materials = dao.getAllMaterialsOnce()
            val links = dao.getAllLinksOnce()
            val now = System.currentTimeMillis()

            val topicsArr = JSONArray()
            for (t in topics) {
                topicsArr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("type", t.type.name)
                        put("categoryId", t.categoryId)
                        put("iconKey", t.iconKey)
                        put("difficulty", t.difficulty)
                        put("whatLearned", t.whatLearned)
                        put("whatUnderstood", t.whatUnderstood)
                        put("thoughts", t.thoughts)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    }
                )
            }

            val gapsArr = JSONArray()
            for (g in gaps) {
                gapsArr.put(
                    JSONObject().apply {
                        put("topicId", g.topicId)
                        put("question", g.question)
                        put("explanation", g.explanation)
                        put("isResolved", g.isResolved)
                        put("createdAt", g.createdAt)
                        put("resolvedAt", g.resolvedAt ?: JSONObject.NULL)
                        put("reviewedCount", g.reviewedCount)
                        put("remindedCount", g.remindedCount)
                    }
                )
            }

            val snippetsArr = JSONArray()
            for (s in snippets) {
                snippetsArr.put(
                    JSONObject().apply {
                        put("topicId", s.topicId)
                        put("title", s.title)
                        put("language", s.language)
                        put("code", s.code)
                        put("notes", s.notes)
                        put("createdAt", s.createdAt)
                    }
                )
            }

            val materialsArr = JSONArray()
            for (m in materials) {
                materialsArr.put(
                    JSONObject().apply {
                        put("topicId", m.topicId)
                        put("title", m.title)
                        put("description", m.description)
                        put("kind", m.kind.name)
                        put("uriOrUrl", if (m.kind == MaterialKind.LINK) m.uriOrUrl else "")
                        put("pageCount", m.pageCount)
                    }
                )
            }

            val linksArr = JSONArray()
            for (l in links) {
                linksArr.put(
                    JSONObject().apply {
                        put("sourceTopicId", l.sourceTopicId)
                        put("targetTopicId", l.targetTopicId)
                        put("relationLabel", l.relationLabel)
                    }
                )
            }

            val payload = JSONObject().apply {
                put("app", "NodeMind")
                put("formatVersion", 2)
                put("exportedAt", now)
                put("topics", topicsArr)
                put("gaps", gapsArr)
                put("snippets", snippetsArr)
                put("sources", materialsArr)
                put("links", linksArr)
            }.toString(2)

            val outputStream = context.contentResolver.openOutputStream(destinationUri, "wt")
                ?: context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext DriveSyncOutcome(
                    succeeded = false,
                    message = "Не удалось открыть файл для записи на Google Диск"
                )

            outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            }

            settingsRepository.saveDriveSyncState(connected = true, syncedAt = now)
            DriveSyncOutcome(
                succeeded = true,
                uploadedCount = topics.size,
                message = "Сохранено на Google Диск: тем — ${topics.size}, пробелов — ${gaps.size}, ссылок — ${materials.count { it.kind == MaterialKind.LINK }}"
            )
        } catch (e: Exception) {
            DriveSyncOutcome(
                succeeded = false,
                message = "Не удалось сохранить резервную копию: ${e.localizedMessage ?: "ошибка записи"}"
            )
        }
    }

    /**
     * Zero-setup Google Drive restore via Android Storage Access Framework (SAF).
     * Safely merges topics, notes, gaps, snippets, source links, and graph edges.
     */
    suspend fun importBackupFromUri(sourceUri: Uri): DriveSyncOutcome = withContext(Dispatchers.IO) {
        try {
            val rawText = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext DriveSyncOutcome(
                succeeded = false,
                message = "Не удалось прочитать выбранный файл"
            )

            val root = JSONObject(rawText)
            val existingTopics = dao.getAllTopicsOnce()
            val existingByTitle = existingTopics.associateBy { it.title.trim().lowercase() }.toMutableMap()
            val oldToNewTopicId = mutableMapOf<Long, Long>()

            var addedTopics = 0
            var updatedTopics = 0
            val topicsArr = root.optJSONArray("topics") ?: JSONArray()
            for (i in 0 until topicsArr.length()) {
                val obj = topicsArr.optJSONObject(i) ?: continue
                val oldId = obj.optLong("id", -1L)
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                val type = runCatching { TopicType.valueOf(obj.optString("type")) }
                    .getOrDefault(TopicType.PROGRAMMING_ALGORITHMS)
                val categoryId = obj.optString("categoryId", "")
                val iconKey = obj.optString("iconKey", "")
                val difficulty = obj.optInt("difficulty", 3).coerceIn(1, 5)
                val learned = obj.optString("whatLearned", "")
                val understood = obj.optString("whatUnderstood", "")
                val thoughts = obj.optString("thoughts", "")
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())

                val key = title.lowercase()
                val existing = existingByTitle[key]
                val targetId = if (existing != null) {
                    if (updatedAt > existing.updatedAt) {
                        val merged = existing.copy(
                            type = type,
                            categoryId = categoryId.ifBlank { existing.categoryId },
                            iconKey = iconKey.ifBlank { existing.iconKey },
                            difficulty = difficulty,
                            whatLearned = learned.ifBlank { existing.whatLearned },
                            whatUnderstood = understood.ifBlank { existing.whatUnderstood },
                            thoughts = thoughts.ifBlank { existing.thoughts },
                            updatedAt = updatedAt
                        )
                        dao.updateTopic(merged)
                        existingByTitle[key] = merged
                        updatedTopics++
                    }
                    existing.id
                } else {
                    val created = TopicEntity(
                        title = title,
                        type = type,
                        categoryId = categoryId,
                        iconKey = iconKey,
                        difficulty = difficulty,
                        whatLearned = learned,
                        whatUnderstood = understood,
                        thoughts = thoughts,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                    val newId = dao.insertTopic(created)
                    existingByTitle[key] = created.copy(id = newId)
                    addedTopics++
                    newId
                }
                if (oldId > 0L) oldToNewTopicId[oldId] = targetId
            }

            // Merge gaps
            val existingGaps = dao.getAllGapsOnce()
            val gapKeys = existingGaps.map { "${it.topicId}::${it.question.trim().lowercase()}" }.toMutableSet()
            var addedGaps = 0
            val gapsArr = root.optJSONArray("gaps") ?: JSONArray()
            for (i in 0 until gapsArr.length()) {
                val obj = gapsArr.optJSONObject(i) ?: continue
                val mappedTopicId = oldToNewTopicId[obj.optLong("topicId", -1L)] ?: continue
                val question = obj.optString("question", "").trim()
                if (question.isBlank()) continue
                val key = "$mappedTopicId::${question.lowercase()}"
                if (key in gapKeys) continue
                gapKeys.add(key)
                dao.insertGap(
                    KnowledgeGapEntity(
                        topicId = mappedTopicId,
                        question = question,
                        explanation = obj.optString("explanation", ""),
                        isResolved = obj.optBoolean("isResolved", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        resolvedAt = if (obj.isNull("resolvedAt")) null else obj.optLong("resolvedAt"),
                        reviewedCount = obj.optInt("reviewedCount", 0),
                        remindedCount = obj.optInt("remindedCount", 0)
                    )
                )
                addedGaps++
            }

            // Merge code snippets
            val existingSnippets = dao.getAllSnippetsOnce()
            val snippetKeys = existingSnippets.map { "${it.topicId}::${it.title.trim().lowercase()}" }.toMutableSet()
            val snippetsArr = root.optJSONArray("snippets") ?: JSONArray()
            for (i in 0 until snippetsArr.length()) {
                val obj = snippetsArr.optJSONObject(i) ?: continue
                val mappedTopicId = oldToNewTopicId[obj.optLong("topicId", -1L)] ?: continue
                val title = obj.optString("title", "").trim()
                val code = obj.optString("code", "")
                if (title.isBlank() || code.isBlank()) continue
                val key = "$mappedTopicId::${title.lowercase()}"
                if (key in snippetKeys) continue
                snippetKeys.add(key)
                dao.insertSnippet(
                    CodeSnippetEntity(
                        topicId = mappedTopicId,
                        title = title,
                        language = obj.optString("language", "Kotlin"),
                        code = code,
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Merge link sources
            val existingMaterials = dao.getAllMaterialsOnce()
            val linkKeys = existingMaterials
                .filter { it.kind == MaterialKind.LINK }
                .map { "${it.topicId}::${it.uriOrUrl.trim().lowercase()}" }
                .toMutableSet()
            var addedSources = 0
            val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
            for (i in 0 until sourcesArr.length()) {
                val obj = sourcesArr.optJSONObject(i) ?: continue
                val kind = runCatching { MaterialKind.valueOf(obj.optString("kind")) }.getOrNull() ?: continue
                if (kind != MaterialKind.LINK) continue
                val url = obj.optString("uriOrUrl", "").trim()
                if (url.isBlank()) continue
                val mappedTopicId = oldToNewTopicId[obj.optLong("topicId", -1L)]
                    ?: existingByTitle[obj.optString("topicTitle", "").trim().lowercase()]?.id
                    ?: continue
                val key = "$mappedTopicId::${url.lowercase()}"
                if (key in linkKeys) continue
                linkKeys.add(key)
                dao.insertMaterial(
                    TopicMaterialEntity(
                        topicId = mappedTopicId,
                        title = obj.optString("title", url),
                        description = obj.optString("description", ""),
                        kind = MaterialKind.LINK,
                        uriOrUrl = url,
                        driveSyncedAt = System.currentTimeMillis()
                    )
                )
                addedSources++
            }

            // Merge knowledge graph links
            val existingLinks = dao.getAllLinksOnce()
            val edgeKeys = existingLinks.map { "${it.sourceTopicId}->${it.targetTopicId}" }.toMutableSet()
            val linksArr = root.optJSONArray("links") ?: JSONArray()
            for (i in 0 until linksArr.length()) {
                val obj = linksArr.optJSONObject(i) ?: continue
                val src = oldToNewTopicId[obj.optLong("sourceTopicId", -1L)] ?: continue
                val dst = oldToNewTopicId[obj.optLong("targetTopicId", -1L)] ?: continue
                if (src == dst) continue
                val key = "$src->$dst"
                if (key in edgeKeys) continue
                edgeKeys.add(key)
                dao.insertLink(
                    TopicLinkEntity(
                        sourceTopicId = src,
                        targetTopicId = dst,
                        relationLabel = obj.optString("relationLabel", "связано с")
                    )
                )
            }

            val now = System.currentTimeMillis()
            settingsRepository.saveDriveSyncState(connected = true, syncedAt = now)
            DriveSyncOutcome(
                succeeded = true,
                downloadedCount = addedTopics + updatedTopics + addedSources,
                message = "Загружено с Google Диска: новых тем — $addedTopics, обновлено — $updatedTopics, пробелов — $addedGaps, ссылок — $addedSources"
            )
        } catch (e: Exception) {
            DriveSyncOutcome(
                succeeded = false,
                message = "Не удалось прочитать бэкап: ${e.localizedMessage ?: "неверный формат JSON"}"
            )
        }
    }

    /**
     * Collects FileProvider content:// URIs for local PDFs so they can be sent directly
     * into the installed Google Drive app ("Save to Drive") without OAuth/SHA-1 setup.
     */
    suspend fun getShareablePdfUris(scopeTopicId: Long? = null): List<Uri> = withContext(Dispatchers.IO) {
        val materials = if (scopeTopicId != null) {
            dao.getMaterialsForTopicOnce(scopeTopicId)
        } else {
            dao.getAllMaterialsOnce()
        }
        val authority = "${context.packageName}.fileprovider"
        materials
            .filter { it.kind == MaterialKind.PDF }
            .mapNotNull { mat ->
                val file = File(mat.uriOrUrl)
                if (file.exists()) {
                    runCatching { FileProvider.getUriForFile(context, authority, file) }.getOrNull()
                } else null
            }
    }

    private fun countPages(file: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        }.getOrDefault(0)
    }
}
