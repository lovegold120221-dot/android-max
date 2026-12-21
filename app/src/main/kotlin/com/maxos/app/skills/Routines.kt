package com.maxos.app.skills

import com.maxos.app.agent.ToolResult
import com.maxos.app.agent.str
import com.maxos.app.storage.MemoryStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.putJsonArray

@Serializable
data class MacroStep(val tool: String, val args: Map<String, String> = emptyMap()) {
    /** Substitutes {{name}} placeholders with caller-supplied [params]. */
    fun bind(params: Map<String, String>): MacroStep {
        if (params.isEmpty()) return this
        return copy(
            args = args.mapValues { (_, v) ->
                PLACEHOLDER.replace(v) { m -> params[m.groupValues[1]] ?: m.value }
            }
        )
    }

    companion object {
        private val PLACEHOLDER = Regex("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*\\}\\}")
        fun placeholdersIn(steps: List<MacroStep>): Set<String> = steps.flatMap { s ->
            s.args.values.flatMap { v -> PLACEHOLDER.findAll(v).map { it.groupValues[1] }.toList() }
        }.toSet()
    }
}

@Serializable
data class Routine(
    val name: String,
    val steps: List<String>,
    val apps: Map<String, String> = emptyMap(),
    val actions: List<MacroStep> = emptyList()
)

class RoutineStore(private val load: (String) -> String?, private val save: (String, String?) -> Unit) {
    val all: List<Routine> get() = load(KEY)?.let { runCatching { Json.decodeFromString<List<Routine>>(it) }.getOrNull() }.orEmpty()

    fun find(name: String) = all.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun put(r: Routine) = write(all.filterNot { it.name.equals(r.name, ignoreCase = true) } + r)

    fun remove(name: String): Boolean {
        val left = all.filterNot { it.name.equals(name.trim(), ignoreCase = true) }
        return (left.size < all.size).also { write(left) }
    }

    private fun write(list: List<Routine>) = save(KEY, Json.encodeToString(list.takeLast(50)))

    private companion object {
        const val KEY = "routines"
    }
}

/** Something the user did while showing Max a task. */
data class Gesture(val app: String, val kind: Kind, val text: String = "") {
    enum class Kind { TAP, TYPE, SCROLL, PASSWORD, PRIVATE }
}

/** Turns what the user does on screen into both plain-English steps and deterministic [MacroStep]s. */
class TeachRecorder {
    private val gestures = ArrayList<Gesture>()

    @Synchronized
    fun add(g: Gesture) {
        val last = gestures.lastOrNull()
        if (last == g) return
        // Every keystroke reports the whole field, so only the latest text counts.
        if (g.kind == Gesture.Kind.TYPE && last?.kind == Gesture.Kind.TYPE && last.app == g.app) gestures.removeAt(gestures.lastIndex)
        if (gestures.size < MAX) gestures += g
    }

    @Synchronized
    fun steps(): List<String> {
        val out = ArrayList<String>()
        var app = ""
        for (g in gestures) {
            if (g.kind == Gesture.Kind.PRIVATE) {
                out += "Ask the user to do their part in ${g.app} (private app, not recorded)"
                app = ""
                continue
            }
            if (g.app != app) out += "Open ${g.app}"
            app = g.app
            when (g.kind) {
                Gesture.Kind.TAP -> if (g.text.isNotBlank()) out += "Tap \"${g.text.take(60)}\""
                Gesture.Kind.TYPE -> out += if (MemoryStore.isSecret(g.text)) "Ask the user what to type" else "Type \"${g.text.take(200)}\""
                Gesture.Kind.SCROLL -> out += "Scroll ${g.text.ifBlank { "down" }}"
                else -> out += "Ask the user to enter their password"
            }
        }
        return out.distinctConsecutive()
    }

    /** Compiles recorded gestures into guarded [MacroStep]s; skips private/password sequences safely. */
    @Synchronized
    fun macroSteps(): List<MacroStep> {
        if (gestures.any { it.kind == Gesture.Kind.PRIVATE || it.kind == Gesture.Kind.PASSWORD }) return emptyList()
        val out = ArrayList<MacroStep>()
        var app = ""
        for (g in gestures) {
            if (g.app != app && g.app.isNotBlank()) {
                out += MacroStep("open_app", mapOf("name" to g.app))
                app = g.app
            }
            when (g.kind) {
                Gesture.Kind.TAP -> if (g.text.isNotBlank()) out += MacroStep("tap", mapOf("target" to g.text.take(60)))

                Gesture.Kind.TYPE -> if (!MemoryStore.isSecret(g.text) && g.text.isNotBlank()) {
                    out += MacroStep("type_text", mapOf("text" to g.text.take(200)))
                }

                Gesture.Kind.SCROLL -> out += MacroStep("scroll", mapOf("direction" to g.text.ifBlank { "down" }))

                else -> return emptyList()
            }
        }
        return out.take(30)
    }

    private fun List<String>.distinctConsecutive() = filterIndexed { i, s -> i == 0 || this[i - 1] != s }

    companion object {
        private const val MAX = 60

        /** Non-null while the user is teaching; the accessibility service reports to it. */
        @Volatile
        var active: TeachRecorder? = null
    }
}

/** Named lists of steps (with optional deterministic macro replay and {{param}} templates), told or shown once and run by name. */
class RoutineSkill(
    private val store: RoutineStore,
    private val catalog: suspend () -> AppCatalog? = { null },
    private val runMacro: (suspend (List<MacroStep>) -> ToolResult)? = null,
    private val canWatch: () -> Boolean
) : Skill {
    override val tools = setOf("routine")

    override suspend fun prepare(tool: String, args: JsonObject, userSaid: (String) -> Boolean): Step {
        val action = args.str("action")
        if (action == "teach_start") return teach()
        if (action == "list") return Step.Result(listed("These are saved.", store.all.map { it.name }))
        val name = args.str("name")?.trim()?.take(60) ?: return failed("What is the routine called?")
        return when (action) {
            "save" -> save(
                name,
                (args["steps"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.take(300) }.filter { it.isNotEmpty() },
                parseActions(args["actions"] as? JsonArray)
            )

            "teach_stop" -> {
                val rec = TeachRecorder.active ?: return failed("Nobody was teaching. Use teach_start first.")
                val steps = rec.steps()
                val compiled = rec.macroSteps()
                TeachRecorder.active = null
                save(name, steps, compiled)
            }

            "delete" -> if (store.remove(name)) Step.Result(ToolResult.done("Deleted $name.")) else unknown(name)

            "run" -> {
                val r = store.find(name) ?: return unknown(name)
                val installed = catalog()
                if (installed != null) {
                    val missing = r.apps.entries.firstOrNull { !installed.isInstalled(it.value) }
                    if (missing != null) return failed("${missing.key} is missing. Ask the user to reinstall it or update this routine.")
                    val absent = openNames(r.steps).firstOrNull { it !in r.apps && installed.find(it).isEmpty() }
                    if (absent != null) return failed("$absent is missing. Check the app before running this routine.")
                }
                val params = (args["params"] as? JsonObject).orEmpty().mapNotNull { (k, v) ->
                    (v as? JsonPrimitive)?.contentOrNull?.let { k to it }
                }.toMap()
                if (params.values.any(MemoryStore::isSecret)) {
                    return Step.Result(ToolResult.blocked("Routine parameters can't contain passwords, codes or card numbers."))
                }
                val runner = runMacro
                if (r.actions.isNotEmpty() && runner != null) {
                    val bound = r.actions.map { it.bind(params) }
                    val missing = MacroStep.placeholdersIn(bound)
                    if (missing.isNotEmpty()) {
                        return failed("Missing routine parameters: ${missing.joinToString(", ")}.")
                    }
                    return Step.Run { runner(bound) }
                }
                val rendered = r.steps.map { step ->
                    params.entries.fold(step) { acc, (k, v) -> acc.replace("{{$k}}", v) }
                }
                Step.Result(listed("Now do these steps in order with your tools, then tell the user how it went. Normal safety rules apply.", rendered))
            }

            else -> failed("Unknown action.")
        }
    }

    private fun parseActions(arr: JsonArray?): List<MacroStep> = arr.orEmpty().mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val tool = obj.str("tool") ?: return@mapNotNull null
        val argMap = (obj["args"] as? JsonObject).orEmpty().mapNotNull { (k, v) ->
            (v as? JsonPrimitive)?.contentOrNull?.let { k to it }
        }.toMap()
        MacroStep(tool, argMap)
    }.take(30)

    private fun teach(): Step {
        if (!canWatch()) return failed("Phone control is off, so I can't see what the user does. They can describe the steps instead.")
        TeachRecorder.active = TeachRecorder()
        return Step.Result(ToolResult.done("Recording taps and typing. Ask the user to do the task and say when they're finished. Don't touch the phone meanwhile."))
    }

    private fun openNames(steps: List<String>) = steps.filter { it.startsWith("Open ", true) }.map { it.drop(5).trim().trimEnd('.') }

    private suspend fun save(name: String, steps: List<String>, actions: List<MacroStep> = emptyList()): Step {
        if (steps.isEmpty() && actions.isEmpty()) return failed("There are no steps to save.")
        if (steps.any(MemoryStore::isSecret) || actions.any { it.args.values.any(MemoryStore::isSecret) }) {
            return Step.Result(ToolResult.blocked("Steps can't contain passwords, codes or card numbers. Use \"ask the user\" for that step."))
        }
        val labels = steps.ifEmpty { actions.map { "${it.tool} ${it.args.values.joinToString(" ")}".trim() } }
        val installed = catalog()
        val packages = openNames(labels.take(30)).mapNotNull { label ->
            installed?.find(label)?.singleOrNull()?.let { label to it.packageName }
        }.toMap()
        store.put(Routine(name, labels.take(30), packages, actions))
        val tag = if (actions.isNotEmpty()) " (${actions.size} automated steps)" else ""
        return Step.Result(listed("Saved as $name$tag. Read the steps back briefly so the user can correct them.", labels.take(30)))
    }

    private fun unknown(name: String) = Step.Result(listed("No routine called $name. Saved ones are listed.", store.all.map { it.name }, ok = false))

    private fun listed(summary: String, items: List<String>, ok: Boolean = true): ToolResult {
        val data = buildJsonObject { putJsonArray("items") { items.forEach { add(it) } } }
        return if (ok) ToolResult.done(summary, data) else ToolResult.failed(summary, data)
    }
}
