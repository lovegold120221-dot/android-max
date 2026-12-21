package com.maxos.app.coworkers

import com.maxos.app.agent.ConfirmationBroker
import com.maxos.app.agent.FakePhone
import com.maxos.app.agent.Ledger
import com.maxos.app.agent.MacroRunner
import com.maxos.app.agent.ToolCall
import com.maxos.app.agent.ToolRouter
import com.maxos.app.agent.ToolStatus
import com.maxos.app.agent.realGuard
import com.maxos.app.core.AutomationMetrics
import com.maxos.app.skills.Gesture
import com.maxos.app.skills.MacroStep
import com.maxos.app.skills.TeachRecorder
import com.maxos.app.storage.AppMapStore
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationUpgradesTest {
    private fun node(
        text: String? = null,
        cls: String = "",
        id: String? = null,
        left: Int = 0,
        top: Int = 0,
        right: Int = 100,
        bottom: Int = 50,
        vararg kids: UiNode,
        edit: UiNode.() -> UiNode = { this }
    ) = UiNode(
        packageName = "com.example.shop",
        className = cls,
        text = text,
        viewId = id,
        left = left,
        top = top,
        right = right,
        bottom = bottom,
        children = kids.toList()
    ).edit()

    @Test fun semanticFlagsRenderOnlyWhenNonDefaultAndHidePasswordDetails() {
        val root = node(
            null,
            kids = arrayOf(
                node("Wi-Fi", cls = "android.widget.Switch") { copy(checkable = true, checked = true, stateDescription = "On", clickable = true) },
                node("Volume", cls = "android.widget.SeekBar") { copy(rangeValue = 6f, rangeMin = 0f, rangeMax = 10f) },
                node("Submit") { copy(clickable = true, enabled = false) },
                node("Details") { copy(heading = true) },
                node("Email", cls = "android.widget.EditText") { copy(editable = true, errorText = "Invalid email") },
                node("secret", cls = "android.widget.EditText") { copy(editable = true, password = true, stateDescription = "leak", errorText = "leak") }
            )
        )
        val r = ScreenFormatter.format(root)
        assertTrue(r.text.contains("switch \"Wi-Fi\" state=\"On\" clk chk"))
        assertTrue(r.text.contains("slider \"Volume\" val=6/10"))
        assertTrue(r.text.contains("btn \"Submit\" clk dis"))
        assertTrue(r.text.contains("txt \"Details\" hdr"))
        assertTrue(r.text.contains("err=\"Invalid email\""))
        assertFalse(r.text.contains("leak"))
        assertFalse(r.text.contains("secret"))
    }

    @Test fun targetMatcherResolvesSynonymsFuzzyTokensAndRebindsStaleIds() {
        val idx = ScreenFormatter.format(
            node(
                null,
                kids = arrayOf(
                    node("Hanap", id = "id/search_btn") { copy(clickable = true) },
                    node("Proceed to checkout") { copy(clickable = true) },
                    node("Item A", id = "id/row", top = 100, bottom = 150) { copy(clickable = true) },
                    node("Item A", id = "id/row", top = 400, bottom = 450) { copy(clickable = true) }
                )
            )
        ).index

        assertEquals("n1", (ScreenFormatter.resolve("search", idx) as Resolution.Found).id)
        assertEquals("n2", (ScreenFormatter.resolve("checkout proceed", idx) as Resolution.Found).id)
        assertEquals("n4", TargetMatcher.rebind(TargetSignature("id/row", "Item A", "", 50, 420, true), idx))
        assertEquals("n1", TargetMatcher.rebind(TargetSignature("id/search_btn", "Search", "", 0, 0, true), idx))
    }

    @Test fun stateAnalyzerSpotsSafeDialogsAndRefusesUnsafeOnes() {
        val promo = ScreenFormatter.format(
            node(null, kids = arrayOf(node("Try our new theme"), node("Not now") { copy(clickable = true) }))
        )
        val promoState = ScreenStateAnalyzer.analyze(promo)
        assertTrue(promoState.isDialog)
        assertNotNull(promoState.dismissCandidate)

        val perm = ScreenFormatter.format(
            node(null, kids = arrayOf(node("Allow camera permission?"), node("Not now") { copy(clickable = true) }))
        )
        val permState = ScreenStateAnalyzer.analyze(perm)
        assertNull(permState.dismissCandidate)

        val d1 = ScreenFormatter.format(node(null, kids = arrayOf(node("Unread 3 messages"))))
        val d2 = ScreenFormatter.format(node(null, kids = arrayOf(node("Unread 17 messages"))))
        assertEquals(ScreenStateAnalyzer.analyze(d1).structuralHash, ScreenStateAnalyzer.analyze(d2).structuralHash)
        assertNotEquals(d1.hash, d2.hash)
    }

    @Test fun screenDiffCompressesSmallChangesAndFallsBackOnAppSwitch() {
        val itemsBefore = Array(10) { node("Row $it") { copy(clickable = true) } }
        val itemsAfter = itemsBefore.copyOf().also { it[2] = node("Row 2 updated") { copy(clickable = true) } }
        val before = ScreenFormatter.format(node(null, kids = itemsBefore))
        val after = ScreenFormatter.format(node(null, kids = itemsAfter))
        val delta = ScreenDiff.compact(before, after)
        assertTrue(delta.usedDiff)
        assertTrue(delta.savedChars > 0)
        assertTrue(delta.text.contains("Row 2 updated"))

        val clockBefore = Array(10) { i -> if (i == 0) node("10:04 AM") else node("Row $i") { copy(clickable = true) } }
        val clockAfter = Array(10) { i -> if (i == 0) node("10:05 AM") else node("Row $i") { copy(clickable = true) } }
        val volatileDelta = ScreenDiff.compact(
            ScreenFormatter.format(node(null, kids = clockBefore)),
            ScreenFormatter.format(node(null, kids = clockAfter))
        )
        assertEquals("no visible change", ScreenDiff.summarize(volatileDelta))

        val otherApp = ScreenFormatter.format(UiNode(packageName = "com.other", children = itemsAfter.toList()))
        assertFalse(ScreenDiff.compact(before, otherApp).usedDiff)
    }

    @Test fun screenExtractorExtractsRowsPricesAndMasksSecrets() {
        val read = ScreenFormatter.format(
            node(
                null,
                kids = arrayOf(
                    node("Coffee", left = 0, top = 100, right = 200, bottom = 140),
                    node("₱120.00", left = 220, top = 100, right = 400, bottom = 140),
                    node("Your OTP code is 482910", left = 0, top = 200, right = 400, bottom = 240),
                    node("https://example.com/item", left = 0, top = 260, right = 400, bottom = 300),
                    node("Promo", left = 0, top = 320, right = 200, bottom = 360) { copy(checkable = true, checked = true) },
                    node("hunter2", left = 0, top = 380, right = 200, bottom = 420) { copy(editable = true, password = true) }
                )
            )
        )
        val prices = ScreenExtractor.extract(read, "prices").getOrThrow()
        assertEquals("₱120.00", prices["prices"]!!.jsonArray.first().jsonPrimitive.content)

        val numbers = ScreenExtractor.extract(read, "numbers").getOrThrow()
        assertFalse(numbers.toString().contains("482910"))

        val links = ScreenExtractor.extract(read, "links").getOrThrow()
        assertEquals("https://example.com/item", links["links"]!!.jsonArray.first().jsonPrimitive.content)

        val selected = ScreenExtractor.extract(read, "selected").getOrThrow()
        assertEquals(1, selected["count"]!!.jsonPrimitive.content.toInt())

        val fields = ScreenExtractor.extract(read, "fields").getOrThrow()
        assertFalse(fields.toString().contains("hunter2"))

        assertTrue(ScreenExtractor.extract(ScreenRead.SECURE, "items").isFailure)
    }

    @Test fun planTrackerHandlesCheckpointsSecretsAndCycles() {
        val tracker = PlanTracker()
        tracker.setPlan(listOf("Open app", "Search item", "Read price"))
        tracker.markDone(0)
        assertEquals("plan 1/3", tracker.checkpointLine())
        assertTrue(tracker.saveNote("price", "₱199"))
        assertFalse(tracker.saveNote("pin", "482910"))
        assertTrue(tracker.promptBlock().contains("₱199"))
        assertFalse(tracker.visitScreen(100))
        assertFalse(tracker.visitScreen(200))
        assertFalse(tracker.visitScreen(100))
        assertTrue(tracker.visitScreen(200))
        assertNotNull(tracker.recoveryHint())
    }

    @Test fun appMapStorePrefersHigherReliabilityRouteAndIncludesConfidence() {
        val disk = mutableMapOf<String, String?>()
        val maps = AppMapStore(disk::get, disk::set)
        val pkg = "com.example"
        val home = UiNode(text = "Home", clickable = true, right = 40, bottom = 40)
        val menu = UiNode(text = "Menu", clickable = true, right = 40, bottom = 40)
        val more = UiNode(text = "More", clickable = true, right = 40, bottom = 40)
        val search = UiNode(text = "Search", clickable = true, right = 40, bottom = 40)

        fun saveScreen(vararg n: UiNode) = ScreenFormatter.format(UiNode(packageName = pkg, children = n.toList())).let {
            maps.recordScreen(pkg, 1, it)!!
        }
        val a = saveScreen(home, menu, more)
        val b = saveScreen(search)
        val c = saveScreen(more, search)

        // Direct edge a->b failed twice; safer route a->b via repeated successes beats flaky edge.
        maps.recordTap(pkg, a, menu, b)
        maps.recordTap(pkg, a, menu, null)
        maps.recordTap(pkg, a, menu, null)
        repeat(5) { maps.recordTap(pkg, a, more, c) }
        val hint = maps.hint(pkg, a).orEmpty()
        assertTrue(hint.contains("more (100%)"))
        assertTrue(hint.contains("menu (33%)"))
    }

    @Test fun macroRunnerExecutesParameterizedStepsAndRespectsSafetyHolds() = runTest {
        val recorder = TeachRecorder()
        recorder.add(Gesture("Notes", Gesture.Kind.TAP, "New"))
        recorder.add(Gesture("Notes", Gesture.Kind.TYPE, "buy milk"))
        recorder.add(Gesture("Notes", Gesture.Kind.SCROLL, "down"))
        assertEquals(3, recorder.macroSteps().size - 1) // open_app + tap + type + scroll

        val phone = FakePhone()
        val clock = { testScheduler.currentTime }
        val router = ToolRouter(phone, realGuard(), ConfirmationBroker(clock), Ledger(clock), backgroundScope)
        val steps = listOf(
            MacroStep("open_app", mapOf("name" to "{{app}}")).bind(mapOf("app" to "Notes")),
            MacroStep("tap", mapOf("target" to "New"))
        )
        val r = MacroRunner.execute(steps) { tool, args -> router.operatorAct(tool, args) }
        assertEquals(ToolStatus.DONE, r.status)
        assertEquals(listOf("open Notes", "tap New"), phone.log)

        // Extract tool works end-to-end through ToolRouter.
        val extracted = router.execute(ToolCall("e1", "extract_screen", buildJsonObject { put("mode", "items") }))
        assertEquals(ToolStatus.DONE, extracted.status)
        assertTrue(extracted.data!!.jsonObject["items"]!!.jsonArray.isNotEmpty())
    }

    @Test fun automationMetricsTracksCountersAndSummary() {
        AutomationMetrics.reset()
        AutomationMetrics.recordAction(ok = true)
        AutomationMetrics.recordAction(ok = true, recovered = true)
        AutomationMetrics.recordAction(ok = false, blocked = true)
        AutomationMetrics.recordDiff(used = true, savedChars = 2048)
        AutomationMetrics.recordTaskCompleted()
        AutomationMetrics.recordMacroRun()

        val s = AutomationMetrics.snapshot.value
        assertEquals(3, s.actionsTotal)
        assertEquals(2, s.verifiedOk)
        assertEquals(1, s.recovered)
        assertEquals(1, s.blocked)
        assertEquals(66, s.successRatePercent)
        assertEquals("2/3 ok · 1 healed · 2KB saved", s.summaryLine())
    }
}
