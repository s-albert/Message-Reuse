package at.salbert.messagereuse

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AiProviderRoutingTest {
    @Test
    fun noneModeDoesNotCallAnyProvider() = runBlocking {
        val local = CountingProvider(AiResult.Success("local"))
        val api = CountingProvider(AiResult.Success("api"))
        val router = AiProviderRouter(
            FakeSettings(AiSupportState(AiSupportMode.NONE, LocalAvailability.UNKNOWN, false)),
            local,
            api
        )

        assertEquals(AiResult.Failure(AiFailure.DISABLED), router.optimize("hello"))
        assertEquals(0, local.calls)
        assertEquals(0, api.calls)
    }

    @Test
    fun localModeDoesNotFallBackWhenUnavailable() = runBlocking {
        val local = CountingProvider(AiResult.Success("local"))
        val api = CountingProvider(AiResult.Success("api"))
        val router = AiProviderRouter(
            FakeSettings(AiSupportState(AiSupportMode.LOCAL, LocalAvailability.UNAVAILABLE, true)),
            local,
            api
        )

        assertEquals(AiResult.Failure(AiFailure.UNAVAILABLE), router.optimize("hello"))
        assertEquals(0, local.calls)
        assertEquals(0, api.calls)
    }

    @Test
    fun apiModeRequiresCredentialAndRoutesOnlyToApiProvider() = runBlocking {
        val api = CountingProvider(AiResult.Success("api"))
        val router = AiProviderRouter(
            FakeSettings(AiSupportState(AiSupportMode.API_KEY, LocalAvailability.AVAILABLE, true)),
            CountingProvider(AiResult.Success("local")),
            api
        )

        assertEquals(AiResult.Success("api"), router.optimize("hello"))
        assertEquals(1, api.calls)
    }

    @Test
    fun blankSourceTextIsRejectedBeforeProviderSelection() = runBlocking {
        val router = AiProviderRouter(
            FakeSettings(AiSupportState(AiSupportMode.LOCAL, LocalAvailability.AVAILABLE, false)),
            CountingProvider(AiResult.Success("local")),
            CountingProvider(AiResult.Success("api"))
        )

        assertEquals(AiResult.Failure(AiFailure.INVALID_INPUT), router.optimize(" "))
    }

    @Test
    fun providerExceptionsBecomeSanitizedFailuresAndPreserveSettings() = runBlocking {
        val settings = FakeSettings(
            AiSupportState(AiSupportMode.LOCAL, LocalAvailability.AVAILABLE, false)
        )
        val router = AiProviderRouter(
            settings,
            object : AiProvider {
                override suspend fun optimize(sourceText: String): AiResult {
                    error("secret provider response")
                }
            },
            CountingProvider(AiResult.Success("api"))
        )

        assertEquals(AiResult.Failure(AiFailure.INTERNAL), router.optimize("hello"))
        assertEquals(AiSupportMode.LOCAL, settings.state().mode)
    }

    private class FakeSettings(private val value: AiSupportState) : AiSupportStateSource {
        override fun state(): AiSupportState = value
    }

    private class CountingProvider(private val result: AiResult) : AiProvider {
        var calls = 0
        override suspend fun optimize(sourceText: String): AiResult {
            calls++
            return result
        }
    }
}
