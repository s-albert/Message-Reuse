package at.salbert.messagereuse

import org.junit.Assert.*
import org.junit.Test
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class MessageTest {
    @Test fun legacyJsonPreservesOrderAndUnicode() {
        val messages = MessageCodec.decode("""[{"title":"Grüße","text":"Hello\n#TIME"},{"text":"https://example.com"}]""")
        assertEquals("Grüße", messages[0].title)
        assertEquals("", messages[1].title)
        assertEquals(messages, MessageCodec.decode(MessageCodec.encode(messages)))
    }
    @Test fun emptyListStaysEmpty() {
        assertTrue(MessageCodec.decode("[]").isEmpty())
        assertEquals("[]", MessageCodec.encode(emptyList()))
    }
    @Test(expected = org.json.JSONException::class)
    fun corruptDataIsNotSilentlyDiscarded() {
        MessageCodec.decode("""[{"title":"Missing text"}]""")
    }
    @Test fun replacesEveryPlaceholderWithoutChangingTemplate() {
        val now = Date(0)
        val locale = Locale.GERMANY
        val date = DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(now)
        val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now)
        val template = "#DATE #TIME #DATE #TIME"
        assertEquals("$date $time $date $time", MessageFormatter.expand(template, now, locale))
        assertEquals("#DATE #TIME #DATE #TIME", template)
    }
    @Test fun plainTextAndUrlsStayUnchanged() {
        assertEquals("https://example.com", MessageFormatter.expand("https://example.com"))
    }
}
