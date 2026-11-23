package at.salbert.messagereuse

import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Adapter for the device-local Gemini Nano provider. */
class LocalAiProvider : AiProvider, LocalAvailabilitySource {
    private var model: GenerativeModel? = null

    override suspend fun availability(): LocalAvailability = try {
        val status = withContext(Dispatchers.IO) {
            getModel().checkStatus()
        }
        if (status == FeatureStatus.AVAILABLE) LocalAvailability.AVAILABLE
        else LocalAvailability.UNAVAILABLE
    } catch (_: Exception) {
        LocalAvailability.UNAVAILABLE
    }

    override suspend fun optimize(sourceText: String): AiResult = try {
        val response = withContext(Dispatchers.IO) {
            getModel().generateContent(AiOptimizer.buildPrompt(sourceText))
        }
        val rawText = response.candidates.firstOrNull()?.text ?: ""
        val result = AiOptimizer.sanitizeResult(sourceText, rawText)
        if (result.isBlank()) AiResult.Failure(AiFailure.PROVIDER) else AiResult.Success(result)
    } catch (_: Exception) {
        AiResult.Failure(AiFailure.PROVIDER)
    }

    fun close() {
        model?.close()
        model = null
    }

    private fun getModel(): GenerativeModel {
        if (model == null) model = Generation.getClient()
        return model!!
    }
}
