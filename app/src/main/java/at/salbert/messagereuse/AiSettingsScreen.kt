package at.salbert.messagereuse

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AppGreen = Color(0xFF245B45)

private val LightGreenColorScheme = lightColorScheme(
    primary = AppGreen,
    onPrimary = Color.White,
    primaryContainer = AppGreen,
    onPrimaryContainer = Color.White,
    secondary = AppGreen,
    onSecondary = Color.White,
    tertiary = AppGreen,
    onTertiary = Color.White
)

private val DarkGreenColorScheme = darkColorScheme(
    primary = Color(0xFF4DB6AC),
    onPrimary = Color.Black,
    primaryContainer = AppGreen,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF4DB6AC),
    onSecondary = Color.Black,
    tertiary = Color(0xFF4DB6AC)
)

/**
 * Renders the persisted AI mode, local capability status, and protected-key
 * controls. Transient input and error state is saveable so recreation does not
 * discard an in-progress settings operation.
 */
@Composable
fun AiSettingsScreen(
    settings: AiSupportSettings,
    localProvider: LocalAvailabilitySource,
    onBack: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var state by remember { mutableStateOf(settings.state()) }
    var keyInput by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var checkingLocal by rememberSaveable { mutableStateOf(false) }

    fun refreshState() {
        state = settings.state()
    }

    fun handleBack() {
        val currentState = settings.state()
        if (currentState.mode == AiSupportMode.API_KEY) {
            if (!currentState.hasApiKey) {
                error = "Save a valid API key or select another AI mode before leaving."
                return
            }
            if (keyInput.isNotBlank()) {
                val validationError = ApiKeyValidator.validate(keyInput)
                if (validationError != null) {
                    error = validationError
                    return
                }
            }
        }
        onBack()
    }

    BackHandler {
        handleBack()
    }

    LaunchedEffect(Unit) {
        checkingLocal = true
        val availability = localProvider.availability()
        settings.setLocalAvailability(availability)
        refreshState()
        checkingLocal = false
    }

    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkGreenColorScheme else LightGreenColorScheme
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
            ) {
                // Top Navbar matching the Edit Dialog style
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(AppGreen)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { handleBack() },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = "Back"
                                text = AnnotatedString("Back")
                            }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Settings",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // Scrollable main content body
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Choose how message optimization is provided.")
                    ModeChoice(
                        label = "Local model",
                        selected = state.mode == AiSupportMode.LOCAL,
                        enabled = !checkingLocal && state.localAvailability == LocalAvailability.AVAILABLE,
                        onClick = {
                            error = settings.setMode(AiSupportMode.LOCAL)
                            refreshState()
                        }
                    )
                    Text(
                        if (checkingLocal) "Checking local model availability..."
                        else when (state.localAvailability) {
                            LocalAvailability.AVAILABLE -> "Local model available"
                            LocalAvailability.UNAVAILABLE -> "Local model unavailable"
                            LocalAvailability.UNKNOWN -> "Local model availability unknown"
                        }
                    )
                    ModeChoice(
                        label = "Gemini API key",
                        selected = state.mode == AiSupportMode.API_KEY,
                        onClick = {
                            error = settings.setMode(AiSupportMode.API_KEY)
                            refreshState()
                        }
                    )
                    if (state.mode == AiSupportMode.API_KEY && state.hasApiKey) {
                        Text("Saved key: ${settings.maskedApiKey()}")
                    }
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = {
                            keyInput = it
                            error = null
                        },
                        label = { Text("API key") },
                        supportingText = { Text(error.orEmpty()) },
                        isError = error != null,
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            try {
                                uriHandler.openUri("https://aistudio.google.com/api-keys")
                            } catch (_: ActivityNotFoundException) {
                                error = "No browser is available to open Google AI Studio."
                            }
                        }) {
                            Text("Create key")
                        }
                        Button(onClick = {
                            error = settings.saveApiKey(keyInput)
                            if (error == null) {
                                keyInput = ""
                                refreshState()
                            }
                        }) {
                            Text("Save")
                        }
                        TextButton(onClick = {
                            error = settings.removeApiKey()
                            keyInput = ""
                            refreshState()
                        }) {
                            Text("Remove")
                        }
                    }
                    ModeChoice(
                        label = "No AI support",
                        selected = state.mode == AiSupportMode.NONE,
                        onClick = {
                            error = settings.setMode(AiSupportMode.NONE)
                            keyInput = ""
                            refreshState()
                        }
                    )
                    Text("No AI support is the default and does not send message content.")
                }
            }
        }
    }
}

@Composable
private fun ModeChoice(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        RadioButton(selected = selected, onClick = onClick, enabled = enabled)
        TextButton(onClick = onClick, enabled = enabled) { Text(label) }
    }
}
