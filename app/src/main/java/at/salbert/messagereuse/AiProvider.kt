package at.salbert.messagereuse

/** Sanitized result contract shared by local, online, and disabled modes. */
sealed interface AiResult {
    data class Success(val text: String) : AiResult
    data class Failure(val reason: AiFailure) : AiResult
}

/** User-safe failure categories; raw provider details never cross this boundary. */
enum class AiFailure {
    DISABLED,
    UNAVAILABLE,
    MISSING_CREDENTIAL,
    INVALID_INPUT,
    NETWORK,
    AUTHORIZATION,
    RATE_LIMIT,
    MODEL_UNAVAILABLE,
    SERVICE_UNAVAILABLE,
    PROVIDER,
    INTERNAL
}

/** Provider contract for message optimization. */
interface AiProvider {
    suspend fun optimize(sourceText: String): AiResult
}

/** Routes a request to exactly the selected provider without implicit fallback. */
class AiProviderRouter(
    private val settings: AiSupportStateSource,
    private val localProvider: AiProvider,
    private val apiProvider: AiProvider
) : AiProvider {
    override suspend fun optimize(sourceText: String): AiResult {
        if (sourceText.isBlank()) return AiResult.Failure(AiFailure.INVALID_INPUT)
        val state = settings.state()
        return try {
            when (state.mode) {
                AiSupportMode.NONE -> AiResult.Failure(AiFailure.DISABLED)
                AiSupportMode.LOCAL -> {
                    if (state.localAvailability != LocalAvailability.AVAILABLE) {
                        AiResult.Failure(AiFailure.UNAVAILABLE)
                    } else {
                        localProvider.optimize(sourceText)
                    }
                }
                AiSupportMode.API_KEY -> {
                    if (!state.hasApiKey) AiResult.Failure(AiFailure.MISSING_CREDENTIAL)
                    else apiProvider.optimize(sourceText)
                }
            }
        } catch (_: Exception) {
            AiResult.Failure(AiFailure.INTERNAL)
        }
    }
}
