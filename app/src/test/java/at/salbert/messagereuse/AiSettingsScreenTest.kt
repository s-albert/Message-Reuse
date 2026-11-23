package at.salbert.messagereuse

import org.junit.Assert.assertEquals
import org.junit.Test

class AiSettingsScreenTest {
    @Test
    fun settingsStateRepresentsEachSelectableMode() {
        assertEquals(
            AiSupportMode.LOCAL,
            AiSupportState(AiSupportMode.LOCAL, LocalAvailability.AVAILABLE, false).mode
        )
        assertEquals(
            AiSupportMode.API_KEY,
            AiSupportState(AiSupportMode.API_KEY, LocalAvailability.UNKNOWN, true).mode
        )
        assertEquals(
            AiSupportMode.NONE,
            AiSupportState(AiSupportMode.NONE, LocalAvailability.UNKNOWN, false).mode
        )
    }

    @Test
    fun settingsStateKeepsLocalAvailabilityIndependentOfMode() {
        assertEquals(
            LocalAvailability.UNAVAILABLE,
            AiSupportState(AiSupportMode.LOCAL, LocalAvailability.UNAVAILABLE, false)
                .localAvailability
        )
    }
}
