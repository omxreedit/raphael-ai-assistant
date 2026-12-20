package com.raphael.assistant.data.remote

import com.raphael.assistant.data.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OpenAI-compatible chat client. Supports non-streaming and SSE streaming.
 * Works with OpenAI, OpenRouter, local Ollama (OpenAI-compatible), and custom base URLs.
 */
class RaphaelAiClient {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val reqAdapter = moshi.adapter(ChatCompletionRequest::class.java)
    private val respAdapter = moshi.adapter(ChatCompletionResponse::class.java)
    private val json = "application/json; charset=utf-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun complete(
        provider: ProviderConfig,
        apiKey: String,
        messages: List<WireMessage>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = reqAdapter.toJson(
                ChatCompletionRequest(model = provider.model, messages = messages, stream = false)
            ).toRequestBody(json)
            val req = buildRequest(provider, apiKey, body)
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error(httpError(resp))
                val parsed = respAdapter.fromJson(resp.body?.string().orEmpty())
                parsed?.choices?.firstOrNull()?.message?.content?.trim().orEmpty()
            }
        }
    }

    fun stream(
        provider: ProviderConfig,
        apiKey: String,
        messages: List<WireMessage>
    ): Flow<String> = callbackFlow {
        val body = reqAdapter.toJson(
            ChatCompletionRequest(model = provider.model, messages = messages, stream = true)
        ).toRequestBody(json)
        val req = buildRequest(provider, apiKey, body)
        val factory = EventSources.createFactory(http)
        val es = factory.newEventSource(req, object : EventSourceListener() {
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (data == "[DONE]") {
                    close()
                    return
                }
                runCatching {
                    val chunk = respAdapter.fromJson(data)
                    val delta = chunk?.choices?.firstOrNull()?.delta?.content
                    if (!delta.isNullOrEmpty()) trySend(delta)
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                val msg = when {
                    response != null && !response.isSuccessful -> httpError(response)
                    t != null -> t.message ?: "Network error"
                    else -> "Unknown streaming error"
                }
                close(IOException(msg))
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        })
        awaitClose { es.cancel() }
    }

    private fun buildRequest(provider: ProviderConfig, apiKey: String, body: okhttp3.RequestBody): Request {
        val url = provider.baseUrl.trimEnd('/') + "/chat/completions"
        val builder = Request.Builder()
            .url(url)
            .post(body)
            .header("Content-Type", "application/json")
        if (apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer $apiKey")
        }
        // OpenRouter niceties (harmless elsewhere)
        if (provider.baseUrl.contains("openrouter.ai")) {
            builder.header("HTTP-Referer", "https://raphael.assistant.local")
            builder.header("X-Title", "RAPHAEL")
        }
        return builder.build()
    }

    private fun httpError(resp: Response): String {
        val body = runCatching { resp.body?.string() }.getOrNull().orEmpty().take(500)
        return "HTTP ${resp.code}: ${body.ifBlank { resp.message }}"
    }
}
