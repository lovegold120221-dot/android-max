package com.maxos.app.code

import com.maxos.app.agent.ToolStatus
import com.maxos.app.skills.Step
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class Disk {
    var raw: String? = null
    fun get(): String? = raw
    fun set(v: String?) {
        raw = v
    }
}

class CodeTest {
    private fun args(json: String): JsonObject = Json.parseToJsonElement(json) as JsonObject

    private fun project(kind: String = "web", vararg files: Pair<String, String>) = CodeProject("p1", "demo", kind, files.map { CodeFile(it.first, it.second) }, 0)

    @Test
    fun projectStoreValidatesPathsAndPersists() {
        val disk = Disk()
        val store = CodeProjectStore(disk::get, disk::set) { 123L }
        val p = store.newProject("My App!", "web")
        assertEquals("My App", p.name)
        assertEquals(123L, p.updatedAt)
        val saved = store.save(
            p.copy(
                files = listOf(
                    CodeFile("index.html", "<h1>Hi</h1>"),
                    CodeFile("src/app.js", "console.log(1)"),
                    CodeFile("../escape.txt", "no"),
                    CodeFile("/abs.txt", "no"),
                    CodeFile("a//b.txt", "no"),
                    CodeFile("index.html", "duplicate")
                )
            )
        )
        assertEquals(listOf("index.html", "src/app.js"), saved.files.map { it.path })
        assertEquals("<h1>Hi</h1>", saved.files.first().content)
        assertEquals(saved.id, store.find("my app")?.id)
        assertEquals(saved.id, store.find(saved.id.uppercase())?.id)
        assertTrue(CodeProjectStore.validPath("a/b_c-1.txt"))
        assertFalse(CodeProjectStore.validPath(""))
        assertFalse(CodeProjectStore.validPath("a/./b"))
        assertFalse(CodeProjectStore.validPath("a\\b"))
        assertFalse(CodeProjectStore.validPath("a/.."))
        assertEquals("shell", CodeProjectStore.sanitizeKind(" Shell "))
        assertEquals("other", CodeProjectStore.sanitizeKind("ruby"))

        val many = (1..70).map { CodeFile("f$it.txt", "x") }
        assertEquals(CodeProjectStore.MAX_FILES, store.save(p.copy(files = many)).files.size)
        assertTrue(store.delete(saved.id))
        assertFalse(store.delete(saved.id))
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun replyParserExtractsJsonAndRejectsUnsafePaths() {
        val text = "Here you go:\n```json\n{\"mode\":\"merge\",\"files\":[{\"path\":\"index.html\",\"content\":\"<h1>ok</h1>\"},{\"path\":\"src/a.js\",\"content\":\"1\"}],\"delete\":[\"old.txt\"],\"summary\":\"Fixed\"}\n```"
        val reply = CodeReplyParser.parse(text)!!
        assertEquals("merge", reply.mode)
        assertEquals(listOf("index.html", "src/a.js"), reply.files.map { it.path })
        assertEquals(listOf("old.txt"), reply.delete)
        assertEquals("Fixed", reply.summary)

        assertNull(CodeReplyParser.parse("no json here"))
        assertNull(CodeReplyParser.parse("{\"files\":[{\"path\":\"../x\",\"content\":\"x\"}]}"))
        assertNull(CodeReplyParser.parse("{\"files\":[]}"))
        assertNull(CodeReplyParser.parse("{\"files\":[{\"path\":\"a.txt\",\"content\":\"x\"}],\"delete\":[\"/etc/passwd\"]}"))
        assertNull(CodeReplyParser.parse("{\"files\":[{\"path\":\"a.txt\",\"content\":\"" + "x".repeat(CodeProjectStore.MAX_FILE_CHARS + 1) + "\"}]}"))
        assertNotNull(CodeReplyParser.parse("""{"files":[{"path":"a.txt","content":"x"}],"mode":"weird"}"""))
    }

    @Test
    fun webRunnerBuildsVerifiesAndNotifies() = runTest {
        val disk = Disk()
        val store = CodeProjectStore(disk::get, disk::set) { 5L }
        val notes = ArrayList<String>()
        var prompts = 0
        val runner = CodeRunner(
            store = store,
            brain = { prompt ->
                prompts++
                assertTrue(prompt.contains("GOAL: landing page"))
                """{"files":[{"path":"index.html","content":"<link rel=stylesheet href=\"style.css\"><h1>Hi</h1>"},{"path":"style.css","content":"h1{color:red}"}],"summary":"Made a page"}"""
            },
            sandboxFor = { sandboxFor(it) },
            scope = this,
            notify = { notes += it }
        )
        val started = runner.start("landing page", null, "web")
        assertEquals(ToolStatus.IN_PROGRESS, started.status)
        val taskId = started.data!!["task_id"].toString().trim('"')
        advanceUntilIdle()
        val done = runner.status(taskId)
        assertEquals(ToolStatus.DONE, done.status)
        assertTrue(done.summary.contains("Made a page"))
        assertEquals(1, prompts)
        assertEquals(1, notes.size)
        assertTrue(notes.single().contains("done"))
        assertEquals(2, store.list().single().files.size)
        assertEquals(listOf("index.html", "style.css"), store.list().single().files.map { it.path })
    }

    @Test
    fun runnerRepairsAfterVerificationFailure() = runTest {
        val disk = Disk()
        val store = CodeProjectStore(disk::get, disk::set)
        var calls = 0
        val prompts = ArrayList<String>()
        val runner = CodeRunner(
            store = store,
            brain = { prompt ->
                prompts += prompt
                calls++
                if (calls == 1) {
                    """{"files":[{"path":"index.html","content":"<script src=\"missing.js\"></script>"},{"path":"app.js","content":"1"}]}"""
                } else {
                    """{"files":[{"path":"index.html","content":"<script src=\"app.js\"></script>"},{"path":"app.js","content":"1"}]}"""
                }
            },
            sandboxFor = { WebSandbox() },
            scope = this,
            maxAttempts = 3
        )
        val id = runner.start("page", null, "web").data!!["task_id"].toString().trim('"')
        advanceUntilIdle()
        val done = runner.status(id)
        assertEquals(ToolStatus.DONE, done.status)
        assertEquals(2, calls)
        assertTrue(prompts[1].contains("Missing local file"))
        assertTrue(prompts[1].contains("FEEDBACK"))
        assertEquals("2", done.data!!["attempts"].toString())
    }

    @Test
    fun runnerFailsAfterUnparseableRepliesAndVerifiesPythonStandalone() = runTest {
        val disk = Disk()
        val store = CodeProjectStore(disk::get, disk::set)
        var calls = 0
        val runner = CodeRunner(
            store = store,
            brain = {
                calls++
                "not json"
            },
            sandboxFor = { WebSandbox() },
            scope = this,
            maxAttempts = 2
        )
        val id = runner.start("x", null, "web").data!!["task_id"].toString().trim('"')
        advanceUntilIdle()
        val failed = runner.status(id)
        assertEquals(ToolStatus.FAILED, failed.status)
        assertEquals(2, calls)

        val py = CodeRunner(
            store = store,
            brain = { """{"files":[{"path":"main.py","content":"print(1 + 2)"}],"summary":"Printed sum"}""" },
            sandboxFor = { sandboxFor(it) },
            scope = this
        )
        val pyId = py.start("script", "py", "python").data!!["task_id"].toString().trim('"')
        advanceUntilIdle()
        val pyDone = py.status(pyId)
        assertEquals(ToolStatus.DONE, pyDone.status)
        assertTrue(pyDone.summary.contains("Printed sum"))
    }

    @Test
    fun runnerCanBeStoppedWhileThinking() = runTest {
        val gate = CompletableDeferred<String>()
        val disk = Disk()
        val store = CodeProjectStore(disk::get, disk::set)
        val notes = ArrayList<String>()
        val runner = CodeRunner(
            store = store,
            brain = { gate.await() },
            sandboxFor = { WebSandbox() },
            scope = this,
            notify = { notes += it }
        )
        val id = runner.start("slow", null, "web").data!!["task_id"].toString().trim('"')
        runCurrent()
        assertTrue(runner.running)
        val stopped = runner.stop(id)
        assertEquals(ToolStatus.DONE, stopped.status)
        val status = runner.status(id)
        assertEquals(ToolStatus.CANCELLED, status.status)
        assertFalse(runner.running)
        gate.complete("""{"files":[{"path":"index.html","content":"x"}]}""")
        advanceUntilIdle()
        assertEquals(ToolStatus.CANCELLED, runner.status(id).status)
        assertTrue(notes.isEmpty())
        assertEquals(ToolStatus.FAILED, runner.status("nope").status)
    }

    @Test
    fun scriptCommandsSplitArgsAndSelectTargets() {
        assertEquals(listOf("a", "b c", "q"), ScriptCommands.splitArgs("""a "b c" 'q'"""))
        val py = project("python", "lib/a.py" to "x = 1", "main.py" to "print(1)")
        assertEquals("main.py", ScriptCommands.selectTarget(py, null))
        assertEquals("lib/a.py", ScriptCommands.selectTarget(py, "lib/a.py"))
        val node = project("node", "index.js" to "console.log(1)")
        assertEquals("index.js", ScriptCommands.selectTarget(node, null))
    }

    @Test
    fun webSandboxAndStandaloneSandboxChecks() = runTest {
        val good = project(
            "web",
            "index.html" to "<link rel=\"stylesheet\" href=\"./a.css\"><a href=\"https://example.com\">x</a><img src=\"data:image/png;base64,xx\">",
            "a.css" to "x"
        )
        assertTrue(WebSandbox().verify(good).ok)
        assertFalse(WebSandbox().verify(project("web", "a.css" to "x")).ok)
        assertFalse(WebSandbox().verify(project("web", "index.html" to "   ")).ok)
        assertTrue(WebSandbox().verify(project("web", "index.html" to "<script src='missing.js'></script>")).output.contains("missing.js"))
        assertTrue(WebSandbox().verify(project("web", "index.html" to "<script src='/abs.js'></script>")).ok)
        assertFalse(WebSandbox().verify(project("web", "index.html" to "<script src='../evil.js'></script>")).ok)

        val pyOk = project("python", "main.py" to "print('ok')", "test_main.py" to "assert 1 == 1")
        assertTrue(StandaloneCodeSandbox("python").verify(pyOk).ok)
        assertTrue(StandaloneCodeSandbox("python").run(pyOk, null, "arg1").output.contains("main.py"))
        assertTrue(StandaloneCodeSandbox("python").test(pyOk).output.contains("test_main.py"))

        val badDelims = project("python", "main.py" to "print((1)")
        assertFalse(StandaloneCodeSandbox("python").verify(badDelims).ok)
        val missingExt = project("python", "readme.txt" to "hi")
        assertFalse(StandaloneCodeSandbox("python").verify(missingExt).ok)
        val badJson = project("node", "package.json" to "{broken", "index.js" to "console.log(1)")
        assertFalse(StandaloneCodeSandbox("node").verify(badJson).ok)
    }

    @Test
    fun zipContainsOnlyValidFilesInOrder() {
        val p = project("web", "b.txt" to "B", "../evil" to "x", "a.txt" to "A")
        val zip = CodeZip.zip(p)
        val names = ArrayList<String>()
        val content = HashMap<String, String>()
        ZipInputStream(zip.inputStream()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                names += e.name
                content[e.name] = z.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertEquals(listOf("a.txt", "b.txt"), names)
        assertEquals("A", content["a.txt"])
        assertEquals("B", content["b.txt"])
    }

    @Test
    fun codeSkillCoversToolsAskHoldsShowAndExport() = runTest {
        CodeHolder.clear()
        val disk = Disk()
        val store = CodeProjectStore(disk::get, disk::set)
        store.save(project("web", "index.html" to "<h1>Hi</h1>"))
        val opened = ArrayList<String>()
        val exported = ArrayList<String>()
        var shared = false
        val runner = CodeRunner(
            store = store,
            brain = { """{"files":[{"path":"index.html","content":"<h1>New</h1>"}],"summary":"ok"}""" },
            sandboxFor = { WebSandbox() },
            scope = this
        )
        val skill = CodeSkill(
            runner = runner,
            store = store,
            export = {
                exported += it.name
                "/tmp/${it.name}.zip"
            },
            share = {
                shared = true
                true
            },
            openScreen = { opened += "open" }
        )
        assertEquals(setOf("code_task", "code_run", "code_test", "code_status", "code_stop", "code_show", "code_export"), skill.tools)

        val badKind = skill.prepare("code_task", args("""{"goal":"x","kind":"cobol"}"""), { false })
        assertEquals(ToolStatus.FAILED, (badKind as Step.Result).result.status)
        val missingGoal = skill.prepare("code_task", args("""{}"""), { false })
        assertTrue((missingGoal as Step.Result).result.summary.contains("goal"))

        val started = skill.prepare("code_task", args("""{"goal":"edit page","project":"demo","kind":"web"}"""), { false })
        val taskId = (started as Step.Result).result.data!!["task_id"].toString().trim('"')
        advanceUntilIdle()
        val status = skill.prepare("code_status", args("""{"task_id":"$taskId"}"""), { false })
        assertEquals(ToolStatus.DONE, (status as Step.Result).result.status)

        val ask = skill.prepare("code_run", args("""{"project":"demo"}"""), { false })
        assertTrue(ask is Step.Ask)
        val runResult = (ask as Step.Ask).run()
        assertEquals(ToolStatus.DONE, runResult.status)
        assertTrue(runResult.summary.contains("Ran"))
        assertTrue(opened.contains("open"))
        assertTrue(CodeHolder.consumeOpenRequest())
        assertFalse(CodeHolder.consumeOpenRequest())
        val attached = ArrayList<CodeHolder.Request>()
        CodeHolder.attach { attached += it }
        CodeHolder.preview("p1")
        assertTrue(attached.any { it.projectId == "p1" && it.preview })
        assertEquals(1, opened.size)
        CodeHolder.detach()

        val test = skill.prepare("code_test", args("""{"project":"demo"}"""), { false }) as Step.Ask
        assertEquals(ToolStatus.DONE, test.run().status)

        val shown = skill.prepare("code_show", args("""{"project":"demo","file":"index.html","line":1}"""), { false }) as Step.Result
        assertEquals(ToolStatus.DONE, shown.result.status)
        assertTrue(opened.size >= 2)
        val requests = ArrayList<CodeHolder.Request>()
        CodeHolder.attach { requests += it }
        assertEquals("p1", requests.last().projectId)
        assertFalse(requests.last().preview)

        val exportZip = skill.prepare("code_export", args("""{"project":"demo","to":"zip"}"""), { false }) as Step.Result
        assertEquals(ToolStatus.DONE, exportZip.result.status)
        assertEquals(listOf("demo"), exported)
        val exportShare = skill.prepare("code_export", args("""{"project":"demo","to":"share"}"""), { false }) as Step.Result
        assertEquals(ToolStatus.DONE, exportShare.result.status)
        assertTrue(shared)
        assertEquals(ToolStatus.FAILED, (skill.prepare("code_export", args("""{"project":"demo","to":"email"}"""), { false }) as Step.Result).result.status)

        assertEquals(ToolStatus.FAILED, (skill.prepare("code_run", args("""{"project":"nope"}"""), { false }) as Step.Result).result.status)
        assertEquals(ToolStatus.FAILED, (skill.prepare("code_run", args("""{"project":"demo","sandbox":"ruby"}"""), { false }) as Step.Result).result.status)
        assertEquals(ToolStatus.FAILED, (skill.prepare("code_run", args("""{"project":"demo","file":"missing.js"}"""), { false }) as Step.Result).result.status)
        val stopped = skill.prepare("code_stop", args("""{"task_id":"$taskId"}"""), { false }) as Step.Result
        assertEquals(ToolStatus.DONE, stopped.result.status)
        assertEquals(ToolStatus.FAILED, (skill.prepare("unknown", args("{}"), { false }) as Step.Result).result.status)
        CodeHolder.clear()
    }
}
