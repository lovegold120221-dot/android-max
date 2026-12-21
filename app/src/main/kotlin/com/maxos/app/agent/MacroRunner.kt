package com.maxos.app.agent

import com.maxos.app.core.AutomationMetrics
import com.maxos.app.skills.MacroStep
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Executes compiled [MacroStep] sequences deterministically through [runStep].
 * Every single step passes through [SafetyGuard] and [ConfirmationBroker] — macros never bypass safety.
 */
object MacroRunner {
    suspend fun execute(
        steps: List<MacroStep>,
        runStep: suspend (tool: String, args: JsonObject) -> ToolResult
    ): ToolResult {
        if (steps.isEmpty()) return ToolResult.failed("No automated steps in this routine.")
        AutomationMetrics.recordMacroRun()
        val results = ArrayList<JsonObject>()
        for ((index, step) in steps.withIndex()) {
            currentCoroutineContext().ensureActive()
            if (step.tool !in ALLOWED) {
                return ToolResult.blocked("Routine step ${index + 1} uses unsupported tool ${step.tool}.")
            }
            val args = JsonObject(step.args.mapValues { (_, v) -> JsonPrimitive(v) })
            val r = runStep(step.tool, args)
            results += buildJsonObject {
                put("step", index + 1)
                put("tool", step.tool)
                put("status", r.status.wire)
                put("summary", r.summary.take(120))
            }
            if (r.status == ToolStatus.NEEDS_CONFIRMATION) {
                return ToolResult(
                    ToolStatus.NEEDS_CONFIRMATION,
                    "${r.summary} (Paused at routine step ${index + 1} of ${steps.size}.)",
                    buildJsonObject {
                        r.data?.forEach { (k, v) -> put(k, v) }
                        putJsonArray("results") { results.forEach { add(it) } }
                    },
                    r.screenAfter
                )
            }
            if (r.status != ToolStatus.DONE) {
                val remaining = steps.drop(index).map { "${it.tool} ${it.args.values.joinToString(" ")}".trim() }
                return ToolResult(
                    r.status,
                    "Routine stopped at step ${index + 1} of ${steps.size}: ${r.summary}",
                    buildJsonObject {
                        putJsonArray("results") { results.forEach { add(it) } }
                        putJsonArray("remaining") { remaining.forEach { add(JsonPrimitive(it)) } }
                    },
                    r.screenAfter
                )
            }
        }
        return ToolResult.done(
            "Ran ${steps.size} routine steps.",
            buildJsonObject { putJsonArray("results") { results.forEach { add(it) } } }
        )
    }

    private val ALLOWED = ToolRouter.STEP_TOOLS + setOf("fill_form", "navigate_app", "extract_screen")
}
