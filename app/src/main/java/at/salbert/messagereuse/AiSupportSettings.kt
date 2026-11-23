package at.salbert.messagereuse

import android.content.Context

/** User-selected policy controlling whether and where AI requests are sent. */
enum class AiSupportMode {
    LOCAL,
    API_KEY,
    NONE
}

/** Runtime capability state for the on-device model. */
enum class LocalAvailability {
    AVAILABLE,
    UNAVAILABLE,
    UNKNOWN
}

/** Persisted mode plus runtime capability and protected-credential state. */
data class AiSupportState(
    val mode: AiSupportMode,
    val localAvailability: LocalAvailability,
    val hasApiKey: Boolean
)

/** Read-only state boundary used by routing and deterministic tests. */
interface AiSupportStateSource {
    fun state(): AiSupportState
}

/** Storage boundary that keeps API-key handling separate from mode state. */
interface ApiKeyStore {
    fun read(): String?
    fun write(value: String)
    fun clear()
}

/** Non-secret presence metadata for the separately protected API credential. */
interface ApiKeyPresenceStore {
    fun read(): Boolean
    fun write(value: Boolean)
}

/** Persistence boundary for the non-secret selected AI mode. */
interface AiModeStore {
    fun read(): String?
    fun write(value: String)
}

/** Availability source used by the Compose settings surface. */
fun interface LocalAvailabilitySource {
    suspend fun availability(): LocalAvailability
}

/** Validates and masks credentials without returning secret material in errors. */
object ApiKeyValidator {
    fun clean(value: String): String = value
        .replace("\uFEFF", "")
        .replace("\u200B", "")
        .trim()
        .removeSurrounding("\"", "\"")
        .removeSurrounding("'", "'")
        .trim()

    fun validate(value: String): String? {
        val cleaned = clean(value)
        return when {
            cleaned.isEmpty() -> "Enter an API key."
            cleaned.length > 4096 -> "The API key is too long."
            cleaned.any { it.isWhitespace() } -> "The API key must not contain whitespace."
            cleaned.any { it.code !in 33..126 } -> "The API key contains unsupported characters."
            else -> null
        }
    }

    fun mask(value: String?): String =
        if (value.isNullOrEmpty()) "" else "••••••••" + clean(value).takeLast(4)

    // Credentials are opaque: Google supports both standard and authorization keys.
    // Only Gemini can determine whether a credential is valid.
}

/**
 * Stores the non-secret mode beside the legacy message preferences while
 * delegating the secret itself to a protected [ApiKeyStore].
 */
class AiSupportSettings(
    private val modeStore: AiModeStore,
    private val apiKeyStore: ApiKeyStore,
    private val apiKeyPresenceStore: ApiKeyPresenceStore
) : AiSupportStateSource {
    private var localAvailability = LocalAvailability.UNKNOWN

    constructor(context: Context, apiKeyStore: ApiKeyStore) : this(
        SharedPreferencesAiModeStore(context),
        apiKeyStore,
        SharedPreferencesAiKeyPresenceStore(context)
    )

    constructor(modeStore: AiModeStore, apiKeyStore: ApiKeyStore) : this(
        modeStore,
        apiKeyStore,
        InMemoryApiKeyPresenceStore()
    )

    override fun state(): AiSupportState {
        val mode = modeStore.read()?.let {
            runCatching { AiSupportMode.valueOf(it) }.getOrDefault(AiSupportMode.NONE)
        } ?: AiSupportMode.NONE
        return AiSupportState(
            mode = mode,
            localAvailability = localAvailability,
            hasApiKey = if (mode == AiSupportMode.API_KEY) {
                runCatching { !apiKeyStore.read().isNullOrEmpty() }.getOrDefault(false)
            } else {
                apiKeyPresenceStore.read()
            }
        )
    }

    fun setLocalAvailability(value: LocalAvailability) {
        localAvailability = value
    }

    fun setMode(mode: AiSupportMode): String? {
        if (mode == AiSupportMode.NONE) {
            if (runCatching { apiKeyStore.clear() }.isFailure) {
                return "The API key could not be removed."
            }
            if (runCatching { apiKeyPresenceStore.write(false) }.isFailure) {
                return "The API key presence could not be updated."
            }
        }
        if (runCatching { modeStore.write(mode.name) }.isFailure) {
            return "The AI support mode could not be saved."
        }
        return null
    }

    fun saveApiKey(value: String): String? {
        val cleaned = ApiKeyValidator.clean(value)
        val error = ApiKeyValidator.validate(cleaned)
        if (error != null) return error
        return runCatching {
            apiKeyStore.write(cleaned)
            apiKeyPresenceStore.write(true)
            setMode(AiSupportMode.API_KEY)
        }.fold(
            onSuccess = { it },
            onFailure = { "The API key could not be saved." }
        )
    }

    fun removeApiKey(): String? {
        return runCatching {
            apiKeyStore.clear()
            apiKeyPresenceStore.write(false)
        }
            .fold(onSuccess = { null }, onFailure = { "The API key could not be removed." })
    }

    fun maskedApiKey(): String = ApiKeyValidator.mask(runCatching { apiKeyStore.read() }.getOrNull())

}

private class SharedPreferencesAiModeStore(context: Context) : AiModeStore {
    private val preferences = context.getSharedPreferences("prefs.db", Context.MODE_PRIVATE)

    override fun read(): String? = preferences.getString(KEY_MODE, null)

    override fun write(value: String) {
        check(preferences.edit().putString(KEY_MODE, value).commit()) {
            "The AI support mode could not be saved."
        }
    }

    companion object {
        private const val KEY_MODE = "ai_support_mode"
    }
}

private class SharedPreferencesAiKeyPresenceStore(context: Context) : ApiKeyPresenceStore {
    private val preferences = context.getSharedPreferences("prefs.db", Context.MODE_PRIVATE)

    override fun read(): Boolean = preferences.getBoolean(KEY_PRESENT, false)

    override fun write(value: Boolean) {
        check(preferences.edit().putBoolean(KEY_PRESENT, value).commit()) {
            "The API key presence could not be updated."
        }
    }

    companion object {
        private const val KEY_PRESENT = "ai_api_key_present"
    }
}

private class InMemoryApiKeyPresenceStore : ApiKeyPresenceStore {
    private var value = false

    override fun read(): Boolean = value

    override fun write(value: Boolean) {
        this.value = value
    }
}
