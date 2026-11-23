package at.salbert.messagereuse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSupportSettingsTest {
    @Test
    fun emptyAndWhitespaceKeysAreRejected() {
        assertEquals("Enter an API key.", ApiKeyValidator.validate(""))
        assertEquals("Enter an API key.", ApiKeyValidator.validate("   "))
        assertEquals("The API key must not contain whitespace.", ApiKeyValidator.validate("a b"))
    }

    @Test
    fun validKeyIsAcceptedAndMasked() {
        val key = "AIza" + "a".repeat(35)
        assertNull(ApiKeyValidator.validate(key))
        assertEquals("••••••••aaaa", ApiKeyValidator.mask(key))
        assertNull(ApiKeyValidator.validate("AIza" + "b".repeat(39)))
        assertNull(ApiKeyValidator.validate("AIza" + "c".repeat(45)))
    }

    @Test
    fun authorizationKeyIsCleanedSavedAndMasked() {
        val key = "AQ." + "aB0_-.".repeat(60)
        val keyStore = FakeApiKeyStore()
        val settings = AiSupportSettings(FakeModeStore(), keyStore)

        assertNull(settings.saveApiKey("  \"$key\"  "))
        assertEquals(key, keyStore.read())
        assertEquals(AiSupportMode.API_KEY, settings.state().mode)
        assertEquals("••••••••0_-.", ApiKeyValidator.mask(key))
    }

    @Test
    fun missingAndCorruptModesDefaultToNoAi() {
        val modeStore = FakeModeStore()
        val settings = AiSupportSettings(modeStore, FakeApiKeyStore())
        assertEquals(AiSupportMode.NONE, settings.state().mode)

        modeStore.value = "not-a-mode"
        assertEquals(AiSupportMode.NONE, settings.state().mode)
    }

    @Test
    fun modePersistsAndNoAiRemovesCredential() {
        val modeStore = FakeModeStore()
        val keyStore = FakeApiKeyStore()
        val settings = AiSupportSettings(modeStore, keyStore)
        assertNull(settings.saveApiKey("AIza" + "b".repeat(35)))
        assertEquals(AiSupportMode.API_KEY, settings.state().mode)
        assertTrue(settings.state().hasApiKey)

        assertNull(settings.setMode(AiSupportMode.NONE))
        assertEquals(AiSupportMode.NONE, settings.state().mode)
        assertFalse(settings.state().hasApiKey)
    }

    @Test
    fun localModeRetainsNonSecretCredentialPresenceWithoutReadingSecret() {
        val modeStore = FakeModeStore()
        val keyStore = CountingApiKeyStore()
        val settings = AiSupportSettings(modeStore, keyStore)
        assertNull(settings.saveApiKey("AIza" + "b".repeat(35)))
        keyStore.reads = 0

        assertNull(settings.setMode(AiSupportMode.LOCAL))
        assertTrue(settings.state().hasApiKey)
        assertEquals(0, keyStore.reads)
    }

    @Test
    fun failedModePersistenceDoesNotExposeRawFailure() {
        val settings = AiSupportSettings(FailingModeStore(), FakeApiKeyStore())
        assertEquals("The AI support mode could not be saved.", settings.setMode(AiSupportMode.LOCAL))
    }

    @Test
    fun noAiModeDoesNotReadCredential() {
        val keyStore = CountingApiKeyStore()
        val settings = AiSupportSettings(FakeModeStore("NONE"), keyStore)

        assertEquals(AiSupportMode.NONE, settings.state().mode)
        assertFalse(settings.state().hasApiKey)
        assertEquals(0, keyStore.reads)
    }

    private class FakeModeStore(var value: String? = null) : AiModeStore {
        override fun read(): String? = value
        override fun write(value: String) {
            this.value = value
        }
    }

    private class FailingModeStore : AiModeStore {
        override fun read(): String? = null
        override fun write(value: String) = error("private failure")
    }

    private class FakeApiKeyStore : ApiKeyStore {
        private var value: String? = null
        override fun read(): String? = value
        override fun write(value: String) {
            this.value = value
        }
        override fun clear() {
            value = null
        }
    }

    private class CountingApiKeyStore : ApiKeyStore {
        var reads = 0
        override fun read(): String? {
            reads++
            return "should-not-be-read"
        }
        override fun write(value: String) = Unit
        override fun clear() = Unit
    }
}
