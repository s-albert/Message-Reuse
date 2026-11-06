package at.salbert.messagereuse

import android.content.Context

/** Keep the NativeScript preference file and JSON schema for in-place upgrades. */
class MessageRepository(context: Context) {
    private val preferences = context.getSharedPreferences("prefs.db", Context.MODE_PRIVATE)

    fun load(): List<Message> {
        val stored = preferences.getString("messages", null)
        return if (stored != null) MessageCodec.decode(stored) else listOf(
            Message("Welcome", "Swipe left to edit, right to share. Tap for all actions. Use Reorder to drag messages."),
            Message("Sample", "It is #TIME. Sorry, I am late, but will be there in 15 mins...")
        )
    }

    fun save(messages: List<Message>) {
        check(preferences.edit().putString("messages", MessageCodec.encode(messages)).commit()) {
            "Messages could not be saved. Please try again."
        }
    }
}
