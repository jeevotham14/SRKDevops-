package com.srkdevops.placementtracker.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ApiException(val statusCode: Int, override val message: String) : Exception(message)

class ApiClient(private val sessionStore: SecureSessionStore) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun baseUrl(): String = sessionStore.getServerUrl()

    suspend fun get(path: String, authenticated: Boolean = true): JSONObject =
        execute("GET", path, null, authenticated)

    suspend fun post(path: String, body: JSONObject, authenticated: Boolean = true): JSONObject =
        execute("POST", path, body, authenticated)

    suspend fun put(path: String, body: JSONObject, authenticated: Boolean = true): JSONObject =
        execute("PUT", path, body, authenticated)

    suspend fun delete(path: String, authenticated: Boolean = true): JSONObject =
        execute("DELETE", path, null, authenticated)

    private suspend fun execute(
        method: String,
        path: String,
        body: JSONObject?,
        authenticated: Boolean
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = "${baseUrl()}$path"
        val builder = Request.Builder().url(url)

        if (authenticated) {
            val token = sessionStore.getToken()
                ?: throw ApiException(401, "Please login to continue.")
            builder.addHeader("Authorization", "Bearer $token")
        }

        val reqBody = body?.toString()?.toRequestBody(jsonMediaType)
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "DELETE" -> builder.delete(reqBody)
        }

        val response = try {
            client.newCall(builder.build()).execute()
        } catch (e: Exception) {
            throw ApiException(0, "Cannot reach server at ${baseUrl()}. Check backend/connection.")
        }

        response.use { res ->
            val raw = res.body?.string().orEmpty()
            val json = runCatching { if (raw.isBlank()) JSONObject() else JSONObject(raw) }
                .getOrElse { JSONObject() }

            if (!res.isSuccessful) {
                val msg = json.optString("error").ifBlank { "Request failed (${res.code})" }
                if (res.code == 401 && authenticated) {
                    sessionStore.clearToken()
                }
                throw ApiException(res.code, msg)
            }
            json
        }
    }

    fun connectWebSocket(
        token: String,
        onMessage: (JSONObject) -> Unit,
        onStateChanged: (Boolean) -> Unit
    ): WebSocket {
        val httpBase = baseUrl()
        val wsBase = when {
            httpBase.startsWith("https://") -> "wss://" + httpBase.removePrefix("https://")
            httpBase.startsWith("http://") -> "ws://" + httpBase.removePrefix("http://")
            else -> "ws://$httpBase"
        }
        val request = Request.Builder()
            .url("$wsBase/ws?token=$token")
            .build()

        return client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onStateChanged(true)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val json = runCatching { JSONObject(text) }.getOrNull() ?: return
                if (json.optString("type").isNotBlank()) {
                    onMessage(json)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                onStateChanged(false)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onStateChanged(false)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onStateChanged(false)
            }
        })
    }
}
