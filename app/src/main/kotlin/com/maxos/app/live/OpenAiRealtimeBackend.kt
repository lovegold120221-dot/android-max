package com.maxos.app.live

import com.maxos.app.agent.ToolCall
import com.maxos.app.agent.Usage
import com.maxos.app.core.DiagLog
import java.io.IOException
import java.util.Base64
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString

/**
 * Live audio + tool calling backend using the OpenAI Realtime API WebSocket protocol.
 * Upsamples 16 kHz mono PCM16 mic frames to 24 kHz for OpenAI Realtime and emits 24 kHz PCM16 audio chunks.
 */
@Suppress("TooManyFunctions")
class OpenAiRealtimeBackend(
    private val client: OkHttpClient,
    private val apiKey: String,
    private val config: LiveConfig,
    private val scope: CoroutineScope,
    private val model: String = DEFAULT_MODEL,
    private val voice: String = DEFAULT_VOICE,
    private val baseWssUrl: String = WSS_URL,
    private val maxAttempts: Int = 8,
    private val setupTimeoutMs: Long = 15_000
) : LiveBackend {

    private inner class Conn : WebSocketListener() {
        val ready = CompletableDeferred<Unit>()
        lateinit var socket: WebSocket

        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(buildSessionUpdate())
        }

        override fun onMessage(webSocket: WebSocket, text: String) = onFrame(this, text)
        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = onFrame(this, bytes.utf8())

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
            DiagLog.log { "realtime closed $code" }
            val err = if (code == 1007 || code == 1008) {
                FatalLiveException("The voice service refused the conversation ($code).")
            } else {
                IOException("The voice service closed the connection ($code).")
            }
            dropped(this, err)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            val code = response?.code
            DiagLog.log { "realtime failed http=$code ${t.javaClass.simpleName}" }
            val err = when (code) {
                400, 401, 403, 404 -> FatalLiveException("$BAD_KEY (HTTP $code)")
                else -> IOException("Can't reach the voice service. Check your internet connection.", t)
            }
            dropped(this, err)
        }
    }

    private val out = Channel<LiveEvent>(Channel.UNLIMITED)
    override val events: Flow<LiveEvent> = out.receiveAsFlow()

    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile private var current: Conn? = null

    @Volatile private var closed = false
    private var recovery: Job? = null
    private val wake = Channel<Unit>(Channel.CONFLATED)

    override suspend fun connect() {
        val conn = open()
        synchronized(lock) { current = conn }
    }

    private suspend fun open(): Conn {
        val conn = Conn()
        val url = if ("model=" in baseWssUrl) baseWssUrl else "$baseWssUrl?model=$model"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("OpenAI-Beta", "realtime=v1")
            .build()
        conn.socket = client.newWebSocket(request, conn)
        try {
            withTimeoutOrNull(setupTimeoutMs) { conn.ready.await() }
                ?: throw IOException("The voice service did not answer")
        } catch (t: Throwable) {
            conn.socket.cancel()
            throw t
        }
        return conn
    }

    private fun onFrame(conn: Conn, text: String) {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return
        val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return

        when (type) {
            "session.created", "session.updated" -> {
                DiagLog.log { "realtime $type" }
                conn.ready.complete(Unit)
            }

            "error" -> {
                val errObj = root["error"] as? JsonObject
                val code = errObj?.get("code")?.jsonPrimitive?.contentOrNull.orEmpty()
                val msg = errObj?.get("message")?.jsonPrimitive?.contentOrNull ?: "Realtime service error."
                val isFatal = "invalid_api_key" in code || "authentication" in code || "billing" in code
                val ex = if (isFatal) FatalLiveException(BAD_KEY) else IOException(msg)
                if (!conn.ready.completeExceptionally(ex) && !isFatal) {
                    out.trySend(LiveEvent.Closed(msg, error = true))
                }
            }

            "response.audio.delta" -> {
                val b64 = root["delta"]?.jsonPrimitive?.contentOrNull ?: return
                val bytes = runCatching { Base64.getDecoder().decode(b64) }.getOrNull() ?: return
                if (bytes.isNotEmpty()) out.trySend(LiveEvent.AudioChunk(bytes))
            }

            "response.audio_transcript.delta" -> {
                val delta = root["delta"]?.jsonPrimitive?.contentOrNull ?: return
                out.trySend(LiveEvent.OutputTranscript(delta))
            }

            "conversation.item.input_audio_transcription.completed" -> {
                val transcript = root["transcript"]?.jsonPrimitive?.contentOrNull ?: return
                out.trySend(LiveEvent.InputTranscript(transcript))
            }

            "input_audio_buffer.speech_started" -> out.trySend(LiveEvent.Interrupted)

            "response.function_call_arguments.done" -> {
                val callId = root["call_id"]?.jsonPrimitive?.contentOrNull ?: return
                val name = root["name"]?.jsonPrimitive?.contentOrNull ?: return
                val argsRaw = root["arguments"]?.jsonPrimitive?.contentOrNull ?: "{}"
                val args = runCatching { json.parseToJsonElement(argsRaw).jsonObject }
                    .getOrElse { JsonObject(emptyMap()) }
                out.trySend(LiveEvent.ToolCalls(listOf(ToolCall(callId, name, args))))
            }

            "response.done" -> {
                val usage = (root["response"] as? JsonObject)?.get("usage") as? JsonObject
                if (usage != null) {
                    val totalIn = usage["input_tokens"]?.jsonPrimitive?.longOrNull ?: 0L
                    val totalOut = usage["output_tokens"]?.jsonPrimitive?.longOrNull ?: 0L
                    val inDetails = usage["input_token_details"] as? JsonObject
                    val outDetails = usage["output_token_details"] as? JsonObject
                    val audioIn = inDetails?.get("audio_tokens")?.jsonPrimitive?.longOrNull ?: 0L
                    val audioOut = outDetails?.get("audio_tokens")?.jsonPrimitive?.longOrNull ?: 0L
                    val textIn = (totalIn - audioIn).coerceAtLeast(0L)
                    val textOut = (totalOut - audioOut).coerceAtLeast(0L)
                    out.trySend(
                        LiveEvent.UsageUpdate(
                            Usage(
                                audioInTokens = audioIn,
                                audioOutTokens = audioOut,
                                textInTokens = textIn,
                                textOutTokens = textOut
                            )
                        )
                    )
                }
                out.trySend(LiveEvent.TurnComplete)
            }
        }
    }

    private fun dropped(conn: Conn, cause: IOException) {
        if (conn.ready.completeExceptionally(cause)) return
        if (closed || conn !== current) return
        if (cause is FatalLiveException) {
            out.trySend(LiveEvent.Closed(cause.message, error = true))
            return
        }
        recover()
    }

    private fun recover() = synchronized(lock) {
        if (closed || recovery?.isActive == true) return@synchronized
        recovery = scope.launch {
            out.trySend(LiveEvent.Reconnecting)
            var wait = 250L
            var last: Throwable? = null
            repeat(maxAttempts) { attempt ->
                if (attempt > 0) {
                    withTimeoutOrNull(wait + Random.nextLong(wait / 2 + 1)) { wake.receive() }
                    wait = (wait * 2).coerceAtMost(10_000)
                }
                try {
                    val next = open()
                    val old = synchronized(lock) { current.also { current = next } }
                    if (closed) {
                        next.socket.cancel()
                        return@launch
                    }
                    old?.socket?.close(1000, null)
                    out.trySend(LiveEvent.Reconnected(resumed = false))
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FatalLiveException) {
                    out.trySend(LiveEvent.Closed(e.message, error = true))
                    return@launch
                } catch (e: Exception) {
                    last = e
                }
            }
            out.trySend(LiveEvent.Closed(last?.message ?: "Connection lost", error = true))
        }
    }

    override fun retryNow() {
        wake.trySend(Unit)
    }

    private fun send(frame: String) {
        current?.socket?.send(frame)
    }

    override fun sendAudio(pcm: ByteArray) {
        if (pcm.isEmpty()) return
        val pcm24k = upsample16kTo24k(pcm)
        val encoded = Base64.getEncoder().encodeToString(pcm24k)
        val payload = buildJsonObject {
            put("type", "input_audio_buffer.append")
            put("audio", encoded)
        }.toString()
        send(payload)
    }

    override fun sendText(text: String, turnComplete: Boolean) {
        val item = buildJsonObject {
            put("type", "conversation.item.create")
            putJsonObject("item") {
                put("type", "message")
                put("role", "user")
                put(
                    "content",
                    buildJsonArray {
                        addJsonObject {
                            put("type", "input_text")
                            put("text", text)
                        }
                    }
                )
            }
        }.toString()
        send(item)
        if (turnComplete) {
            send(buildJsonObject { put("type", "response.create") }.toString())
        }
    }

    override fun sendImage(jpeg: ByteArray) {
        val encoded = Base64.getEncoder().encodeToString(jpeg)
        val item = buildJsonObject {
            put("type", "conversation.item.create")
            putJsonObject("item") {
                put("type", "message")
                put("role", "user")
                put(
                    "content",
                    buildJsonArray {
                        addJsonObject {
                            put("type", "input_image")
                            put("image_url", "data:image/jpeg;base64,$encoded")
                        }
                    }
                )
            }
        }.toString()
        send(item)
    }

    override fun sendToolResponse(id: String, name: String, response: JsonObject) {
        val item = buildJsonObject {
            put("type", "conversation.item.create")
            putJsonObject("item") {
                put("type", "function_call_output")
                put("call_id", id)
                put("output", response.toString())
            }
        }.toString()
        send(item)
        send(buildJsonObject { put("type", "response.create") }.toString())
    }

    override fun close() {
        closed = true
        synchronized(lock) {
            recovery?.cancel()
            current?.socket?.close(1000, null)
            current = null
        }
    }

    private fun buildSessionUpdate(): String {
        val tools = buildJsonArray {
            config.functionDeclarations.forEach { el ->
                val fn = el as? JsonObject ?: return@forEach
                val name = fn["name"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                val desc = fn["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val params = fn["parameters"]?.let(::normalizeSchemaTypes)
                    ?: buildJsonObject { put("type", "object") }
                addJsonObject {
                    put("type", "function")
                    put("name", name)
                    put("description", desc)
                    put("parameters", params)
                }
            }
        }
        return buildJsonObject {
            put("type", "session.update")
            putJsonObject("session") {
                put("instructions", config.systemInstruction)
                put(
                    "modalities",
                    buildJsonArray {
                        add("text")
                        add("audio")
                    }
                )
                put("voice", voice)
                put("input_audio_format", "pcm16")
                put("output_audio_format", "pcm16")
                putJsonObject("input_audio_transcription") {
                    put("model", "gpt-4o-mini-transcribe")
                }
                putJsonObject("turn_detection") {
                    put("type", "server_vad")
                }
                put("tools", tools)
                put("tool_choice", "auto")
            }
        }.toString()
    }

    private fun normalizeSchemaTypes(el: JsonElement): JsonElement = when (el) {
        is JsonObject -> buildJsonObject {
            el.forEach { (k, v) ->
                if (k == "type" && v is JsonPrimitive && v.isString) {
                    put(k, v.content.lowercase())
                } else {
                    put(k, normalizeSchemaTypes(v))
                }
            }
        }

        is JsonArray -> buildJsonArray { el.forEach { add(normalizeSchemaTypes(it)) } }

        else -> el
    }

    companion object {
        const val WSS_URL = "wss://api.openai.com/v1/realtime"
        const val DEFAULT_MODEL = "gpt-4o-realtime-preview"
        const val DEFAULT_VOICE = "verse"
        private const val BAD_KEY = "The service key was refused. Check it in Settings."

        /** Linear interpolation 16 kHz -> 24 kHz mono PCM16 (little-endian). */
        fun upsample16kTo24k(pcm16k: ByteArray): ByteArray {
            val inSamples = pcm16k.size / 2
            if (inSamples == 0) return ByteArray(0)
            val outSamples = (inSamples * 3) / 2
            val out = ByteArray(outSamples * 2)
            fun sampleAt(idx: Int): Int {
                val clamped = idx.coerceIn(0, inSamples - 1)
                val lo = pcm16k[clamped * 2].toInt() and 0xFF
                val hi = pcm16k[clamped * 2 + 1].toInt()
                return (hi shl 8) or lo
            }
            for (i in 0 until outSamples) {
                val srcPos = i * 2.0 / 3.0
                val idx0 = srcPos.toInt()
                val frac = srcPos - idx0
                val s0 = sampleAt(idx0)
                val s1 = sampleAt(idx0 + 1)
                val interpolated = (s0 + (s1 - s0) * frac).toInt().coerceIn(-32768, 32767)
                out[i * 2] = (interpolated and 0xFF).toByte()
                out[i * 2 + 1] = ((interpolated ushr 8) and 0xFF).toByte()
            }
            return out
        }
    }
}
