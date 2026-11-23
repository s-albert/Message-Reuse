package at.salbert.messagereuse

import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class Message(val title: String = "", val text: String = "")

object MessageCodec {
    fun decode(json: String): List<Message> {
        val array = JSONArray(json)
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            Message(item.optString("title", ""), item.getString("text"))
        }
    }

    fun encode(messages: List<Message>): String = JSONArray().apply {
        messages.forEach { put(JSONObject().put("title", it.title).put("text", it.text)) }
    }.toString()
}

object MessageFormatter {
    fun mapsLink(latitude: Double, longitude: Double): String =
        "https://www.google.com/maps/search/?api=1&query=$latitude%2C$longitude"

    fun expand(text: String, now: Date = Date(), locale: Locale = Locale.getDefault(), geoLink: String? = null): String =
        text.replace("#DATE", DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(now))
            .replace("#TIME", DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now))
            .let { if (geoLink == null) it else it.replace("#GEO", geoLink) }
}

object AiOptimizer {
    fun buildPrompt(text: String): String = """
        Optimize the following text message for sharing.
        Make it clear, polite, concise, and well-phrased.

        CRITICAL TAG INSTRUCTION:
        Preserve any special placeholder tags (#TIME, #DATE, #GEO) exactly as they are in appropriate positions in the text.
        Do not alter, rename, or remove #TIME, #DATE, or #GEO.

        Return ONLY the optimized message text:
        $text
    """.trimIndent()

    fun sanitizeResult(originalText: String, rawAiText: String): String {
        var text = rawAiText.trim()
        if (text.startsWith("```")) {
            text = text.substringAfter("\n").substringBeforeLast("```").trim()
        }
        val requiredTags = listOf("#TIME", "#DATE", "#GEO")
        for (tag in requiredTags) {
            if (originalText.contains(tag) && !text.contains(tag)) {
                text = "$text $tag"
            }
        }
        return text.trim()
    }
}
