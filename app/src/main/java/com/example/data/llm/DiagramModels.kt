package com.example.data.llm

import org.json.JSONArray
import org.json.JSONObject

data class DiagramNode(
    val id: String,
    val label: String,
    val detail: String = "",
    val colorTag: String = "cyan"
)

data class DiagramEdge(
    val fromId: String,
    val toId: String,
    val label: String = ""
)

data class DiagramSpec(
    val title: String,
    val layout: String = "FLOW", // FLOW | MINDMAP | HIERARCHY
    val nodes: List<DiagramNode>,
    val edges: List<DiagramEdge>
) {
    fun toJsonString(): String {
        val nodesArr = JSONArray()
        nodes.forEach { n ->
            nodesArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("label", n.label)
                    put("detail", n.detail)
                    put("colorTag", n.colorTag)
                }
            )
        }
        val edgesArr = JSONArray()
        edges.forEach { e ->
            edgesArr.put(
                JSONObject().apply {
                    put("fromId", e.fromId)
                    put("toId", e.toId)
                    put("label", e.label)
                }
            )
        }
        return JSONObject().apply {
            put("title", title)
            put("layout", layout)
            put("nodes", nodesArr)
            put("edges", edgesArr)
        }.toString()
    }

    companion object {
        fun fromJsonString(raw: String, fallbackTitle: String = "Диаграмма знаний"): DiagramSpec? {
            val cleaned = extractJsonObject(raw) ?: return null
            return runCatching {
                val obj = JSONObject(cleaned)
                val title = obj.optString("title").ifBlank { fallbackTitle }
                val layout = obj.optString("layout", "FLOW").uppercase()
                val nodesJson = obj.optJSONArray("nodes") ?: JSONArray()
                val nodes = mutableListOf<DiagramNode>()
                for (i in 0 until nodesJson.length()) {
                    val item = nodesJson.optJSONObject(i) ?: continue
                    val id = item.optString("id").ifBlank { "n${i + 1}" }
                    val label = item.optString("label").ifBlank { "Узел ${i + 1}" }
                    val detail = item.optString("detail", "")
                    val colorTag = item.optString("colorTag", "cyan").lowercase()
                    nodes.add(DiagramNode(id = id, label = label, detail = detail, colorTag = colorTag))
                }
                if (nodes.isEmpty()) return null

                val nodeIds = nodes.map { it.id }.toSet()
                val edgesJson = obj.optJSONArray("edges") ?: JSONArray()
                val edges = mutableListOf<DiagramEdge>()
                for (i in 0 until edgesJson.length()) {
                    val item = edgesJson.optJSONObject(i) ?: continue
                    val fromId = item.optString("fromId")
                    val toId = item.optString("toId")
                    if (fromId in nodeIds && toId in nodeIds && fromId != toId) {
                        edges.add(
                            DiagramEdge(
                                fromId = fromId,
                                toId = toId,
                                label = item.optString("label", "")
                            )
                        )
                    }
                }
                DiagramSpec(title = title, layout = layout, nodes = nodes, edges = edges)
            }.getOrNull()
        }

        private fun extractJsonObject(raw: String): String? {
            val trimmed = raw.trim()
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            if (start == -1 || end <= start) return null
            return trimmed.substring(start, end + 1)
        }
    }
}
