package com.maxos.app.brains

import java.util.Base64
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DirectProvidersTest {
    private lateinit var server: MockWebServer
    private val keys = mutableMapOf<String, String>()
    private val customKeys = mutableMapOf<String, String>()
    private var configJson: String? = null
    private var customProfilesJson: String? = null
    private var freeOnlyFlag = false
    private var fallbackOrderJson: String? = null
    private val prefs = mutableMapOf<String, String?>()
    private var cache: String? = null
    private var now = 1_000L

    private fun store() = EncryptedProviderStore(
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
        readFreeOnly = { freeOnlyFlag },
        writeFreeOnly = { freeOnlyFlag = it },
        readFallbackOrder = { fallbackOrderJson },
        writeFallbackOrder = { fallbackOrderJson = it }
    )

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After fun tearDown() = server.close()

    private fun baseUrl() = server.url("/v1").toString().trimEnd('/')

    @Test fun allFifteenProviderPresetsExistAndNormalizeUrls() {
        val ids = ProviderId.entries.toSet()
        assertTrue(ProviderId.OPENROUTER in ids)
        assertTrue(ProviderId.OPENAI in ids)
        assertTrue(ProviderId.GEMINI in ids)
        assertTrue(ProviderId.ANTHROPIC in ids)
        assertTrue(ProviderId.GROK in ids)
        assertTrue(ProviderId.GROQ in ids)
        assertTrue(ProviderId.DEEPSEEK in ids)
        assertTrue(ProviderId.MISTRAL in ids)
        assertTrue(ProviderId.QWEN in ids)
        assertTrue(ProviderId.MOONSHOT in ids)
        assertTrue(ProviderId.ZAI in ids)
        assertTrue(ProviderId.MINIMAX in ids)
        assertTrue(ProviderId.MOSS in ids)
        assertTrue(ProviderId.MAX_LIVE in ids)
        assertTrue(ProviderId.CUSTOM in ids)
        assertEquals(15, ids.size)

        assertEquals("https://api.openai.com/v1", ProviderStore.normalizeBaseUrl("https://api.openai.com/v1/"))
        assertEquals("https://api.openai.com/v1", ProviderStore.normalizeBaseUrl("https://api.openai.com/v1/chat/completions"))
        assertEquals("https://api.openai.com/v1", ProviderStore.normalizeBaseUrl("https://api.openai.com/v1/responses"))
        assertEquals("https://api.anthropic.com/v1", ProviderStore.normalizeBaseUrl("https://api.anthropic.com/v1/messages"))
        assertEquals("https://openrouter.ai/api/v1", ProviderStore.normalizeBaseUrl("https://openrouter.ai/api/v1/models"))
        assertEquals(ProviderId.OPENAI to "gpt-4o", ProviderStore.parseQualified("openai:gpt-4o"))
        assertEquals("gpt-4o", ProviderStore.displayModelId("openai:gpt-4o"))
        assertEquals("my-local-model", ProviderStore.displayModelId("profile_lan1:my-local-model"))
        assertTrue(QwenRegion.entries.size == 3)
        assertTrue(RemoteEndpointPreset.entries.size >= 6)
    }

    @Test fun hostGuardEnforcesHttpsAndBlocksCredentialQueries() {
        assertTrue(ProviderStore.isSafeBaseUrl("https://api.openai.com/v1"))
        assertTrue(ProviderStore.isSafeBaseUrl("http://127.0.0.1:11434/v1"))
        assertTrue(ProviderStore.isSafeBaseUrl("http://10.0.2.2:1234/v1"))
        assertTrue(ProviderStore.isSafeBaseUrl("http://192.168.1.44:8000/v1"))
        assertTrue(ProviderStore.isSafeBaseUrl("http://mac-studio.local:8080/v1"))

        assertFalse(ProviderStore.isSafeBaseUrl("http://api.openai.com/v1"))
        assertFalse(ProviderStore.isSafeBaseUrl("https://user:pass@api.openai.com/v1"))
        assertFalse(ProviderStore.isSafeBaseUrl("https://generativelanguage.googleapis.com/v1beta?key=secret"))
        assertFalse(ProviderStore.isSafeBaseUrl("ftp://example.com/v1"))

        val headers = ProviderStore.parseCustomHeaders("X-Org: Acme\nInvalidLine\nX-Inject: bad\r\nvalue")
        assertEquals(mapOf("X-Org" to "Acme", "X-Inject" to "bad"), headers)
    }

    @Test fun providerStoreSeparatesKeysFromNonSecretConfigAndSupportsCustomProfiles() {
        val s = store()
        s.setApiKey(ProviderId.OPENAI, "  sk-test-secret  ")
        s.saveSettings(ProviderId.OPENAI, ProviderSettings(enabled = true, baseUrl = "https://api.openai.com/v1/", defaultModel = " gpt-4o-mini "))
        assertEquals("sk-test-secret", s.apiKey(ProviderId.OPENAI))
        assertEquals("gpt-4o-mini", s.settings(ProviderId.OPENAI).defaultModel)
        assertEquals("https://api.openai.com/v1", s.effectiveBaseUrl(ProviderId.OPENAI))
        assertFalse(configJson.orEmpty().contains("sk-test-secret"))
        assertTrue(s.isConfigured(ProviderId.OPENAI))

        s.saveCustomProfile(
            CustomProviderProfile(
                id = "lan1",
                displayName = "Lab vLLM",
                baseUrl = "http://192.168.1.20:8000/v1",
                defaultModel = "qwen2.5-coder",
                endpointPath = "/responses",
                authHeaderName = "X-Api-Key",
                authScheme = "",
                keyOptional = false,
                enabled = true,
                priority = 1
            )
        )
        s.setCustomApiKey("lan1", "custom-secret-key")
        assertFalse(customProfilesJson.orEmpty().contains("custom-secret-key"))
        assertTrue(s.isConfigured(s.customProfiles().single()))
        val resolved = s.resolveTarget("profile_lan1:qwen2.5-coder")
        assertNotNull(resolved)
        assertEquals(ApiSpec.OPENAI_RESPONSES, resolved!!.first.spec)

        s.clearApiKey(ProviderId.OPENAI)
        assertNull(s.apiKey(ProviderId.OPENAI))
        assertFalse(s.isConfigured(ProviderId.OPENAI))
    }

    @Test fun openAiCompatChatModelsAndOpenRouterPricing() = runTest {
        val s = store()
        s.setApiKey(ProviderId.OPENROUTER, "sk-or-v1-abc")
        s.saveSettings(ProviderId.OPENROUTER, ProviderSettings(enabled = true, baseUrl = baseUrl()))
        val client = DirectModelClient(OkHttpClient(), s)

        server.enqueue(
            MockResponse(
                body = """{"data":[
                    {"id":"meta-llama/llama-3.3-70b-instruct:free","context_length":131072,"pricing":{"prompt":"0","completion":"0"}},
                    {"id":"openai/gpt-4o-mini","context_length":128000,"pricing":{"prompt":"0.00000015","completion":"0.0000006"},"architecture":{"modality":"text+image->text"}},
                    {"id":"mystery/model"}
                ]}"""
            )
        )
        val models = client.listModels(ProviderId.OPENROUTER)
        val modelReq = server.takeRequest()
        assertEquals("Bearer sk-or-v1-abc", modelReq.headers["Authorization"])
        assertEquals("Max OS", modelReq.headers["X-Title"])
        assertTrue(models.first { it.id == "openrouter:meta-llama/llama-3.3-70b-instruct:free" }.free)
        val mini = models.first { it.id == "openrouter:openai/gpt-4o-mini" }
        assertEquals(0.75, mini.pricePerMillion, 0.001)
        assertTrue(mini.capabilities!!.vision)
        assertTrue(models.first { it.id == "openrouter:mystery/model" }.unknownPrice)

        val imgB64 = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3))
        server.enqueue(MockResponse(body = """{"choices":[{"message":{"content":"hello from openrouter"}}],"usage":{"prompt_tokens":10,"completion_tokens":5}}"""))
        val reply = client.chat(ProviderId.OPENROUTER, "openrouter:openai/gpt-4o-mini", "Describe", imgB64)
        assertEquals("hello from openrouter", reply)
        val chatReq = server.takeRequest()
        assertEquals("/v1/chat/completions", chatReq.url.encodedPath)
        val body = chatReq.body!!.utf8()
        assertTrue(body.contains("\"model\":\"openai/gpt-4o-mini\""))
        assertTrue(body.contains("data:image/jpeg;base64,$imgB64"))
    }

    @Test fun responsesEndpointSseStreamingAndToolCallingProbeWork() = runTest {
        val s = store()
        s.saveCustomProfile(
            CustomProviderProfile(
                id = "resp1",
                displayName = "Responses Profile",
                baseUrl = baseUrl(),
                defaultModel = "gpt-4.1-mini",
                endpointPath = "/responses",
                authHeaderName = "X-Custom-Auth",
                authScheme = "",
                keyOptional = false,
                customHeaders = mapOf("X-Trace" to "42"),
                enabled = true
            )
        )
        s.setCustomApiKey("resp1", "resp-secret")
        val target = ProviderTarget.Custom(s.customProfiles().single())
        val client = DirectModelClient(OkHttpClient(), s)

        server.enqueue(MockResponse(body = """{"output_text":"hello responses","usage":{"input_tokens":12,"output_tokens":4}}"""))
        val out = client.chatWithUsage(target, "gpt-4.1-mini", "Say hello")
        assertEquals("hello responses", out.text)
        assertEquals(12L, out.inputTokens)
        assertEquals(4L, out.outputTokens)
        val respReq = server.takeRequest()
        assertEquals("/v1/responses", respReq.url.encodedPath)
        assertEquals("resp-secret", respReq.headers["X-Custom-Auth"])
        assertEquals("42", respReq.headers["X-Trace"])

        server.enqueue(
            MockResponse(
                headers = okhttp3.Headers.headersOf("Content-Type", "text/event-stream"),
                body = "data: {\"type\":\"response.output_text.delta\",\"delta\":\"Hel\"}\n\ndata: {\"type\":\"response.output_text.delta\",\"delta\":\"lo\"}\n\ndata: [DONE]\n\n"
            )
        )
        val streamed = client.chatStream(target, "gpt-4.1-mini", "Hi").toList().joinToString("")
        assertEquals("Hello", streamed)
        server.takeRequest()

        server.enqueue(MockResponse(body = """{"choices":[{"message":{"tool_calls":[{"id":"c1","type":"function","function":{"name":"ping","arguments":"{\"value\":\"ok\"}"}}]}}]}"""))
        val probe = client.testToolCalling(target, "gpt-4.1-mini")
        assertTrue(probe.ok)
        assertEquals(true, probe.toolCallingSupported)
    }

    @Test fun anthropicUsesMessagesApiAndHeaders() = runTest {
        val s = store()
        s.setApiKey(ProviderId.ANTHROPIC, "sk-ant-key")
        s.saveSettings(ProviderId.ANTHROPIC, ProviderSettings(enabled = true, baseUrl = baseUrl()))
        val client = DirectModelClient(OkHttpClient(), s)

        server.enqueue(MockResponse(body = """{"content":[{"type":"text","text":"Hi "},{"type":"text","text":"Claude"}]}"""))
        val imgB64 = Base64.getEncoder().encodeToString(byteArrayOf(9, 8))
        val reply = client.chat(ProviderId.ANTHROPIC, "claude-sonnet-4-20250514", "Read", imgB64, "Be brief")
        assertEquals("Hi Claude", reply)
        val req = server.takeRequest()
        assertEquals("/v1/messages", req.url.encodedPath)
        assertEquals("sk-ant-key", req.headers["x-api-key"])
        assertEquals(DirectModelClient.ANTHROPIC_VERSION, req.headers["anthropic-version"])
        val body = req.body!!.utf8()
        assertTrue(body.contains("\"type\":\"base64\""))
        assertTrue(body.contains("\"system\":\"Be brief\""))
    }

    @Test fun geminiUsesHeaderNeverQueryParamAndFiltersModels() = runTest {
        val s = store()
        s.setApiKey(ProviderId.GEMINI, "AIza-secret")
        s.saveSettings(ProviderId.GEMINI, ProviderSettings(enabled = true, baseUrl = baseUrl()))
        val client = DirectModelClient(OkHttpClient(), s)

        server.enqueue(
            MockResponse(
                body = """{"models":[
                    {"name":"models/gemini-2.5-flash","supportedGenerationMethods":["generateContent"],"inputTokenLimit":1048576},
                    {"name":"models/text-embedding-004","supportedGenerationMethods":["embedContent"]}
                ]}"""
            )
        )
        val models = client.listModels(ProviderId.GEMINI)
        val reqModels = server.takeRequest()
        assertEquals("AIza-secret", reqModels.headers["x-goog-api-key"])
        assertFalse(reqModels.url.toString().contains("AIza-secret"))
        assertEquals(listOf("gemini:gemini-2.5-flash"), models.map { it.id })

        server.enqueue(MockResponse(body = """{"candidates":[{"content":{"parts":[{"text":"Gemini ok"}]}}]}"""))
        val reply = client.chat(ProviderId.GEMINI, "gemini:gemini-2.5-flash", "Ping")
        assertEquals("Gemini ok", reply)
        val reqChat = server.takeRequest()
        assertEquals("/v1/models/gemini-2.5-flash:generateContent", reqChat.url.encodedPath)
        assertEquals("AIza-secret", reqChat.headers["x-goog-api-key"])
        assertFalse(reqChat.url.toString().contains("AIza-secret"))
    }

    @Test fun customOpenAiCompatibleWorksWithoutKey() = runTest {
        val s = store()
        s.saveSettings(ProviderId.CUSTOM, ProviderSettings(enabled = true, baseUrl = baseUrl(), defaultModel = "llama3.2"))
        assertTrue(s.isConfigured(ProviderId.CUSTOM))
        val client = DirectModelClient(OkHttpClient(), s)

        server.enqueue(MockResponse(body = """{"choices":[{"message":{"content":[{"type":"text","text":"local ok"}]}}]}"""))
        assertEquals("local ok", client.chat(ProviderId.CUSTOM, "llama3.2", "Hi"))
        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test fun strictRoleCompatibilityAndFreeOnlyEnforced() {
        val checklist = ApprovalChecklist(prefs::get, prefs::set)
        val roles = ModelRoles(prefs::get, prefs::set)
        val textOnlyFree = ModelInfo("groq:tiny", "groq", free = true, capabilities = Capabilities(tools = false, vision = false, json = false))
        val visionPaid = ModelInfo("openai:gpt-4o", "openai", free = false, pricePerMillion = 5.0, capabilities = Capabilities(tools = true, vision = true, json = true))
        val sttOnly = ModelInfo("groq:whisper-large-v3", "groq", free = true, capabilities = Capabilities(tools = false, vision = false, json = false, text = false, stt = true, audioIn = true))
        checklist.approve(visionPaid.id)

        assertFalse(RoleRouting.isCompatible(BrainRole.VISION, textOnlyFree))
        assertFalse(RoleRouting.isCompatible(BrainRole.OPERATOR, textOnlyFree))
        assertTrue(RoleRouting.isCompatible(BrainRole.STT, sttOnly))
        assertFalse(RoleRouting.isCompatible(BrainRole.TTS, sttOnly))

        // Free-only mode strictly refuses paid and unknown-price models.
        val pickedVisionFreeOnly = RoleRouting.pick(BrainRole.VISION, listOf(textOnlyFree, visionPaid), checklist, roles, freeOnly = true)
        assertNull(pickedVisionFreeOnly)
        assertNotNull(RoleRouting.pick(BrainRole.VISION, listOf(textOnlyFree, visionPaid), checklist, roles, freeOnly = false))
    }

    @Test fun healthTrackerCircuitBreakerAndUsageTelemetryWork() {
        var t = 1_000L
        val health = ProviderHealthTracker(clock = { t }, failureThreshold = 2, cooldownMs = 10_000L)
        assertTrue(health.canAttempt("openai"))
        health.recordFailure("openai", "500")
        assertTrue(health.canAttempt("openai"))
        health.recordFailure("openai", "500")
        assertEquals(CircuitState.OPEN, health.status("openai").state)
        assertFalse(health.canAttempt("openai"))

        t += 10_500L
        assertEquals(CircuitState.HALF_OPEN, health.status("openai").state)
        assertTrue(health.canAttempt("openai"))
        health.recordSuccess("openai")
        assertEquals(CircuitState.CLOSED, health.status("openai").state)

        assertEquals(250L, BackoffPolicy.delayMs(0))
        assertEquals(500L, BackoffPolicy.delayMs(1))
        assertEquals(4_000L, BackoffPolicy.delayMs(10))

        val usage = ProviderUsageStore(clock = { t })
        listOf(100L, 200L, 300L, 400L, 1000L).forEach { ms ->
            usage.recordCall("openrouter", "openrouter:llama", ms, ok = true, inputTokens = 100, outputTokens = 50, pricePerMillion = 1.0)
        }
        usage.recordFallback("openrouter", "openrouter:llama")
        val agg = usage.byProvider().single()
        assertEquals(5, agg.requests)
        assertEquals(1, agg.fallbacks)
        assertEquals(750L, agg.totalTokens)
        assertTrue(agg.p95LatencyMs >= 400L)
        assertTrue(usage.exportJson().contains("openrouter:llama"))
    }

    @Test fun routerRotatesOnQuotaRefusesUnapprovedAndRedactsErrors() = runTest {
        val s = store()
        s.setApiKey(ProviderId.OPENROUTER, "sk-or-v1-secret")
        s.setApiKey(ProviderId.GROQ, "gsk_secret")
        s.saveSettings(ProviderId.OPENROUTER, ProviderSettings(enabled = true, baseUrl = baseUrl(), defaultModel = "meta-llama/llama-3.3-70b-instruct:free"))
        s.saveSettings(ProviderId.GROQ, ProviderSettings(enabled = true, baseUrl = baseUrl(), defaultModel = "llama-3.3-70b-versatile"))

        val client = DirectModelClient(OkHttpClient(), s)
        val checklist = ApprovalChecklist(prefs::get, prefs::set)
        val roles = ModelRoles(prefs::get, prefs::set)
        val events = mutableListOf<String>()
        val router = DirectModelRouter(
            client = client,
            store = s,
            checklist = checklist,
            roles = roles,
            loadCache = { cache },
            saveCache = { cache = it },
            clock = { now },
            retryWaitMs = {},
            onEvent = { k, d -> events += "$k:$d" }
        )

        checklist.approve("groq:llama-3.3-70b-versatile")
        // OpenRouter hits 429, performs one bounded retry, hits 429 again, then rotates to Groq automatically.
        server.enqueue(MockResponse(code = 429, body = """{"error":{"message":"rate limit sk-or-v1-secret"}}"""))
        server.enqueue(MockResponse(code = 429, body = """{"error":{"message":"rate limit sk-or-v1-secret"}}"""))
        server.enqueue(MockResponse(body = """{"choices":[{"message":{"content":"groq fallback"}}]}"""))
        val answer = router.chat(BrainRole.RELAY, "Summarize")
        assertEquals("groq fallback", answer)
        assertTrue(events.any { it.startsWith("quota:") })
        assertTrue(events.any { it.startsWith("switch:") && it.contains("groq:llama-3.3-70b-versatile") })

        // Unapproved model override is refused.
        val denied = runCatching { router.chat(BrainRole.OPERATOR, "hi", modelOverride = "openrouter:openai/gpt-4o-mini") }
        assertEquals("not_approved", (denied.exceptionOrNull() as? GatewayException)?.code)

        // Error body with secret key is redacted.
        server.enqueue(MockResponse(code = 500, body = """{"error":{"message":"bad key sk-or-v1-leak123"}}"""))
        val err = runCatching { client.chat(ProviderId.OPENROUTER, "openrouter:meta-llama/llama-3.3-70b-instruct:free", "hi") }.exceptionOrNull()
        assertFalse(err?.message.orEmpty().contains("leak123"))
        assertTrue(err?.message.orEmpty().contains("[redacted]"))
    }
}
