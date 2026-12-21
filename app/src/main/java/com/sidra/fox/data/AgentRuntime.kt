package com.sidra.fox.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID

/** A persisted, resumable agent workflow. Tools are injected by the host application. */
class AgentRuntime(
    private val dao: SidraDao,
    private val riskForTool: (String) -> Risk = { Risk.EXTERNAL }
) {
    private val runLocks = mutableMapOf<String, Mutex>()

    enum class Risk { READ_ONLY, WRITE, DESTRUCTIVE, EXTERNAL }
    enum class RunStatus { QUEUED, RUNNING, WAITING_APPROVAL, COMPLETED, FAILED, CANCELLED }

    data class PlannedStep(
        val title: String,
        val instruction: String,
        val toolName: String,
        val input: Map<String, String> = emptyMap()
    )

    data class ToolResult(val output: String, val metadata: Map<String, String> = emptyMap())
    fun interface ToolExecutor {
        suspend fun execute(toolName: String, instruction: String, input: Map<String, String>): ToolResult
    }

    data class ExecutionSnapshot(
        val runId: String,
        val status: RunStatus,
        val currentStep: Int,
        val totalSteps: Int,
        val message: String
    )

    suspend fun createRun(
        goal: String,
        steps: List<PlannedStep>,
        projectId: String? = null,
        conversationId: String? = null
    ): String {
        require(goal.isNotBlank()) { "يجب تحديد هدف المهمة." }
        require(steps.isNotEmpty()) { "لا يمكن إنشاء مهمة بلا خطوات." }
        require(steps.size <= MAX_STEPS) { "عدد الخطوات يتجاوز الحد المسموح." }
        steps.forEachIndexed { index, step ->
            require(step.title.isNotBlank() && step.instruction.isNotBlank() && step.toolName.isNotBlank()) {
                "بيانات الخطوة ${index + 1} غير مكتملة."
            }
            require(step.input.keys.all { it.matches(KEY_PATTERN) }) { "تحتوي مدخلات إحدى الخطوات على مفتاح غير صالح." }
        }

        val now = System.currentTimeMillis()
        val runId = UUID.randomUUID().toString()
        val entities = steps.mapIndexed { index, step ->
            AgentStepEntity(
                id = UUID.randomUUID().toString(),
                runId = runId,
                ordinal = index,
                title = step.title.trim(),
                instruction = step.instruction.trim(),
                toolName = step.toolName.trim(),
                inputJson = JSONObject(step.input).toString(),
                // Risk is derived from the host's trusted registry, never from model-generated plans.
                requiresApproval = riskForTool(step.toolName.trim()) != Risk.READ_ONLY
            )
        }
        dao.upsertAgentRun(
            AgentRunEntity(
                id = runId,
                goal = goal.trim(),
                projectId = projectId,
                conversationId = conversationId,
                status = RunStatus.QUEUED.name.lowercase(),
                planJson = JSONObject().put("stepCount", steps.size).toString(),
                createdAt = now,
                updatedAt = now
            )
        )
        dao.upsertAgentSteps(entities)
        audit(runId, projectId, "run_created", "تم إنشاء مهمة وكيل جديدة.", mapOf("goal" to goal, "steps" to steps.size.toString()))
        return runId
    }

    suspend fun approveStep(stepId: String): Boolean {
        val step = dao.getAgentStep(stepId) ?: return false
        if (!step.requiresApproval || step.status != "waiting_approval") return false
        val changed = dao.approveAgentStep(stepId, System.currentTimeMillis()) > 0
        if (changed) audit(step.runId, dao.getAgentRun(step.runId)?.projectId, "step_approved", "تمت الموافقة على خطوة تتطلب صلاحية.", mapOf("stepId" to stepId))
        return changed
    }

    suspend fun execute(
        runId: String,
        executor: ToolExecutor,
        onProgress: suspend (ExecutionSnapshot) -> Unit = {}
    ): ExecutionSnapshot {
        val lock = synchronized(runLocks) { runLocks.getOrPut(runId) { Mutex() } }
        return lock.withLock {
            val run = dao.getAgentRun(runId) ?: error("المهمة غير موجودة.")
            require(run.status !in TERMINAL_STATUSES) { "هذه المهمة انتهت بالفعل ولا يمكن تشغيلها مجدداً." }
            dao.updateAgentRunState(runId, RunStatus.RUNNING.name.lowercase(), run.currentStep, System.currentTimeMillis())
            audit(runId, run.projectId, "run_started", "بدأ تنفيذ المهمة.")
            val steps = dao.agentSteps(runId)
            var index = run.currentStep.coerceIn(0, steps.size)

            while (index < steps.size) {
                val latestRun = dao.getAgentRun(runId) ?: error("تعذر استعادة حالة المهمة.")
                if (latestRun.status == RunStatus.CANCELLED.name.lowercase()) {
                    return@withLock snapshot(runId, RunStatus.CANCELLED, index, steps.size, "أُلغيت المهمة.")
                }
                val step = steps[index]
                if (step.requiresApproval && step.status != "approved") {
                    dao.updateAgentStep(step.id, "waiting_approval", null, null, null)
                    dao.updateAgentRunState(runId, RunStatus.WAITING_APPROVAL.name.lowercase(), index, System.currentTimeMillis())
                    audit(runId, run.projectId, "approval_required", "توقفت المهمة بانتظار موافقتك.", mapOf("stepId" to step.id, "tool" to step.toolName.orEmpty()))
                    val waiting = snapshot(runId, RunStatus.WAITING_APPROVAL, index, steps.size, "الخطوة تتطلب موافقة قبل التنفيذ.")
                    onProgress(waiting)
                    return@withLock waiting
                }

                val startedAt = System.currentTimeMillis()
                dao.updateAgentStep(step.id, "running", null, startedAt, null)
                dao.updateAgentRunState(runId, RunStatus.RUNNING.name.lowercase(), index, startedAt)
                onProgress(snapshot(runId, RunStatus.RUNNING, index, steps.size, "تنفيذ: ${step.title}"))
                try {
                    val inputJson = JSONObject(step.inputJson)
                    val input = buildMap {
                        inputJson.keys().forEach { key -> put(key, inputJson.optString(key)) }
                    }
                    val result = executor.execute(step.toolName.orEmpty(), step.instruction, input)
                    val afterToolRun = dao.getAgentRun(runId)
                    if (afterToolRun?.status == RunStatus.CANCELLED.name.lowercase()) {
                        dao.updateAgentStep(step.id, "cancelled", null, startedAt, System.currentTimeMillis(), "cancelled")
                        return@withLock snapshot(runId, RunStatus.CANCELLED, index, steps.size, "أُلغيت المهمة.")
                    }
                    val outputJson = JSONObject().put("output", result.output).put("metadata", JSONObject(result.metadata)).toString()
                    val completedAt = System.currentTimeMillis()
                    dao.updateAgentStep(step.id, "completed", outputJson, startedAt, completedAt)
                    audit(runId, run.projectId, "step_completed", "اكتملت الخطوة: ${step.title}", mapOf("stepId" to step.id, "tool" to step.toolName.orEmpty()))
                    index++
                    dao.updateAgentRunState(runId, RunStatus.RUNNING.name.lowercase(), index, completedAt)
                } catch (cancelled: CancellationException) {
                    dao.updateAgentRunState(runId, RunStatus.CANCELLED.name.lowercase(), index, System.currentTimeMillis(), "cancelled")
                    dao.updateAgentStep(step.id, "cancelled", null, startedAt, System.currentTimeMillis(), "cancelled")
                    audit(runId, run.projectId, "run_cancelled", "أُلغي التنفيذ أثناء خطوة نشطة.")
                    throw cancelled
                } catch (failure: Exception) {
                    val message = failure.message?.take(500) ?: failure.javaClass.simpleName
                    dao.updateAgentStep(step.id, "failed", null, startedAt, System.currentTimeMillis(), message)
                    dao.updateAgentRunState(runId, RunStatus.FAILED.name.lowercase(), index, System.currentTimeMillis(), message)
                    audit(runId, run.projectId, "step_failed", "فشلت الخطوة: ${step.title}", mapOf("error" to message))
                    val failed = snapshot(runId, RunStatus.FAILED, index, steps.size, message)
                    onProgress(failed)
                    return@withLock failed
                }
            }

            dao.updateAgentRunState(runId, RunStatus.COMPLETED.name.lowercase(), steps.size, System.currentTimeMillis())
            audit(runId, run.projectId, "run_completed", "اكتملت جميع خطوات المهمة.")
            val completed = snapshot(runId, RunStatus.COMPLETED, steps.size, steps.size, "اكتملت المهمة بنجاح.")
            onProgress(completed)
            completed
        }
    }

    suspend fun cancel(runId: String): Boolean {
        val run = dao.getAgentRun(runId) ?: return false
        if (run.status in TERMINAL_STATUSES) return false
        dao.updateAgentRunState(runId, RunStatus.CANCELLED.name.lowercase(), run.currentStep, System.currentTimeMillis(), "cancelled")
        audit(runId, run.projectId, "run_cancelled", "طُلب إلغاء المهمة.")
        return true
    }

    suspend fun resumableRuns(): List<AgentRunEntity> = dao.resumableAgentRuns()

    private suspend fun snapshot(runId: String, status: RunStatus, current: Int, total: Int, message: String) =
        ExecutionSnapshot(runId, status, current, total, message)

    private suspend fun audit(runId: String?, projectId: String?, type: String, summary: String, payload: Map<String, String> = emptyMap()) {
        dao.insertAuditEvent(
            AgentAuditEventEntity(
                runId = runId,
                projectId = projectId,
                eventType = type,
                summary = summary,
                payloadJson = JSONObject(payload).toString(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    companion object {
        private const val MAX_STEPS = 100
        private val KEY_PATTERN = Regex("[A-Za-z0-9_.-]{1,64}")
        private val TERMINAL_STATUSES = setOf("completed", "failed", "cancelled")
    }
}
