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

class GatewayTest {
    private val disk = mutableMapOf<String, String?>()
    private var now = 1_000L
    private lateinit var server: MockWebServer
    private lateinit var store: InMemoryProviderStore

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
        store = InMemoryProviderStore()
    }

    @After fun tearDown() = server.close()

    private fun setupOpenRouter(key: String = "sk-or-test"): DirectModelRouter {
        store.setApiKey(ProviderId.OPENROUTER, key)
        store.saveSettings(
            ProviderId.OPENROUTER,
            ProviderSettings(enabled = true, baseUrl = server.url("/v1").toString(), defaultModel = "")
        )
        return DirectModelRouter(
            client = DirectModelClient(OkHttpClient(), store),
            store = store,
            checklist = ApprovalChecklist(disk::get, disk::set),
            roles = ModelRoles(disk::get, disk::set),
            loadCache = { disk["cache"] },
            saveCache = { disk["cache"] = it },
            clock = { now },
            cooldownMs = 1_000L,
            maxSwitches = 5
        )
    }

    @Test fun unknownPriceIsTreatedAsPaidAndCapabilitiesParsed() = runTest {
        server.enqueue(
            MockResponse(
                body = """{"data":[
                    {"id":"no-price"},
                    {"id":"zero","pricing":{"prompt":"0","completion":"0"}},
                    {"id":"vision","pricing":{"prompt":"0.000001","completion":"0.000002"},"architecture":{"input_modalities":["text","image"]},"supported_parameters":[],"context_length":64000}
                ]}"""
            )
        )
        val router = setupOpenRouter()
        val models = router.refreshModels().models
        val unknown = models.first { it.id == "openrouter:no-price" }
        assertFalse(unknown.free)
        assertTrue(unknown.unknownPrice)
        val zero = models.first { it.id == "openrouter:zero" }
        assertTrue(zero.free)
        assertFalse(zero.unknownPrice)
        val vision = models.first { it.id == "openrouter:vision" }
        assertEquals(3.0, vision.pricePerMillion, 0.001)
        assertTrue(vision.capabilities!!.vision)
        assertEquals(64_000, vision.capabilities!!.maxContext)
        assertFalse(ApprovalChecklist(disk::get, disk::set).isApproved(unknown))
    }

    @Test fun roleRoutingRespectsApprovalCapabilityAndSelection() {
        val checklist = ApprovalChecklist(disk::get, disk::set)
        val roles = ModelRoles(disk::get, disk::set)
        val freeTool = ModelInfo("openrouter:text-free", "openrouter", true, 0.0, capabilities = Capabilities(tools = true, vision = false, json = true))
        val visionFree = ModelInfo("openrouter:vision-free", "openrouter", true, 0.0, capabilities = Capabilities(tools = false, vision = true, json = true))
        val paidTool = ModelInfo("openai:paid", "openai", false, 4.0, capabilities = Capabilities(tools = true, vision = true, json = true))
        val all = listOf(freeTool, visionFree, paidTool)

        assertEquals("openrouter:text-free", RoleRouting.pick(BrainRole.OPERATOR, all, checklist, roles)?.id)
        assertEquals("openrouter:vision-free", RoleRouting.pick(BrainRole.VISION, all, checklist, roles)?.id)
        roles.set(BrainRole.OPERATOR, "openai:paid")
        assertEquals("openrouter:text-free", RoleRouting.pick(BrainRole.OPERATOR, all, checklist, roles)?.id)
        checklist.approve("openai:paid")
        assertEquals("openai:paid", RoleRouting.pick(BrainRole.OPERATOR, all, checklist, roles)?.id)
        checklist.revoke("openai:paid")
        roles.set(BrainRole.OPERATOR, null)
        assertFalse(checklist.isApproved(paidTool))
    }

    @Test fun routerCachesRefreshesAndFallsBackAcrossFailures() = runTest {
        val router = setupOpenRouter()
        server.enqueue(MockResponse(body = """{"data":[{"id":"free:free","pricing":{"prompt":"0","completion":"0"}}]}"""))
        val first = router.refreshModels()
        assertTrue(first.errors.isEmpty())
        assertTrue(first.models.any { it.id == "openrouter:free:free" })

        server.enqueue(MockResponse(code = 500, body = "server error"))
        val fallback = router.refreshModels()
        assertTrue(fallback.errors.containsKey(ProviderId.OPENROUTER))
        assertTrue(fallback.models.any { it.id == "openrouter:free:free" })
    }
}

private class InMemoryProviderStore : ProviderStore {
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
