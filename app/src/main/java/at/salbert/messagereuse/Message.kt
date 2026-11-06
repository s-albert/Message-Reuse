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
