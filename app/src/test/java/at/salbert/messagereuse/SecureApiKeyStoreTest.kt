package at.salbert.messagereuse

import org.junit.Assert.assertEquals
import org.junit.Test

class SecureApiKeyStoreTest {
    @Test
    fun maskNeverReturnsTheCompleteKey() {
        val key = "test-key-1234"
        val masked = ApiKeyValidator.mask(key)
        assertEquals("••••••••1234", masked)
    }

    @Test
    fun unsafeHeaderCharactersAreRejected() {
        assertEquals(
            "The API key contains unsupported characters.",
            ApiKeyValidator.validate("AQ.test\u0000key")
        )
    }

    @Test
    fun oversizedKeyIsRejected() {
        assertEquals(
            "The API key is too long.",
            ApiKeyValidator.validate("AIza" + "x".repeat(4093))
        )
    }

    @Test
    fun providerRejectionIsMappedWithoutRawDetails() {
        assertEquals(AiFailure.PROVIDER, GeminiApiProvider.aiFailureForHttpCode(400))
        assertEquals(AiFailure.AUTHORIZATION, GeminiApiProvider.aiFailureForHttpCode(401))
        assertEquals(AiFailure.AUTHORIZATION, GeminiApiProvider.aiFailureForHttpCode(403))
        assertEquals(AiFailure.MODEL_UNAVAILABLE, GeminiApiProvider.aiFailureForHttpCode(404))
        assertEquals(AiFailure.RATE_LIMIT, GeminiApiProvider.aiFailureForHttpCode(429))
        assertEquals(AiFailure.SERVICE_UNAVAILABLE, GeminiApiProvider.aiFailureForHttpCode(503))
    }
}
