package at.salbert.messagereuse

import java.net.ServerSocket
import java.net.InetAddress
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiModelDiscoveryTest {
    @Test
    fun selectsStableTextLiteFromAdvertisedModelsOnly() {
        val models = JSONArray("""[
            {"name":"models/gemini-3.8-flash-image","supportedGenerationMethods":["generateContent"]},
            {"name":"models/gemini-3.8-pro","supportedGenerationMethods":["generateContent"]},
            {"name":"models/gemini-3.8-flash-preview","supportedGenerationMethods":["generateContent"]},
            {"name":"models/gemini-3.8-flash-lite","supportedGenerationMethods":["embedContent"]},
            {"name":"models/gemini-2.5-flash-lite","supportedGenerationMethods":["generateContent"]},
            {"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent"]},
            {"name":"models/gemini-3.8-flash","supportedGenerationMethods":["generateContent"]}
        ]""")
        assertEquals("models/gemini-3.5-flash-lite", GeminiApiProvider.selectTextModel(models))
        assertNull(GeminiApiProvider.selectTextModel(JSONArray("""[
            {"name":"models/gemini-3.8-flash-image","supportedGenerationMethods":["generateContent"]}
        ]""")))
    }

    @Test
    fun discoversAcrossPagesAndGeneratesWithReturnedModel() = runBlocking {
        val server = ServerSocket(0, 3, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 5000
        val calls = mutableListOf<String>()
        val headers = mutableListOf<String?>()
        val worker = thread(isDaemon = true) {
            repeat(3) { index ->
                server.accept().use { socket ->
                    socket.soTimeout = 5000
                    val reader = socket.getInputStream().bufferedReader()
                    val request = reader.readLine()
                    calls.add(request.substringBeforeLast(" "))
                    val requestHeaders = generateSequence { reader.readLine() }
                        .takeWhile { it.isNotEmpty() }.toList()
                    headers.add(requestHeaders.firstOrNull {
                        it.startsWith("x-goog-api-key:", ignoreCase = true)
                    }?.substringAfter(":")?.trim())
                    val length = requestHeaders.firstOrNull {
                        it.startsWith("Content-Length:", ignoreCase = true)
                    }?.substringAfter(":")?.trim()?.toInt() ?: 0
                    repeat(length) { reader.read() }
                    val body = when (index) {
                        0 -> """{"models":[],"nextPageToken":"next"}"""
                        1 -> """{"models":[{"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent"]}]}"""
                        else -> """{"candidates":[{"content":{"parts":[{"text":"Hello there"}]}}]}"""
                    }.toByteArray()
                    socket.getOutputStream().apply {
                        write(("HTTP/1.1 200 OK\r\nContent-Length: " + body.size +
                            "\r\nConnection: close\r\n\r\n").toByteArray())
                        write(body)
                        flush()
                    }
                }
            }
        }
        try {
            val provider = GeminiApiProvider(
                object : ApiKeyStore {
                    override fun read() = "synthetic-test-key"
                    override fun write(value: String) = Unit
                    override fun clear() = Unit
                },
                modelsEndpoint = "http://127.0.0.1:${server.localPort}/v1beta/models"
            )
            assertEquals(AiResult.Success("Hello there"), provider.optimize("Hello"))
            worker.join(5000)
            assertEquals(listOf(
                "GET /v1beta/models",
                "GET /v1beta/models?pageToken=next",
                "POST /v1beta/models/gemini-3.5-flash-lite:generateContent"
            ), calls)
            assertEquals(listOf("synthetic-test-key", "synthetic-test-key", "synthetic-test-key"), headers)
        } finally {
            server.close()
            worker.join(5000)
        }
    }
}
