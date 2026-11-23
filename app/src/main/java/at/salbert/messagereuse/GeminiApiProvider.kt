package at.salbert.messagereuse

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Uses a stable text Flash model advertised by Gemini for the supplied credential. */
class GeminiApiProvider(
    private val apiKeyStore: ApiKeyStore,
    private val endpoint: String? = null,
    private val modelsEndpoint: String = DEFAULT_MODELS_ENDPOINT
) : AiProvider {
    override suspend fun optimize(sourceText: String): AiResult = withContext(Dispatchers.IO) {
        try {
            val key = apiKeyStore.read()
            if (key.isNullOrEmpty()) return@withContext AiResult.Failure(AiFailure.MISSING_CREDENTIAL)
            val generationEndpoint = endpoint ?: run {
                val models = JSONArray()
                val seenTokens = mutableSetOf<String>()
                var pageToken = ""
                do {
                    val url = if (pageToken.isEmpty()) modelsEndpoint else
                        modelsEndpoint + "?pageToken=" + URLEncoder.encode(pageToken, "UTF-8")
                    val response = request(url, key)
                    if (response.code !in 200..299) {
                        return@withContext AiResult.Failure(aiFailureForHttpCode(response.code))
                    }
                    val page = JSONObject(response.body)
                    val entries = page.optJSONArray("models") ?: JSONArray()
                    for (index in 0 until entries.length()) models.put(entries.getJSONObject(index))
                    pageToken = page.optString("nextPageToken")
                    if (pageToken.isNotEmpty() && !seenTokens.add(pageToken)) {
                        return@withContext AiResult.Failure(AiFailure.PROVIDER)
                    }
                } while (pageToken.isNotEmpty())
                val model = selectTextModel(models)
                    ?: return@withContext AiResult.Failure(AiFailure.MODEL_UNAVAILABLE)
                // Only validated resource names from the trusted API become URL path segments.
                modelsEndpoint.removeSuffix("/models") + "/" + model + ":generateContent"
            }
            val body = JSONObject().put(
                "contents",
                JSONArray().put(JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", AiOptimizer.buildPrompt(sourceText)))
                ))
            ).toString()
            val response = request(generationEndpoint, key, body)
            if (response.code !in 200..299) {
                return@withContext AiResult.Failure(aiFailureForHttpCode(response.code))
            }
            val parts = JSONObject(response.body).optJSONArray("candidates")
                ?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            val rawText = buildString {
                if (parts != null) for (index in 0 until parts.length()) {
                    val part = parts.optJSONObject(index) ?: continue
                    if (!part.optBoolean("thought")) append(part.optString("text"))
                }
            }
            val result = AiOptimizer.sanitizeResult(sourceText, rawText)
            if (result.isBlank()) AiResult.Failure(AiFailure.PROVIDER) else AiResult.Success(result)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: java.io.IOException) {
            AiResult.Failure(AiFailure.NETWORK)
        } catch (_: org.json.JSONException) {
            AiResult.Failure(AiFailure.PROVIDER)
        } catch (_: Exception) {
            AiResult.Failure(AiFailure.INTERNAL)
        }
    }

    private data class Response(val code: Int, val body: String)

    private fun request(url: String, key: String, body: String? = null): Response {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = if (body == null) "GET" else "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("x-goog-api-key", key)
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            return Response(code, if (code in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else "")
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val DEFAULT_MODELS_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models"
        private val TEXT_MODEL = Regex("models/gemini-([0-9]+)(?:\\.([0-9]+))?-flash(-lite)?(?:-[0-9]{3})?")

        /** Prefer stable Flash-Lite, then newer versions; never select Pro or media models. */
        internal fun selectTextModel(models: JSONArray): String? =
            (0 until models.length()).mapNotNull { index ->
                val model = models.optJSONObject(index) ?: return@mapNotNull null
                val name = model.optString("name")
                if (!TEXT_MODEL.matches(name)) return@mapNotNull null
                val methods = model.optJSONArray("supportedGenerationMethods") ?: return@mapNotNull null
                name.takeIf { (0 until methods.length()).any { methods.optString(it) == "generateContent" } }
            }.sortedWith(
                compareByDescending<String> { it.contains("-lite") }
                    .thenByDescending { TEXT_MODEL.matchEntire(it)!!.groupValues[1].toIntOrNull() ?: 0 }
                    .thenByDescending { TEXT_MODEL.matchEntire(it)!!.groupValues[2].toIntOrNull() ?: 0 }
                    .thenBy { it }
            ).firstOrNull()

        internal fun aiFailureForHttpCode(responseCode: Int): AiFailure = when {
            responseCode == 401 || responseCode == 403 -> AiFailure.AUTHORIZATION
            responseCode == 404 -> AiFailure.MODEL_UNAVAILABLE
            responseCode == 429 -> AiFailure.RATE_LIMIT
            responseCode in 500..599 -> AiFailure.SERVICE_UNAVAILABLE
            else -> AiFailure.PROVIDER
        }
    }
}
