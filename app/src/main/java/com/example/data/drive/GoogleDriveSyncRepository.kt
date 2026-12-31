package com.example.data.drive

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.local.MaterialKind
import com.example.data.local.NodeMindDao
import com.example.data.local.TopicMaterialEntity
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

    private fun countPages(file: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        }.getOrDefault(0)
    }
}
