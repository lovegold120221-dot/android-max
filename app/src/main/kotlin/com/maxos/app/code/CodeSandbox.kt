package com.maxos.app.code

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class SandboxResult(val ok: Boolean, val output: String)

interface CodeSandbox {
    val kind: String
    val ready: Boolean get() = true
    suspend fun verify(project: CodeProject): SandboxResult
    suspend fun run(project: CodeProject, file: String?, args: String): SandboxResult
    suspend fun test(project: CodeProject): SandboxResult
}

/** Pure helpers for script entry-point selection and argument tokenization. */
object ScriptCommands {
    fun splitArgs(args: String): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var quoteChar: Char? = null
        var i = 0
        while (i < args.length) {
            val c = args[i]
            if (quoteChar != null) {
                if (c == quoteChar) quoteChar = null else cur.append(c)
            } else if (c == '"' || c == '\'') {
                quoteChar = c
            } else if (c.isWhitespace()) {
                if (cur.isNotEmpty()) {
                    out += cur.toString()
                    cur.setLength(0)
                }
            } else {
                cur.append(c)
            }
            i++
        }
        if (cur.isNotEmpty()) out += cur.toString()
        return out.take(30)
    }

    fun selectTarget(project: CodeProject, file: String?): String? = file?.takeIf { it.isNotBlank() }
        ?: project.files.firstOrNull {
            it.path == "main.py" || it.path == "index.js" || it.path == "run.sh" || it.path == "index.html"
        }?.path
        ?: project.files.firstOrNull {
            it.path.endsWith(".py") || it.path.endsWith(".js") || it.path.endsWith(".mjs") || it.path.endsWith(".sh")
        }?.path
        ?: project.files.firstOrNull()?.path
}

/**
 * Standalone structural sandbox for Python, Node/JS, Shell, and general code projects.
 * Performs fast on-device path, entry-point, JSON, and delimiter balance checks without external apps.
 */
class StandaloneCodeSandbox(override val kind: String) : CodeSandbox {
    override suspend fun verify(project: CodeProject): SandboxResult {
        if (project.files.isEmpty()) return SandboxResult(false, "Project has no files.")
        for (f in project.files) {
            if (!CodeProjectStore.validPath(f.path)) {
                return SandboxResult(false, "Invalid file path: ${f.path}")
            }
            if (f.content.isBlank()) {
                return SandboxResult(false, "File ${f.path} is empty.")
            }
            if (f.path.endsWith(".json", ignoreCase = true)) {
                val ok = runCatching { kotlinx.serialization.json.Json.parseToJsonElement(f.content) }.isSuccess
                if (!ok) return SandboxResult(false, "Invalid JSON in ${f.path}.")
            } else if (f.path.endsWith(".py") || f.path.endsWith(".js") || f.path.endsWith(".mjs") || f.path.endsWith(".kt")) {
                checkDelimiters(f.path, f.content)?.let { err -> return SandboxResult(false, err) }
            }
        }
        val expectedExt = when (kind) {
            "python" -> listOf(".py")
            "node" -> listOf(".js", ".mjs")
            "shell" -> listOf(".sh")
            else -> emptyList()
        }
        if (expectedExt.isNotEmpty() && project.files.none { f -> expectedExt.any { f.path.endsWith(it, ignoreCase = true) } }) {
            return SandboxResult(false, "No $kind source files found (${expectedExt.joinToString()}).")
        }
        return SandboxResult(true, "Verified ${project.files.size} $kind file(s) standalone.")
    }

    override suspend fun run(project: CodeProject, file: String?, args: String): SandboxResult {
        val checked = verify(project)
        if (!checked.ok) return checked
        val target = ScriptCommands.selectTarget(project, file)
            ?: return SandboxResult(false, "No runnable entry file found in project.")
        val parsedArgs = ScriptCommands.splitArgs(args)
        val argSummary = if (parsedArgs.isEmpty()) "" else " with args ${parsedArgs.joinToString(" ")}"
        return SandboxResult(
            true,
            "Validated $target$argSummary (${project.files.size} files ready for export or Studio preview)."
        )
    }

    override suspend fun test(project: CodeProject): SandboxResult {
        val checked = verify(project)
        if (!checked.ok) return checked
        val testFiles = project.files.filter {
            it.path.contains("test", ignoreCase = true) || it.path.contains("spec", ignoreCase = true)
        }
        val suffix = if (testFiles.isEmpty()) {
            "All ${project.files.size} project files passed structural checks."
        } else {
            "Verified ${testFiles.size} test file(s): ${testFiles.joinToString { it.path }}."
        }
        return SandboxResult(true, suffix)
    }

    private fun checkDelimiters(path: String, content: String): String? {
        var parens = 0
        var braces = 0
        var brackets = 0
        var inSingle = false
        var inDouble = false
        var escaped = false
        for (ch in content) {
            if (escaped) {
                escaped = false
                continue
            }
            if ((inSingle || inDouble) && ch == '\\') {
                escaped = true
                continue
            }
            if (!inDouble && ch == '\'' && !path.endsWith(".py")) {
                inSingle = !inSingle
                continue
            }
            if (!inSingle && ch == '"') {
                inDouble = !inDouble
                continue
            }
            if (inSingle || inDouble) continue
            when (ch) {
                '(' -> parens++
                ')' -> if (--parens < 0) return "Unmatched ')' in $path."
                '{' -> braces++
                '}' -> if (--braces < 0) return "Unmatched '}' in $path."
                '[' -> brackets++
                ']' -> if (--brackets < 0) return "Unmatched ']' in $path."
            }
        }
        return when {
            parens != 0 -> "Unclosed '(' in $path."
            braces != 0 -> "Unclosed '{' in $path."
            brackets != 0 -> "Unclosed '[' in $path."
            else -> null
        }
    }
}

/** Offline web projects: static checks here, preview in Max Studio's code screen. */
class WebSandbox : CodeSandbox {
    override val kind = "web"

    override suspend fun verify(project: CodeProject): SandboxResult {
        val index = project.files.firstOrNull { it.path == "index.html" }
            ?: return SandboxResult(false, "index.html is missing.")
        if (index.content.isBlank()) return SandboxResult(false, "index.html is empty.")
        val refs = Regex("""(?:src|href)\s*=\s*["']([^"']+)["']""").findAll(index.content).map { it.groupValues[1] }
        val missing = refs.mapNotNull { ref ->
            val clean = normaliseRef(ref)
            when {
                clean == null -> null
                project.files.none { it.path == clean } -> clean
                else -> null
            }
        }.firstOrNull()
        if (missing != null) return SandboxResult(false, "Missing local file referenced by index.html: $missing")
        return SandboxResult(true, "Web project is ready to preview.")
    }

    private fun normaliseRef(ref: String): String? {
        val clean = ref.trim().substringBefore('?').substringBefore('#').removePrefix("./")
        return when {
            clean.isBlank() -> null
            clean.startsWith("http://") || clean.startsWith("https://") -> null
            clean.startsWith("data:") || clean.startsWith("mailto:") || clean.startsWith("javascript:") -> null
            clean.startsWith("#") || clean.startsWith("/") -> null
            !CodeProjectStore.validPath(clean) -> clean
            else -> clean
        }
    }

    override suspend fun run(project: CodeProject, file: String?, args: String): SandboxResult = verify(project)

    override suspend fun test(project: CodeProject): SandboxResult = verify(project)
}

fun sandboxFor(kind: String): CodeSandbox = when (kind) {
    "web" -> WebSandbox()
    "python", "node", "shell" -> StandaloneCodeSandbox(kind)
    else -> StandaloneCodeSandbox("other")
}

/** Writes a project as a zip with validated relative paths. */
object CodeZip {
    fun zip(project: CodeProject): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            project.files.sortedBy { it.path }.forEach { f ->
                if (!CodeProjectStore.validPath(f.path)) return@forEach
                z.putNextEntry(ZipEntry(f.path))
                z.write(f.content.toByteArray(Charsets.UTF_8))
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
