package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class NoteBlockRevision(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "",
    val text: String = "",
    val dateMillis: Long? = null,
    val savedAt: Long = System.currentTimeMillis()
)

data class NoteBlockData(
    val text: String = "",
    val dateMillis: Long? = null,
    val revisions: List<NoteBlockRevision> = emptyList()
)

/**
 * Encodes and decodes Bento note blocks (including optional date and multiple saved revisions
 * per block) inside existing TopicEntity text columns while keeping full backwards compatibility
 * with V1 block arrays and legacy plain-text notes.
 */
object NoteBlockCodec {
    private const val PREFIX_V1 = "NODEMIND_BLOCKS_V1:"
    private const val PREFIX_V2 = "NODEMIND_BLOCKS_V2:"

    fun decodeRich(raw: String): List<NoteBlockData> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        return when {
            trimmed.startsWith(PREFIX_V2) -> {
                val payload = trimmed.removePrefix(PREFIX_V2)
                runCatching {
                    val arr = JSONArray(payload)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val text = obj.optString("text", "")
                            val dateMillis = if (obj.has("dateMillis") && !obj.isNull("dateMillis")) {
                                obj.optLong("dateMillis").takeIf { it > 0L }
                            } else null
                            val revArr = obj.optJSONArray("revisions")
                            val revisions = buildList {
                                if (revArr != null) {
                                    for (r in 0 until revArr.length()) {
                                        val rObj = revArr.optJSONObject(r) ?: continue
                                        val rText = rObj.optString("text", "")
                                        if (rText.isNotBlank()) {
                                            add(
                                                NoteBlockRevision(
                                                    id = rObj.optString("id", UUID.randomUUID().toString()),
                                                    label = rObj.optString("label", ""),
                                                    text = rText,
                                                    dateMillis = if (rObj.has("dateMillis") && !rObj.isNull("dateMillis")) {
                                                        rObj.optLong("dateMillis").takeIf { it > 0L }
                                                    } else null,
                                                    savedAt = rObj.optLong("savedAt", System.currentTimeMillis())
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            if (text.isNotBlank() || revisions.isNotEmpty() || dateMillis != null) {
                                add(
                                    NoteBlockData(
                                        text = text,
                                        dateMillis = dateMillis,
                                        revisions = revisions
                                    )
                                )
                            }
                        }
                    }
                }.getOrElse {
                    listOf(NoteBlockData(text = trimmed))
                }
            }
            trimmed.startsWith(PREFIX_V1) -> {
                val payload = trimmed.removePrefix(PREFIX_V1)
                runCatching {
                    val arr = JSONArray(payload)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val item = arr.optString(i, "").trim()
                            if (item.isNotEmpty()) add(NoteBlockData(text = item))
                        }
                    }
                }.getOrElse {
                    listOf(NoteBlockData(text = trimmed))
                }
            }
            else -> listOf(NoteBlockData(text = trimmed))
        }
    }

    fun encodeRich(blocks: List<NoteBlockData>): String {
        val cleaned = blocks.filter {
            it.text.isNotBlank() || it.revisions.isNotEmpty()
        }.map { block ->
            block.copy(text = block.text.trimEnd())
        }
        if (cleaned.isEmpty()) return ""
        val arr = JSONArray()
        cleaned.forEach { block ->
            val obj = JSONObject().apply {
                put("text", block.text)
                if (block.dateMillis != null) put("dateMillis", block.dateMillis)
                if (block.revisions.isNotEmpty()) {
                    val revArr = JSONArray()
                    block.revisions.forEach { rev ->
                        revArr.put(
                            JSONObject().apply {
                                put("id", rev.id)
                                put("label", rev.label)
                                put("text", rev.text)
                                if (rev.dateMillis != null) put("dateMillis", rev.dateMillis)
                                put("savedAt", rev.savedAt)
                            }
                        )
                    }
                    put("revisions", revArr)
                }
            }
            arr.put(obj)
        }
        return PREFIX_V2 + arr.toString()
    }

    fun encodeRichNormalized(
        blocks: List<NoteBlockData>,
        savedInitialRaw: String,
        starterSentence: String
    ): String {
        val cleaned = blocks.filter { it.text.isNotBlank() || it.revisions.isNotEmpty() }
        if (cleaned.isEmpty()) return ""
        if (
            savedInitialRaw.isBlank() &&
            cleaned.size == 1 &&
            cleaned.first().text.trim() == starterSentence.trim() &&
            cleaned.first().dateMillis == null &&
            cleaned.first().revisions.isEmpty()
        ) {
            return ""
        }
        return encodeRich(cleaned)
    }

    fun decode(raw: String): List<String> =
        decodeRich(raw).map { it.text.trim() }.filter { it.isNotEmpty() }

    fun encode(blocks: List<String>): String =
        encodeRich(blocks.map { NoteBlockData(text = it.trim()) })

    fun encodeNormalized(
        blocks: List<String>,
        savedInitialRaw: String,
        starterSentence: String
    ): String = encodeRichNormalized(
        blocks = blocks.map { NoteBlockData(text = it) },
        savedInitialRaw = savedInitialRaw,
        starterSentence = starterSentence
    )

    fun blockCount(raw: String): Int = decodeRich(raw).size

    fun toPlainText(raw: String): String {
        val blocks = decodeRich(raw)
        return when (blocks.size) {
            0 -> ""
            1 -> formatBlockPlain(blocks.first())
            else -> blocks.joinToString("\n\n") { "• ${formatBlockPlain(it)}" }
        }
    }

    fun previewLine(raw: String): String {
        val blocks = decodeRich(raw)
        if (blocks.isEmpty()) return ""
        val firstLine = blocks.first().text
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        return when (blocks.size) {
            1 -> firstLine
            else -> "$firstLine  (+${blocks.size - 1})"
        }
    }

    fun formatDateShort(millis: Long): String {
        val fmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatDateTimeShort(millis: Long): String {
        val fmt = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    private fun formatBlockPlain(block: NoteBlockData): String {
        val datePrefix = block.dateMillis?.let { "[${formatDateShort(it)}] " } ?: ""
        return datePrefix + block.text.trim()
    }
}
