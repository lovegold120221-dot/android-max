package com.maxos.app

import com.maxos.app.agent.ConfirmationBroker
import com.maxos.app.agent.EffectJournal
import com.maxos.app.agent.EffectStatus
import com.maxos.app.agent.FakePhone
import com.maxos.app.agent.Ledger
import com.maxos.app.agent.SafetyGuard
import com.maxos.app.agent.ToolCall
import com.maxos.app.agent.ToolRouter
import com.maxos.app.agent.ToolStatus
import com.maxos.app.brains.EncryptedProviderStore
import com.maxos.app.brains.ProviderId
import com.maxos.app.coworkers.ScreenFormatter
import com.maxos.app.coworkers.ScreenStateAnalyzer
import com.maxos.app.coworkers.UiNode
import com.maxos.app.storage.AgentSettings
import com.maxos.app.storage.ControlMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class RuntimeConditionsTest {

    @Test
    fun formatterAndAnalyzerHandleAllMajorUiTreeArchetypesAndOrientations() {
        val portraitTree = UiNode(
            packageName = "com.example.shop",
            text = "Shop",
            right = 1080,
            bottom = 2400,
            children = listOf(
                UiNode(className = "androidx.compose.ui.platform.ComposeView", text = "Header", right = 1080, bottom = 120),
                UiNode(className = "android.widget.Button", text = "Filter", clickable = true, right = 300, bottom = 220),
                UiNode(
                    className = "android.webkit.WebView",
                    desc = "Product WebView",
                    right = 1080,
                    bottom = 900,
                    children = listOf(
                        UiNode(className = "android.view.View", text = "Buy Now", clickable = true, right = 400, bottom = 700)
                    )
                ),
                UiNode(className = "android.widget.Spinner", text = "Quantity: 1", clickable = true, right = 400, bottom = 1000),
                UiNode(
                    className = "androidx.recyclerview.widget.RecyclerView",
                    scrollable = true,
                    right = 1080,
                    bottom = 2200,
                    children = List(5) {
                        UiNode(text = "Result $it", clickable = true, right = 1080, bottom = 1100 + it * 150)
                    }
                )
            )
        )
        val portraitRead = ScreenFormatter.format(portraitTree)
        assertTrue(portraitRead.index.values.any { it.text == "Filter" })
        assertTrue(portraitRead.index.values.any { it.text == "Buy Now" })

        val permissionDialog = UiNode(
            packageName = "com.google.android.permissioncontroller",
            className = "android.app.AlertDialog",
            text = "Allow Max OS to access camera?",
            right = 1080,
            bottom = 2400,
            children = listOf(
                UiNode(className = "android.widget.Button", text = "While using the app", clickable = true, right = 900, bottom = 1500),
                UiNode(className = "android.widget.Button", text = "Don't allow", clickable = true, right = 900, bottom = 1650)
            )
        )
        val dialogState = ScreenStateAnalyzer.analyze(ScreenFormatter.format(permissionDialog))
        assertTrue(dialogState.isDialog)
        assertNull(dialogState.dismissCandidate)

        val landscapeTree = portraitTree.copy(right = 2400, bottom = 1080)
        val landscapeRead = ScreenFormatter.format(landscapeTree)
        assertTrue(landscapeRead.text.contains("Filter"))
    }

    @Test
    fun effectJournalDetectsAndPreventsDuplicateExecutionAfterSimulatedRestart() = runTest(UnconfinedTestDispatcher()) {
        val ctx = RuntimeEnvironment.getApplication()
        EffectJournal.open(ctx).clear()
        val key = EffectJournal.keyFor("send_sms", mapOf("to" to "+15550100", "body" to "hi"))

        val firstJournal = EffectJournal.open(ctx)
        assertTrue(firstJournal.begin(key, "send_sms"))
        firstJournal.complete(key, "send_sms", EffectStatus.COMPLETED, "SMS dispatched")

        val restartedJournal = EffectJournal.open(ctx)
        val existing = restartedJournal.check(key)
        assertNotNull(existing)
        assertEquals(EffectStatus.COMPLETED, existing?.status)
        assertFalse(restartedJournal.begin(key, "send_sms"))

        val pendingKey = EffectJournal.keyFor("email_send", mapOf("to" to "a@b.c"))
        assertTrue(restartedJournal.begin(pendingKey, "email_send"))
        val afterRestart = EffectJournal.open(ctx)
        assertEquals(EffectStatus.PENDING, afterRestart.check(pendingKey)?.status)
        assertFalse(afterRestart.begin(pendingKey, "email_send"))
    }

    @Test
    fun scrollUntilRespectsBoundsAndNeverEntersInfiniteLoop() = runTest(UnconfinedTestDispatcher()) {
        val phone = FakePhone()
        phone.fields = mapOf("Found Item" to FakePhone.FakeField("Found Item"))
        val guard = SafetyGuard(emptyList())
        val router = ToolRouter(phone, guard, ConfirmationBroker(clock = { 1000L }), Ledger({ 1000L }), backgroundScope)

        val res = router.execute(
            ToolCall(
                "s1",
                "scroll_until",
                buildJsonObject {
                    put("text", "Missing Item")
                    put("direction", "down")
                    put("max", 4)
                }
            )
        )
        assertEquals(ToolStatus.FAILED, res.status)

        val clamped = router.execute(
            ToolCall(
                "s2",
                "scroll_until",
                buildJsonObject {
                    put("text", "Found Item")
                    put("direction", "down")
                    put("max", 999)
                }
            )
        )
        assertEquals(ToolStatus.DONE, clamped.status)
        assertTrue(phone.log.last().endsWith(" 10"))
    }

    @Test
    fun settingsAndProviderStorePersistRotateAndDeleteCredentialsCleanly() {
        val ctx = RuntimeEnvironment.getApplication()
        val settings1 = AgentSettings(ctx)
        settings1.controlMode = ControlMode.AUTONOMOUS
        settings1.onboarded = true
        settings1.powerInput = true
        val settings2 = AgentSettings(ctx)
        assertEquals(ControlMode.AUTONOMOUS, settings2.controlMode)
        assertTrue(settings2.onboarded)
        assertTrue(settings2.powerInput)

        val keys = mutableMapOf<String, String>()
        val customKeys = mutableMapOf<String, String>()
        var cfgJson: String? = null
        var customJson: String? = null
        var freeOnly = false
        var fallbackJson: String? = null
        val store1 = EncryptedProviderStore(
            readKey = { keys[it] },
            writeKey = { id, key -> keys[id] = key },
            deleteKey = { keys.remove(it) },
            readConfig = { cfgJson },
            writeConfig = { cfgJson = it },
            readCustomProfiles = { customJson },
            writeCustomProfiles = { customJson = it },
            readCustomKey = { customKeys[it] },
            writeCustomKey = { id, key -> customKeys[id] = key },
            deleteCustomKey = { customKeys.remove(it) },
            readFreeOnly = { freeOnly },
            writeFreeOnly = { freeOnly = it },
            readFallbackOrder = { fallbackJson },
            writeFallbackOrder = { fallbackJson = it }
        )
        store1.setApiKey(ProviderId.OPENAI, "sk-test-upgrade-persistence")
        store1.setFreeOnly(true)
        assertEquals("sk-test-upgrade-persistence", store1.apiKey(ProviderId.OPENAI))
        assertTrue(store1.freeOnly())

        store1.clearApiKey(ProviderId.OPENAI)
        assertNull(store1.apiKey(ProviderId.OPENAI))
    }
}
