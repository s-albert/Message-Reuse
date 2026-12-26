package at.salbert.messagereuse

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AiSettingsComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun moreMenuExposesReorderThenSettings() {
        composeRule.setContent {
            MoreMenu(
                reordering = false,
                onReorder = {},
                onSettings = {},
                onExport = {},
                onFeedback = {},
                onInfo = {}
            )
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Reorder messages").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Export messages").assertIsDisplayed()
    }

    @Test
    fun settingsProvidesAccessibleChoicesAndBackNavigation() {
        var backPressed = false
        val settings = AiSupportSettings(FakeModeStore(), FakeApiKeyStore())
        composeRule.setContent {
            AiSettingsScreen(
                settings = settings,
                localProvider = LocalAvailabilitySource { LocalAvailability.AVAILABLE },
                onBack = { backPressed = true }
            )
        }

        composeRule.onNodeWithText("Local model").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("API key").assertIsDisplayed()
        composeRule.onNodeWithText("No AI support").assertIsDisplayed()
        composeRule.onNodeWithText("Back").performClick()
        assertTrue(backPressed)
    }

    @Test
    fun unavailableLocalModelCannotBeSelected() {
        val settings = AiSupportSettings(FakeModeStore(), FakeApiKeyStore())
        composeRule.setContent {
            AiSettingsScreen(
                settings = settings,
                localProvider = LocalAvailabilitySource { LocalAvailability.UNAVAILABLE },
                onBack = {}
            )
        }

        composeRule.onNodeWithText("Local model unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Local model").assertIsNotEnabled()
        composeRule.onNodeWithText("API key").assertIsEnabled()
        composeRule.onNodeWithText("No AI support").assertIsEnabled()
    }

    @Test
    fun settingsBlocksBackWhenApiKeyModeSelectedWithoutKey() {
        var backPressed = false
        val settings = AiSupportSettings(FakeModeStore("API_KEY"), FakeApiKeyStore())
        composeRule.setContent {
            AiSettingsScreen(
                settings = settings,
                localProvider = LocalAvailabilitySource { LocalAvailability.AVAILABLE },
                onBack = { backPressed = true }
            )
        }

        composeRule.onNodeWithText("Back").performClick()
        assertFalse(backPressed)
        composeRule.onNodeWithText("Save a valid API key or select another AI mode before leaving.").assertIsDisplayed()
    }

    @Test
    fun settingsRendersWithLargeText() {
        val settings = AiSupportSettings(FakeModeStore(), FakeApiKeyStore())
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = LocalDensity.current.density,
                    fontScale = 2f
                )
            ) {
                AiSettingsScreen(
                    settings = settings,
                    localProvider = LocalAvailabilitySource { LocalAvailability.UNKNOWN },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("No AI support").assertIsDisplayed()
    }

    private class FakeModeStore(var value: String? = null) : AiModeStore {
        override fun read(): String? = value
        override fun write(value: String) {
            this.value = value
        }
    }

    private class FakeApiKeyStore : ApiKeyStore {
        override fun read(): String? = null
        override fun write(value: String) = Unit
        override fun clear() = Unit
    }
}
