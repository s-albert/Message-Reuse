package at.salbert.messagereuse

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecureApiKeyStoreDeviceTest {
    @Test
    fun credentialSurvivesReopeningReplacementAndRemoval() {
        // Test-package preferences keep the user\'s stored credential untouched.
        val context = InstrumentationRegistry.getInstrumentation().context
        val store = SecureApiKeyStore(context)
        try {
            store.write("AQ." + "synthetic_".repeat(60))
            assertEquals("AQ." + "synthetic_".repeat(60), SecureApiKeyStore(context).read())
            store.write("AIza" + "a".repeat(35))
            assertEquals("AIza" + "a".repeat(35), SecureApiKeyStore(context).read())
            store.clear()
            assertNull(SecureApiKeyStore(context).read())
        } finally {
            store.clear()
        }
    }
}
