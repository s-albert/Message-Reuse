package at.salbert.messagereuse

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.compose.ui.platform.ComposeView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var repository: MessageRepository
    private var messages = mutableListOf<Message>()
    private var messagesLoaded = false
    private lateinit var root: LinearLayout
    private lateinit var adapter: MessagesAdapter
    private var editing = false
    private var editIndex = -1
    private var original = Message()
    private lateinit var titleInput: EditText
    private lateinit var textInput: EditText
    private var reordering = false
    private var settingsVisible = false
    private val geoShare by lazy { GeoShare(this) { message, link -> shareExpanded(message, link) } }

    private val mainScope = CoroutineScope(Dispatchers.Main + Job())
    private val exportMessages = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            if (!messagesLoaded) {
                AlertDialog.Builder(this).setMessage("Messages could not be read, so nothing was exported.")
                    .setPositiveButton("OK", null).show()
            } else {
                val snapshot = messages.toList()
                mainScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            val stream = contentResolver.openOutputStream(uri)
                                ?: throw java.io.IOException("Could not open the selected file.")
                            stream.bufferedWriter(Charsets.UTF_8).use { it.write(MessageCodec.encode(snapshot)) }
                        }
                        Toast.makeText(this@MainActivity, "Messages exported", Toast.LENGTH_SHORT).show()
                    } catch (_: java.io.IOException) {
                        AlertDialog.Builder(this@MainActivity).setMessage("Could not export messages. Please try again.")
                            .setPositiveButton("OK", null).show()
                    } catch (_: SecurityException) {
                        AlertDialog.Builder(this@MainActivity).setMessage("Could not access the selected file.")
                            .setPositiveButton("OK", null).show()
                    }
                }
            }
        }
    }
    private lateinit var aiSettings: AiSupportSettings
    private lateinit var localAiProvider: LocalAiProvider
    private lateinit var aiProvider: AiProviderRouter
    private var isAiOptimizing = false
    private var isApplyingHistory = false
    private val undoStack = mutableListOf<Message>()
    private val redoStack = mutableListOf<Message>()

    private fun checkGeminiNanoAvailability(onComplete: (() -> Unit)? = null) {
        mainScope.launch {
            aiSettings.setLocalAvailability(localAiProvider.availability())
            onComplete?.invoke()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == GeoShare.REQUEST) geoShare.permissionResult()
    }

    override fun onStop() {
        geoShare.stop()
        super.onStop()
    }

    override fun onDestroy() {
        geoShare.cancel()
        mainScope.cancel()
        localAiProvider.close()
        super.onDestroy()
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) { handleBack() }
        }
        repository = MessageRepository(this)
        val apiKeyStore = SecureApiKeyStore(this)
        aiSettings = AiSupportSettings(this, apiKeyStore)
        localAiProvider = LocalAiProvider()
        aiProvider = AiProviderRouter(aiSettings, localAiProvider, GeminiApiProvider(apiKeyStore))
        try {
            messages = repository.load().toMutableList()
            messagesLoaded = true
        } catch (e: Exception) {
            // Do not replace malformed legacy data with samples or an empty list.
            AlertDialog.Builder(this).setTitle("Unable to read saved messages")
                .setMessage("Your stored data has been left untouched. " + e.localizedMessage)
                .setPositiveButton("Close") { _, _ -> finish() }.setCancelable(false).show()
            return
        }
        reordering = state?.getBoolean("reordering") ?: false
        settingsVisible = state?.getBoolean("settingsVisible") ?: false
        if (settingsVisible) {
            showSettings()
        } else if (state?.getBoolean("editing") == true) {
            editIndex = state.getInt("editIndex", -1)
            original = Message(state.getString("originalTitle", ""), state.getString("originalText", ""))
            showEditor(editIndex, Message(state.getString("draftTitle", ""), state.getString("draftText", "")), original)
        } else showMessages()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(8), dp(16), dp(8))
    }

    private fun screen(title: String): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val background = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.colorBackground, background, true)
            setBackgroundColor(background.data)
        }
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val padding = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars() or
                    android.view.WindowInsets.Type.displayCutout()
                )
                view.setPadding(padding.left, padding.top, padding.right, padding.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
            setBackgroundColor(Color.rgb(36, 91, 69))
        }
        toolbar.addView(TextView(this).apply {
            text = title
            textSize = 20f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, dp(64), 1f).apply { gravity = Gravity.CENTER_VERTICAL })
        root.addView(toolbar)
        return toolbar
    }

    private fun iconButton(label: String, icon: Int, onToolbar: Boolean) = ImageButton(this).apply {
        setImageResource(icon)
        imageTintList = android.content.res.ColorStateList.valueOf(
            if (onToolbar) Color.WHITE else Color.rgb(36, 91, 69)
        )
        contentDescription = label
        if (android.os.Build.VERSION.SDK_INT >= 26) tooltipText = label
        else setOnLongClickListener {
            Toast.makeText(this@MainActivity, label, Toast.LENGTH_SHORT).show()
            true
        }
        val background = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, background, true)
        setBackgroundResource(background.resourceId)
        setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
    }

    private fun action(parent: LinearLayout, label: String, run: () -> Unit) {
        val icon = when (label) {
            "Add" -> R.drawable.ic_add
            "Back" -> R.drawable.ic_back
            "Undo" -> R.drawable.ic_undo
            "Redo" -> R.drawable.ic_redo
            "AI" -> R.drawable.ic_ai
            "Save" -> R.drawable.ic_save
            else -> error("Unknown action: $label")
        }
        parent.addView(iconButton(label, icon, label == "Add" || label == "Back").apply {
            setOnClickListener { run() }
        })
    }

    private fun showMessages() {
        editing = false
        settingsVisible = false
        val toolbar = screen("Message re-use")
        action(toolbar, "Add") { showEditor(-1) }
        toolbar.addView(ComposeView(this).apply {
            setContent {
                MoreMenu(
                    reordering = reordering,
                    onReorder = { reordering = !reordering; showMessages() },
                    onSettings = { showSettings() },
                    onExport = { exportMessages.launch("message-reuse.json") },
                    onFeedback = { feedback() },
                    onInfo = {
                        AlertDialog.Builder(this@MainActivity).setTitle("Info")
                            .setIcon(applicationInfo.loadIcon(packageManager))
                            .setMessage("Message re-use " + BuildConfig.VERSION_NAME + " by S.Albert")
                            .setPositiveButton("OK", null).show()
                    }
                )
            }
        }, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            gravity = Gravity.CENTER_VERTICAL
        })
        val instructions = TextView(this).apply {
            text = when {
                messages.isEmpty() -> "No messages yet. Tap + to create one."
                reordering -> "Touch and hold a message to drag it. Use the 3 dots menu to quit reorder mode."
                else -> "Swipe left to 'edit', swipe right to 'share' messages. Tap for all actions incl. 'delete'."
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val list = RecyclerView(this).apply { layoutManager = LinearLayoutManager(this@MainActivity) }
        adapter = MessagesAdapter()
        list.adapter = adapter
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(View(this).apply {
            val colors = obtainStyledAttributes(intArrayOf(android.R.attr.textColorSecondary))
            try {
                setBackgroundColor(colors.getColor(0, Color.GRAY))
            } finally {
                colors.recycle()
            }
            alpha = 0.25f
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(-1, dp(1)))
        root.addView(instructions)
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            if (reordering) ItemTouchHelper.UP or ItemTouchHelper.DOWN else 0,
            if (reordering) 0 else ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(rv: RecyclerView, from: RecyclerView.ViewHolder, to: RecyclerView.ViewHolder): Boolean {
                val source = from.adapterPosition
                val target = to.adapterPosition
                if (source < 0 || target < 0) return false
                val next = messages.toMutableList()
                next.add(target, next.removeAt(source))
                if (!persist(next)) return false
                adapter.notifyItemMoved(source, target)
                return true
            }
            override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) {
                val index = holder.adapterPosition
                if (index < 0) return
                adapter.notifyItemChanged(index)
                if (direction == ItemTouchHelper.RIGHT) share(messages[index]) else showEditor(index)
            }
        }).attachToRecyclerView(list)
        setContentView(root)
        root.requestApplyInsets()
    }

    private fun showSettings() {
        settingsVisible = true
        setContentView(ComposeView(this).apply {
            id = R.id.ai_settings_compose
            setContent {
                AiSettingsScreen(
                    settings = aiSettings,
                    localProvider = localAiProvider,
                    onBack = {
                        settingsVisible = false
                        showMessages()
                    }
                )
            }
        })
    }

    private inner class MessagesAdapter : RecyclerView.Adapter<MessagesAdapter.Holder>() {
        inner class Holder(val box: LinearLayout, val heading: TextView, val body: TextView, val handle: ImageView) :
            RecyclerView.ViewHolder(box)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val box = column()
            box.layoutParams = RecyclerView.LayoutParams(-1, -2)
            box.minimumHeight = dp(80)
            box.orientation = LinearLayout.HORIZONTAL
            box.gravity = Gravity.CENTER_VERTICAL
            val handle = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_reorder)
                val colors = obtainStyledAttributes(intArrayOf(android.R.attr.textColorSecondary))
                try {
                    imageTintList = colors.getColorStateList(0)
                } finally {
                    colors.recycle()
                }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                setPadding(0, dp(12), dp(16), dp(12))
            }
            box.addView(handle, LinearLayout.LayoutParams(dp(40), dp(48)))
            val content = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            box.addView(content, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val heading = TextView(this@MainActivity).apply { textSize = 18f; setTypeface(null, android.graphics.Typeface.BOLD) }
            val body = TextView(this@MainActivity).apply { textSize = 16f }
            content.addView(heading)
            content.addView(body)
            return Holder(box, heading, body, handle)
        }
        override fun getItemCount() = messages.size
        override fun onBindViewHolder(holder: Holder, position: Int) {
            val message = messages[position]
            holder.handle.setImageResource(if (reordering) R.drawable.ic_reorder else R.drawable.ic_arrow_right)
            holder.heading.text = message.title
            holder.heading.visibility = if (message.title.isEmpty()) View.GONE else View.VISIBLE
            holder.body.text = message.text
            holder.body.maxLines = if (message.title.isEmpty()) Int.MAX_VALUE else 3
            holder.box.setOnClickListener {
                val index = holder.adapterPosition
                if (index >= 0 && !reordering) messageActions(index)
            }
        }
    }

    private fun messageActions(index: Int) {
        AlertDialog.Builder(this).setTitle(messages[index].title.ifEmpty { "Message" })
            .setItems(arrayOf("Share", "Edit", "Delete")) { _, action ->
                when (action) {
                    0 -> share(messages[index])
                    1 -> showEditor(index)
                    2 -> AlertDialog.Builder(this).setTitle("Delete message?")
                        .setMessage("Delete " + messages[index].title.ifEmpty { "this message" } + "?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete") { _, _ ->
                            val next = messages.toMutableList().apply { removeAt(index) }
                            if (persist(next)) showMessages()
                        }.show()
                }
            }.show()
    }

    private fun showEditor(index: Int, draft: Message? = null, backup: Message? = null) {
        editing = true
        editIndex = index
        undoStack.clear()
        redoStack.clear()
        original = backup ?: if (index >= 0) messages[index] else Message()
        val value = draft ?: original
        val toolbar = screen(if (index < 0) "New message" else "Edit message")
        toolbar.addView(iconButton("Back", R.drawable.ic_back, true).apply {
            setOnClickListener { leaveEditor() }
        }, 0)
        val aiButton = iconButton("Optimize with AI", R.drawable.ic_ai, true)
        val undoButton = iconButton("Undo", R.drawable.ic_undo, true)
        val redoButton = iconButton("Redo", R.drawable.ic_redo, true)
        val saveButton = iconButton("Save", R.drawable.ic_save, true)
        toolbar.addView(aiButton)
        toolbar.addView(undoButton)
        toolbar.addView(redoButton)
        toolbar.addView(saveButton)

        val form = column()
        val aiProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = true
            contentDescription = "Optimizing message with AI"
            visibility = View.GONE
        }
        form.addView(aiProgress, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(4)
        ))
        titleInput = EditText(this).apply {
            id = R.id.message_title
            hint = "Title (optional)"
            contentDescription = "Message title"
            isFocusable = true
            isFocusableInTouchMode = true
            setSingleLine(true)
            setText(value.title)
        }
        textInput = EditText(this).apply {
            id = R.id.message_text
            hint = "Message text"
            contentDescription = "Message text"
            gravity = Gravity.TOP
            isFocusable = true
            isFocusableInTouchMode = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setText(value.text)
        }
        form.addView(titleInput, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val textRow = LinearLayout(this).apply { gravity = Gravity.TOP }
        val textErrorIcon = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_dialog_alert)
            imageTintList = android.content.res.ColorStateList.valueOf(Color.rgb(179, 38, 30))
            contentDescription = "Message is required"
            visibility = View.GONE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        textRow.addView(textInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        textRow.addView(textErrorIcon, LinearLayout.LayoutParams(dp(24), dp(24)).apply {
            topMargin = textInput.paddingTop
            marginStart = dp(8)
        })
        form.addView(textRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        form.addView(TextView(this).apply { text = "#TIME: insert local time\n#DATE: insert local date\n#GEO: insert current location as a Maps link" })

        fun updateActions() {
            aiProgress.visibility = if (isAiOptimizing) View.VISIBLE else View.GONE
            if (textInput.text.isNotBlank()) textInput.error = null
            textErrorIcon.visibility = if (textInput.error != null) View.VISIBLE else View.GONE

            val canUndo = undoStack.isNotEmpty() || draft() != original
            undoButton.isEnabled = canUndo && !isAiOptimizing
            undoButton.alpha = if (undoButton.isEnabled) 1f else 0.38f

            val canRedo = redoStack.isNotEmpty()
            redoButton.isEnabled = canRedo && !isAiOptimizing
            redoButton.alpha = if (redoButton.isEnabled) 1f else 0.38f

            val saveChanged = draft() != original
            saveButton.isEnabled = saveChanged && !isAiOptimizing
            saveButton.alpha = if (saveButton.isEnabled) 1f else 0.38f

            val aiState = aiSettings.state()
            val modeReady = when (aiState.mode) {
                AiSupportMode.LOCAL -> aiState.localAvailability == LocalAvailability.AVAILABLE
                AiSupportMode.API_KEY -> aiState.hasApiKey
                AiSupportMode.NONE -> false
            }
            val aiEnabled = modeReady && !isAiOptimizing && textInput.text.isNotBlank()
            aiButton.isEnabled = aiEnabled
            aiButton.alpha = if (aiEnabled) 1f else 0.38f
        }

        aiButton.setOnClickListener {
            optimizeMessageWithAi(updateActions = { updateActions() })
        }

        undoButton.setOnClickListener {
            isApplyingHistory = true
            try {
                if (undoStack.isNotEmpty()) {
                    val prev = undoStack.removeAt(undoStack.lastIndex)
                    redoStack.add(draft())
                    titleInput.setText(prev.title)
                    textInput.setText(prev.text)
                } else if (draft() != original) {
                    redoStack.add(draft())
                    titleInput.setText(original.title)
                    textInput.setText(original.text)
                }
            } finally {
                isApplyingHistory = false
            }
            updateActions()
        }

        redoButton.setOnClickListener {
            if (redoStack.isNotEmpty()) {
                isApplyingHistory = true
                try {
                    val next = redoStack.removeAt(redoStack.lastIndex)
                    undoStack.add(draft())
                    titleInput.setText(next.title)
                    textInput.setText(next.text)
                } finally {
                    isApplyingHistory = false
                }
                updateActions()
            }
        }

        val watcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                if (!isApplyingHistory) {
                    redoStack.clear()
                }
                updateActions()
            }
        }
        titleInput.addTextChangedListener(watcher)
        textInput.addTextChangedListener(watcher)
        saveButton.setOnClickListener {
            saveEditor()
            updateActions()
        }
        updateActions()
        checkGeminiNanoAvailability { updateActions() }
        root.addView(form, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        root.requestApplyInsets()
    }

    private fun optimizeMessageWithAi(updateActions: () -> Unit) {
        val currentText = textInput.text.toString()
        if (currentText.isBlank()) {
            Toast.makeText(this, "Please enter message text to optimize", Toast.LENGTH_SHORT).show()
            return
        }
        if (isAiOptimizing) return
        isAiOptimizing = true
        updateActions()

        mainScope.launch {
            try {
                when (val result = aiProvider.optimize(currentText)) {
                is AiResult.Success -> {
                    isApplyingHistory = true
                    try {
                        undoStack.add(draft())
                        redoStack.clear()
                        textInput.setText(result.text)
                    } finally {
                        isApplyingHistory = false
                    }
                    Toast.makeText(this@MainActivity, "Message optimized", Toast.LENGTH_SHORT).show()
                }
                    is AiResult.Failure -> {
                        val message = when (result.reason) {
                            AiFailure.DISABLED -> "AI support is disabled in Settings."
                            AiFailure.UNAVAILABLE -> "Local AI is unavailable on this device."
                            AiFailure.MISSING_CREDENTIAL -> "Add an API key in Settings."
                            AiFailure.INVALID_INPUT -> "Please enter message text to optimize."
                            AiFailure.NETWORK -> "Could not connect to Gemini. Check your internet connection and try again."
                            AiFailure.AUTHORIZATION -> "Gemini denied access. Check your API key and its permissions in Settings."
                            AiFailure.RATE_LIMIT -> "Gemini quota or rate limit reached. Check your quota or try again later."
                            AiFailure.MODEL_UNAVAILABLE -> "The configured Gemini model is unavailable for this API key."
                            AiFailure.SERVICE_UNAVAILABLE -> "Gemini is temporarily unavailable. Try again later."
                            AiFailure.PROVIDER -> "The AI service could not optimize this message."
                            AiFailure.INTERNAL -> "AI optimization failed."
                        }
                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                isAiOptimizing = false
                updateActions()
            }
        }
    }

    private fun draft() = Message(titleInput.text.toString(), textInput.text.toString())
    private fun saveEditor() {
        val value = draft()
        if (value.text.isBlank()) {
            textInput.requestFocus()
            textInput.setError("Message is required", null)
            return
        }
        val next = messages.toMutableList()
        if (editIndex < 0) next.add(value) else next[editIndex] = value
        if (persist(next)) {
            if (editIndex < 0) editIndex = next.lastIndex
            original = value
            Toast.makeText(this, "Message saved", Toast.LENGTH_SHORT).show()
        }
    }

    private fun persist(next: List<Message>): Boolean = try {
        repository.save(next)
        messages = next.toMutableList()
        true
    } catch (e: Exception) {
        AlertDialog.Builder(this).setTitle("Unable to save")
            .setMessage(e.localizedMessage).setPositiveButton("OK", null).show()
        false
    }

    private fun leaveEditor() {
        if (draft() == original) showMessages()
        else AlertDialog.Builder(this).setTitle("Discard changes?")
            .setMessage("Your unsaved changes will be lost.")
            .setNegativeButton("Keep editing", null)
            .setPositiveButton("Discard") { _, _ -> showMessages() }.show()
    }

    // API 33+ uses the OnBackInvokedCallback registered in onCreate.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Deprecated("Platform back compatibility for API 21-32")
    override fun onBackPressed() {
        super.onBackPressed()
        handleBack()
    }

    private fun handleBack() {
        if (settingsVisible) {
            settingsVisible = false
            showMessages()
        } else if (editing) leaveEditor()
        else if (reordering) { reordering = false; showMessages() }
        else finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("editing", editing)
        outState.putBoolean("reordering", reordering)
        outState.putBoolean("settingsVisible", settingsVisible)
        if (editing) {
            outState.putInt("editIndex", editIndex)
            outState.putString("originalTitle", original.title)
            outState.putString("originalText", original.text)
            outState.putString("draftTitle", titleInput.text.toString())
            outState.putString("draftText", textInput.text.toString())
        }
    }

    private fun share(message: Message) {
        if (message.text.contains("#GEO")) geoShare.share(message)
        else shareExpanded(message)
    }

    private fun shareExpanded(message: Message, geoLink: String? = null) {
        launch(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, MessageFormatter.expand(message.text, geoLink = geoLink))
            putExtra(Intent.EXTRA_SUBJECT, message.title)
        }, "Share " + message.title))
    }

    private fun feedback() {
        val input = EditText(this).apply { hint = "Your feedback"; minLines = 3; gravity = Gravity.TOP }
        AlertDialog.Builder(this).setTitle("I appreciate your feedback")
            .setMessage("Your text will be opened in your email app.").setView(input)
            .setNegativeButton("Cancel", null).setPositiveButton("Continue") { _, _ ->
                launch(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:app.feedback@live.at" +
                    "?subject=" + Uri.encode("Message reuse " + BuildConfig.VERSION_NAME) +
                    "&body=" + Uri.encode(input.text.toString()))))
            }.show()
    }

    private fun launch(intent: Intent) {
        try { startActivity(intent) } catch (_: ActivityNotFoundException) {
            AlertDialog.Builder(this).setMessage("No compatible app is installed.")
                .setPositiveButton("OK", null).show()
        }
    }
}
