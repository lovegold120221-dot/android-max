package com.maxos.app.brains

import java.util.Base64
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DirectProvidersTest {
    private lateinit var server: MockWebServer
    private val keys = mutableMapOf<String, String>()
    private var configJson: String? = null
    private val prefs = mutableMapOf<String, String?>()
    private var cache: String? = null
    private var now = 1_000L

    private fun store() = EncryptedProviderStore(
        readKey = { keys[it] },
        writeKey = { id, key -> keys[id] = key },
        deleteKey = { keys.remove(it) },
        readConfig = { configJson },
        writeConfig = { configJson = it }
    )

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After fun tearDown() = server.close()

    private fun baseUrl() = server.url("/v1").toString().trimEnd('/')

    @Test fun allSevenProviderPresetsExistAndNormalizeUrls() {
        val ids = ProviderId.entries.toSet()
        assertTrue(ProviderId.OPENROUTER in ids)
        assertTrue(ProviderId.OPENAI in ids)
        assertTrue(ProviderId.GEMINI in ids)
        assertTrue(ProviderId.ANTHROPIC in ids)
        assertTrue(ProviderId.GROK in ids)
        assertTrue(ProviderId.GROQ in ids)
        assertTrue(ProviderId.CUSTOM in ids)
        assertEquals(7, ids.size)

        assertEquals("https://api.openai.com/v1", ProviderStore.normalizeBaseUrl("https://api.openai.com/v1/"))
        assertEquals("https://api.openai.com/v1", ProviderStore.normalizeBaseUrl("https://api.openai.com/v1/chat/completions"))
        assertEquals("https://api.anthropic.com/v1", ProviderStore.normalizeBaseUrl("https://api.anthropic.com/v1/messages"))
        assertEquals("https://openrouter.ai/api/v1", ProviderStore.normalizeBaseUrl("https://openrouter.ai/api/v1/models"))
        assertEquals(ProviderId.OPENAI to "gpt-4o", ProviderStore.parseQualified("openai:gpt-4o"))
        assertEquals("gpt-4o", ProviderStore.displayModelId("openai:gpt-4o"))
    }

    @Test fun providerStoreSeparatesKeysFromNonSecretConfig() {
        val s = store()
        s.setApiKey(ProviderId.OPENAI, "  sk-test-secret  ")
        s.saveSettings(ProviderId.OPENAI, ProviderSettings(enabled = true, baseUrl = "https://api.openai.com/v1/", defaultModel = " gpt-4o-mini "))
        assertEquals("sk-test-secret", s.apiKey(ProviderId.OPENAI))
        assertEquals("gpt-4o-mini", s.settings(ProviderId.OPENAI).defaultModel)
        assertEquals("https://api.openai.com/v1", s.effectiveBaseUrl(ProviderId.OPENAI))
        assertFalse(configJson.orEmpty().contains("sk-test-secret"))
        assertTrue(s.isConfigured(ProviderId.OPENAI))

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
        server.enqueue(MockResponse(body = """{"choices":[{"message":{"content":"hello from openrouter"}}]}"""))
        val reply = client.chat(ProviderId.OPENROUTER, "openrouter:openai/gpt-4o-mini", "Describe", imgB64)
        assertEquals("hello from openrouter", reply)
        val chatReq = server.takeRequest()
        assertEquals("/v1/chat/completions", chatReq.url.encodedPath)
        val body = chatReq.body!!.utf8()
        assertTrue(body.contains("\"model\":\"openai/gpt-4o-mini\""))
        assertTrue(body.contains("data:image/jpeg;base64,$imgB64"))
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
            onEvent = { k, d -> events += "$k:$d" }
        )

        checklist.approve("groq:llama-3.3-70b-versatile")
        // OpenRouter hits 429; router rotates to Groq automatically.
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
