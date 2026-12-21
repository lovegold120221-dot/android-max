package com.maxos.app

import com.maxos.app.agent.ConfirmationBroker
import com.maxos.app.agent.FakePhone
import com.maxos.app.agent.Ledger
import com.maxos.app.agent.SafetyGuard
import com.maxos.app.agent.ToolCall
import com.maxos.app.agent.ToolRouter
import com.maxos.app.agent.ToolStatus
import com.maxos.app.audio.AudioIO
import com.maxos.app.brains.DirectModelClient
import com.maxos.app.brains.EncryptedProviderStore
import com.maxos.app.brains.ProviderId
import com.maxos.app.brains.ProviderSettings
import com.maxos.app.core.AgentState
import com.maxos.app.core.Captioner
import com.maxos.app.core.IdleEnder
import com.maxos.app.coworkers.ScreenDiff
import com.maxos.app.coworkers.ScreenFormatter
import com.maxos.app.coworkers.ScreenStateAnalyzer
import com.maxos.app.coworkers.UiNode
import com.maxos.app.live.LiveBackend
import com.maxos.app.live.LiveEvent
import com.maxos.app.live.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerformanceTargetsTest {

    private fun sample300NodeTree(tick: Int): UiNode {
        val children = List(299) { i ->
            UiNode(
                text = if (i == 0) "12:${(10 + (tick % 49))} PM" else "Item $i",
                clickable = i % 3 == 0,
                scrollable = i == 10,
                left = 0,
                top = i * 4,
                right = 1000,
                bottom = i * 4 + 40
            )
        }
        return UiNode(packageName = "com.example.feed", text = "Root", right = 1080, bottom = 2400, children = children)
    }

    private fun p95Ms(samplesNs: List<Long>): Double {
        val sorted = samplesNs.sorted()
        val idx = ((sorted.size - 1) * 0.95).toInt().coerceIn(0, sorted.lastIndex)
        return sorted[idx] / 1_000_000.0
    }

    private fun testStore(): EncryptedProviderStore {
        val keys = mutableMapOf<String, String>()
        val customKeys = mutableMapOf<String, String>()
        var configJson: String? = null
        var customProfilesJson: String? = null
        var freeOnly = false
        var fallbackJson: String? = null
        return EncryptedProviderStore(
            readKey = { keys[it] },
            writeKey = { id, key -> keys[id] = key },
            deleteKey = { keys.remove(it) },
            readConfig = { configJson },
            writeConfig = { configJson = it },
            readCustomProfiles = { customProfilesJson },
            writeCustomProfiles = { customProfilesJson = it },
            readCustomKey = { customKeys[it] },
            writeCustomKey = { id, key -> customKeys[id] = key },
            deleteCustomKey = { customKeys.remove(it) },
            readFreeOnly = { freeOnly },
            writeFreeOnly = { freeOnly = it },
            readFallbackOrder = { fallbackJson },
            writeFallbackOrder = { fallbackJson = it }
        )
    }

    @Test
    fun localScreenProcessingAndChangeDetectionMeetP95Target() {
        val baseRead = ScreenFormatter.format(sample300NodeTree(0))
        val durations = mutableListOf<Long>()
        var lastChangedCount = -1
        repeat(40) { i ->
            val t0 = System.nanoTime()
            val after = ScreenFormatter.format(sample300NodeTree(i + 1))
            val state = ScreenStateAnalyzer.analyze(after)
            val delta = ScreenDiff.compact(baseRead, after)
            lastChangedCount = delta.changed
            durations += System.nanoTime() - t0
            assertTrue(state.structuralHash != 0)
        }
        assertEquals(0, lastChangedCount)
        val p95 = p95Ms(durations)
        assertTrue("Expected P95 < 100 ms, was ${p95}ms", p95 < 100.0)
    }

    @Test
    fun localToolDispatchMeetsP95Target() = runTest(UnconfinedTestDispatcher()) {
        val phone = FakePhone()
        val guard = SafetyGuard(emptyList())
        var now = 1000L
        val router = ToolRouter(phone, guard, ConfirmationBroker(clock = { now }), Ledger({ now }), backgroundScope)
        val durations = mutableListOf<Long>()
        repeat(30) { i ->
            now += 10
            val t0 = System.nanoTime()
            val res = router.execute(ToolCall("c$i", "tap", buildJsonObject { put("target", "n1") }))
            durations += System.nanoTime() - t0
            assertEquals(ToolStatus.DONE, res.status)
        }
        val p95 = p95Ms(durations)
        assertTrue("Expected P95 tool dispatch < 100 ms, was ${p95}ms", p95 < 100.0)
    }

    @Test
    fun userInterruptionHandlingMeetsP95Target() = runTest(UnconfinedTestDispatcher()) {
        val flow = MutableSharedFlow<LiveEvent>(extraBufferCapacity = 32)
        var flushes = 0
        val audio = object : AudioIO {
            override val micFrames = MutableSharedFlow<ByteArray>()
            override val micLevel = MutableStateFlow(0f)
            override val speakerLevel = MutableStateFlow(0f)
            override var playbackRemainingMs = 120L
            override fun start() = Unit
            override fun stop() = Unit
            override fun play(pcm: ByteArray) = Unit
            override fun flush() {
                flushes++
            }
        }
        val backend = object : LiveBackend {
            override val events = flow
            override suspend fun connect() = Unit
            override fun sendAudio(pcm: ByteArray) = Unit
            override fun sendText(text: String, turnComplete: Boolean) = Unit
            override fun sendImage(jpeg: ByteArray) = Unit
            override fun sendToolResponse(id: String, name: String, response: JsonObject) = Unit
            override fun close() = Unit
        }
        val state = MutableStateFlow(AgentState())
        val mgr = SessionManager(backend, audio, state, Captioner(clock = { 0L }), IdleEnder(clock = { 0L }), backgroundScope)
        mgr.start()
        val durations = mutableListOf<Long>()
        repeat(20) {
            val t0 = System.nanoTime()
            flow.tryEmit(LiveEvent.Interrupted)
            durations += System.nanoTime() - t0
        }
        assertEquals(20, flushes)
        val p95 = p95Ms(durations)
        assertTrue("Expected P95 interruption flush < 250 ms, was ${p95}ms", p95 < 250.0)
        mgr.stop()
    }

    @Test
    fun modelDiscoveryCachePreventsRedundantNetworkCalls() = runBlocking {
        withTimeout(10_000) {
            val server = MockWebServer()
            server.enqueue(MockResponse.Builder().body("""{"data":[{"id":"gpt-4o-mini"}]}""").build())
            server.start()
            val okClient = OkHttpClient()
            try {
                val store = testStore()
                store.saveSettings(
                    ProviderId.OPENAI,
                    ProviderSettings(baseUrl = server.url("/v1").toString().trimEnd('/'))
                )
                store.setApiKey(ProviderId.OPENAI, "sk-cache-test")
                var now = 1_000_000L
                val client = DirectModelClient(okClient, store, clock = { now })

                val first = client.listModels(ProviderId.OPENAI)
                now += 10_000L
                val second = client.listModels(ProviderId.OPENAI)

                assertEquals(first.map { it.id }, second.map { it.id })
                assertEquals(1, server.requestCount)

                client.evictIdleConnections()
            } finally {
                okClient.dispatcher.executorService.shutdown()
                server.close()
            }
        }
    }
}
