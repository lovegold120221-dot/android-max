package com.maxos.app.skills

import com.maxos.app.agent.ToolResult
import kotlinx.serialization.json.JsonObject

/** A group of tools that work through Android APIs instead of the screen. */
interface Skill {
    val tools: Set<String>

    /** Checks and resolves the request without doing it. [userSaid] tells whether the user spoke a text recently. */
    suspend fun prepare(tool: String, args: JsonObject, userSaid: (String) -> Boolean): Step
}

sealed interface Step {
    /** Finished, or impossible. */
    data class Result(val result: ToolResult) : Step

    /** Safe to run right away. */
    class Run(val run: suspend () -> ToolResult) : Step

    /**
     * Reaches other people, so the user is asked first. [always] holds even in full control: it marks
     * things a trick on the screen would try, such as texting a code or an unknown number.
     */
    class Ask(val question: String, val always: Boolean = false, val run: suspend () -> ToolResult) : Step
}

/** Thrown when Android hasn't granted what a skill needs. */
class NeedsAccess(val what: String) : Exception(what)

fun failed(why: String) = Step.Result(ToolResult.failed(why))
