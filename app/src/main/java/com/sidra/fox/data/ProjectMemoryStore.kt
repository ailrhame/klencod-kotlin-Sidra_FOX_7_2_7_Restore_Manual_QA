package com.sidra.fox.data

import java.util.UUID

/** Explicit, project-scoped memory. No cross-project fallback is performed. */
class ProjectMemoryStore(private val dao: SidraDao) {
    suspend fun remember(projectId: String, key: String, value: String, source: String, confidence: Float = 1f) {
        require(projectId.isNotBlank()) { "يجب تحديد المشروع لحفظ ذاكرته." }
        require(key.isNotBlank() && value.isNotBlank() && source.isNotBlank()) { "مفتاح الذاكرة وقيمتها ومصدرها مطلوبة." }
        require(key.length <= 160 && value.length <= 12_000 && source.length <= 500) { "تجاوزت بيانات الذاكرة الحدود المسموحة." }
        require(confidence.isFinite() && confidence in 0f..1f) { "درجة الثقة يجب أن تكون بين صفر وواحد." }
        val now = System.currentTimeMillis()
        val previous = dao.projectMemory(projectId, key.trim())
        dao.upsertProjectMemory(
            ProjectMemoryEntity(
                id = previous?.id ?: UUID.randomUUID().toString(),
                projectId = projectId,
                memoryKey = key.trim(),
                memoryValue = value.trim(),
                source = source.trim(),
                confidence = confidence,
                createdAt = previous?.createdAt ?: now,
                updatedAt = now
            )
        )
        dao.insertAuditEvent(
            AgentAuditEventEntity(
                projectId = projectId,
                eventType = "project_memory_saved",
                summary = "تم تحديث ذاكرة المشروع.",
                payloadJson = org.json.JSONObject().put("key", key.trim()).put("source", source.trim()).toString(),
                createdAt = now
            )
        )
    }

    suspend fun recall(projectId: String): List<ProjectMemoryEntity> {
        require(projectId.isNotBlank()) { "يجب تحديد المشروع لاسترجاع ذاكرته." }
        return dao.projectMemories(projectId)
    }

    suspend fun forget(projectId: String, key: String) {
        require(projectId.isNotBlank() && key.isNotBlank()) { "المشروع ومفتاح الذاكرة مطلوبان." }
        dao.deleteProjectMemory(projectId, key.trim())
        dao.insertAuditEvent(
            AgentAuditEventEntity(
                projectId = projectId,
                eventType = "project_memory_deleted",
                summary = "حُذفت معلومة من ذاكرة المشروع.",
                payloadJson = org.json.JSONObject().put("key", key.trim()).toString(),
                createdAt = System.currentTimeMillis()
            )
        )
    }
}
