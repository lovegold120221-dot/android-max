package com.maxos.app.brains

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BrainsTest {
    private val disk = mutableMapOf<String, String?>()
    private var now = 1_000L
    private val free = ModelInfo("openrouter:free-1", "openrouter", true, 0.0)
    private val paid = ModelInfo("openai:paid-1", "openai", false, 5.0)

    @Test fun paidModelsAreUnapprovedByDefault() {
        val list = ApprovalChecklist(disk::get, disk::set)
        assertTrue(list.isApproved(free))
        assertFalse(list.isApproved(paid))
        list.approve("openai:paid-1")
        assertTrue(list.isApproved(paid))
        list.setAutoFree(false)
        assertFalse(list.isApproved(free))
    }

    @Test fun rotationDetectsQuotaAndCapsSwitches() {
        val rotator = ModelRotator({ listOf(free, paid) }, { now }, cooldownMs = 1_000)
        assertTrue(rotator.isQuotaError(429, ""))
        assertTrue(rotator.isQuotaError(200, "free tier daily cap"))
        assertFalse(rotator.isQuotaError(200, "ok"))
        assertEquals("openai:paid-1", rotator.nextAfter("openrouter:free-1 quota")?.id)
        assertTrue(rotator.cooldowns().containsKey("openrouter:free-1"))
        now += 1_001
        assertEquals("openrouter:free-1", rotator.ready().first().id)
        repeat(5) { rotator.noteSwitch() }
        assertFalse(rotator.canSwitch())
    }

    private lateinit var server: MockWebServer

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After fun tearDown() = server.close()

    @Test fun openAiCompatModelsAndChatUseBearerHeader() = runTest {
        val store = FakeBrainStore()
        store.setApiKey(ProviderId.OPENAI, "sk-test")
        store.saveSettings(ProviderId.OPENAI, ProviderSettings(enabled = true, baseUrl = server.url("/v1").toString(), defaultModel = "m1"))
        val client = DirectModelClient(OkHttpClient(), store)

        server.enqueue(MockResponse(body = """{"data":[{"id":"m1"},{"id":"m2"}]}"""))
        val models = client.listModels(ProviderId.OPENAI)
        assertEquals(2, models.size)
        assertEquals("Bearer sk-test", server.takeRequest().headers["Authorization"])

        server.enqueue(MockResponse(body = """{"choices":[{"message":{"content":"answer"}}]}"""))
        assertEquals("answer", client.chat(ProviderId.OPENAI, "openai:m1", "hello"))
        val req = server.takeRequest()
        assertTrue(req.url.encodedPath.endsWith("/chat/completions"))
        assertTrue(req.body!!.utf8().contains("m1"))
    }
}

private class FakeBrainStore : ProviderStore {
    private val keys = HashMap<String, String>()
    private val configs = HashMap<ProviderId, ProviderSettings>()

    override fun apiKey(provider: ProviderId): String? = keys[provider.key]
    override fun setApiKey(provider: ProviderId, key: String) {
        keys[provider.key] = key
    }
    override fun clearApiKey(provider: ProviderId) {
        keys.remove(provider.key)
    }
    override fun settings(provider: ProviderId): ProviderSettings = configs[provider] ?: ProviderSettings()
    override fun saveSettings(provider: ProviderId, settings: ProviderSettings) {
        configs[provider] = settings
    }
}
