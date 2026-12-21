package com.sidra.fox.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Explicit allow-list of application tools. No shell, arbitrary URI, or unrestricted file access. */
class SidraToolRegistry(
    private val dao: SidraDao,
    private val repository: SidraRepository,
    private val knowledge: LocalKnowledgeRetriever,
    private val memories: ProjectMemoryStore
) {
    fun risk(toolName: String): AgentRuntime.Risk = when (toolName) {
        "system.clock", "projects.list", "tasks.list", "knowledge.search", "memory.recall" -> AgentRuntime.Risk.READ_ONLY
        "tasks.create" -> AgentRuntime.Risk.WRITE
        else -> AgentRuntime.Risk.EXTERNAL
    }

    val executor = AgentRuntime.ToolExecutor { toolName, instruction, input ->
        when (toolName) {
            "system.clock" -> {
                val now = Instant.now().atZone(ZoneId.systemDefault())
                val formatted = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"))
                AgentRuntime.ToolResult("الوقت المحلي الحالي: $formatted")
            }
            "projects.list" -> {
                val projects = dao.allProjects()
                AgentRuntime.ToolResult(
                    if (projects.isEmpty()) "لا توجد مشاريع محفوظة."
                    else projects.joinToString("\n") { "• ${it.title} (ID: ${it.id})" },
                    mapOf("count" to projects.size.toString())
                )
            }
            "tasks.list" -> {
                val tasks = repository.workspaceSnapshot().tasks.filterNot { it.completed }
                AgentRuntime.ToolResult(
                    if (tasks.isEmpty()) "لا توجد مهام مفتوحة."
                    else tasks.joinToString("\n") { "• ${it.title}${if (it.details.isBlank()) "" else " — ${it.details}"}" },
                    mapOf("count" to tasks.size.toString())
                )
            }
            "knowledge.search" -> {
                val query = input["query"].orEmpty().ifBlank { instruction }
                require(query.isNotBlank()) { "أداة البحث تحتاج إلى عبارة بحث." }
                val projectId = input["projectId"].orEmpty()
                val matches = knowledge.search(query, projectId, 8)
                AgentRuntime.ToolResult(
                    if (matches.isEmpty()) "لم أعثر على مقاطع مطابقة في مكتبة المعرفة."
                    else matches.joinToString("\n\n") { match ->
                        "[${match.sourceName}${match.pageNumber?.let { ", صفحة $it" } ?: ""}]\n${match.text}"
                    },
                    mapOf("matches" to matches.size.toString(), "scope" to if (projectId.isBlank()) "global" else projectId)
                )
            }
            "memory.recall" -> {
                val projectId = input["projectId"].orEmpty()
                require(projectId.isNotBlank()) { "استرجاع الذاكرة يتطلب projectId محدداً." }
                val rows = memories.recall(projectId)
                AgentRuntime.ToolResult(
                    if (rows.isEmpty()) "لا توجد ذكريات لهذا المشروع."
                    else rows.joinToString("\n") { "• ${it.memoryKey}: ${it.memoryValue}" },
                    mapOf("count" to rows.size.toString())
                )
            }
            "tasks.create" -> {
                val title = input["title"].orEmpty().trim()
                val details = input["details"].orEmpty().trim()
                require(title.isNotBlank()) { "عنوان المهمة مطلوب." }
                require(title.length <= 180 && details.length <= 2000) { "بيانات المهمة أطول من الحد المسموح." }
                repository.saveTask(WorkspaceTask(title = title, details = details))
                AgentToolResultFactory.createdTask(title)
            }
            else -> error("الأداة غير مسجلة أو غير مسموح بها: $toolName")
        }
    }

    private object AgentToolResultFactory {
        fun createdTask(title: String) = AgentRuntime.ToolResult(
            "تم إنشاء المهمة بعد الموافقة: $title",
            mapOf("created" to "true")
        )
    }
}
