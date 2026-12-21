package com.maxos.app.live

import java.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenAiRealtimeBackendTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val server = MockWebServer()
    private val client = OkHttpClient()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        server.start()
    }

    @After
    fun tearDown() {
        scope.cancel()
        client.dispatcher.executorService.shutdown()
        server.close()
    }

    @Test
    fun realtimeHandshakeUpsamplingAndEventsWorkEndToEnd() {
        runBlocking {
            withTimeout(10_000) {
                val received = Channel<String>(Channel.UNLIMITED)
                var serverSocket: WebSocket? = null
                server.enqueue(
                    MockResponse.Builder().webSocketUpgrade(object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            serverSocket = webSocket
                            webSocket.send("""{"type":"session.created","session":{"id":"sess_1"}}""")
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            received.trySend(text)
                            val root = json.parseToJsonElement(text).jsonObject
                            if (root["type"]?.jsonPrimitive?.content == "session.update") {
                                val audioOut = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3, 4))
                                webSocket.send("""{"type":"response.audio.delta","delta":"$audioOut"}""")
                                webSocket.send("""{"type":"response.audio_transcript.delta","delta":"Hello from "}""")
                                webSocket.send("""{"type":"conversation.item.input_audio_transcription.completed","transcript":"open settings"}""")
                                webSocket.send("""{"type":"input_audio_buffer.speech_started"}""")
                                webSocket.send("""{"type":"response.function_call_arguments.done","call_id":"call_42","name":"open_app","arguments":"{\"name\":\"Settings\"}"}""")
                                webSocket.send("""{"type":"response.done","response":{"usage":{"input_tokens":50,"output_tokens":20,"input_token_details":{"audio_tokens":30},"output_token_details":{"audio_tokens":10}}}}""")
                            }
                        }

                        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                            webSocket.close(1000, null)
                        }
                    }).build()
                )
                val config = LiveConfig(
                    systemInstruction = "Help the user cleanly.",
                    functionDeclarations = buildJsonArray {
                        add(
                            buildJsonObject {
                                put("name", "open_app")
                                put("description", "Open app")
                                put(
                                    "parameters",
                                    buildJsonObject {
                                        put("type", "OBJECT")
                                    }
                                )
                            }
                        )
                    }
                )
                val backend = OpenAiRealtimeBackend(
                    client = client,
                    apiKey = "sk-rt-test",
                    config = config,
                    scope = scope,
                    baseWssUrl = server.url("/v1/realtime").toString().replace("http://", "ws://"),
                    setupTimeoutMs = 5_000
                )
                val events = mutableListOf<LiveEvent>()
                val job = launch { backend.events.take(7).toList(events) }
                backend.connect()

                backend.sendAudio(ByteArray(320) { 1 })
                backend.sendText("hi")
                backend.sendToolResponse("call_42", "open_app", buildJsonObject { put("status", "DONE") })
                job.join()

                assertTrue(events.any { it is LiveEvent.AudioChunk && it.pcm.size == 4 })
                assertTrue(events.any { it == LiveEvent.OutputTranscript("Hello from ") })
                assertTrue(events.any { it == LiveEvent.InputTranscript("open settings") })
                assertTrue(events.any { it == LiveEvent.Interrupted })
                val toolEvent = events.filterIsInstance<LiveEvent.ToolCalls>().first()
                assertEquals("open_app", toolEvent.calls.first().name)
                val usageEvent = events.filterIsInstance<LiveEvent.UsageUpdate>().first()
                assertEquals(30L, usageEvent.usage.audioInTokens)
                assertEquals(20L, usageEvent.usage.textInTokens)
                assertTrue(events.any { it == LiveEvent.TurnComplete })

                val upsampled = OpenAiRealtimeBackend.upsample16kTo24k(ByteArray(320) { 2 })
                assertEquals(480, upsampled.size)

                val req = server.takeRequest()
                assertEquals("Bearer sk-rt-test", req.headers["Authorization"])
                assertEquals("realtime=v1", req.headers["OpenAI-Beta"])

                val firstFrame = received.receive()
                assertTrue("\"session.update\"" in firstFrame && "\"object\"" in firstFrame)

                backend.close()
                serverSocket?.close(1000, "done")
            }
        }
    }

    @Test(expected = FatalLiveException::class)
    fun rejectedKeyFailsImmediatelyAsFatal() {
        runBlocking {
            withTimeout(10_000) {
                server.enqueue(MockResponse.Builder().code(401).body("Unauthorized").build())
                val backend = OpenAiRealtimeBackend(
                    client = client,
                    apiKey = "bad-key",
                    config = LiveConfig(
                        systemInstruction = "Help",
                        functionDeclarations = buildJsonArray {}
                    ),
                    scope = scope,
                    baseWssUrl = server.url("/v1/realtime").toString().replace("http://", "ws://"),
                    setupTimeoutMs = 3_000
                )
                backend.connect()
            }
        }
    }
}
