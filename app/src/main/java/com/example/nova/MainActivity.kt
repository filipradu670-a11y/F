package com.example.nova

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.getDefault()
            }
        }
        setContent {
            NovaApp(
                activity = this,
                speak = { text -> speak(text) },
            )
        }
    }

    fun startVoiceInput(onText: (String) -> Unit, onFinished: () -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition is unavailable.", Toast.LENGTH_SHORT).show()
            onFinished()
            return
        }

        speechRecognizer?.destroy()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                runOnUiThread {
                    finishVoiceInput(recognizer)
                    Toast.makeText(this@MainActivity, "Couldn't recognize speech.", Toast.LENGTH_SHORT).show()
                    onFinished()
                }
            }

            override fun onResults(results: Bundle?) {
                runOnUiThread {
                    val phrase = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    finishVoiceInput(recognizer)
                    if (!phrase.isNullOrBlank()) onText(phrase)
                    onFinished()
                }
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try {
            recognizer.startListening(intent)
        } catch (_: IllegalStateException) {
            finishVoiceInput(recognizer)
            Toast.makeText(this, "Couldn't start speech recognition.", Toast.LENGTH_SHORT).show()
            onFinished()
        }
    }

    private fun finishVoiceInput(recognizer: SpeechRecognizer) {
        recognizer.destroy()
        if (speechRecognizer === recognizer) speechRecognizer = null
    }

    private fun speak(text: String) {
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nova-${System.currentTimeMillis()}")
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }
}

private data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String,
    val text: String,
    val imageBase64: String? = null,
)

@Composable
private fun NovaApp(activity: MainActivity, speak: (String) -> Unit) {
    var darkMode by remember { mutableStateOf(true) }
    val colors = if (darkMode) {
        darkColorScheme(
            primary = Color(0xFFC0A9FF),
            secondary = Color(0xFF9CE7D2),
            background = Color(0xFF0D0D14),
            surface = Color(0xFF15151F),
            surfaceVariant = Color(0xFF242431),
            onBackground = Color(0xFFF4F1FA),
            onSurface = Color(0xFFF4F1FA),
            onSurfaceVariant = Color(0xFFB7B4C4),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF6444B5),
            secondary = Color(0xFF236B5A),
            background = Color(0xFFF8F6FC),
            surface = Color.White,
            surfaceVariant = Color(0xFFEDEAF4),
            onBackground = Color(0xFF1B1822),
            onSurface = Color(0xFF1B1822),
            onSurfaceVariant = Color(0xFF625E6D),
        )
    }

    MaterialTheme(colorScheme = colors) {
        ChatScreen(
            activity = activity,
            darkMode = darkMode,
            onToggleTheme = { darkMode = !darkMode },
            speak = speak,
        )
    }
}

@Composable
private fun ChatScreen(
    activity: MainActivity,
    darkMode: Boolean,
    onToggleTheme: () -> Unit,
    speak: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var apiKey by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(emptyList<ChatMessage>()) }
    var isLoading by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var isImageMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            isListening = true
            activity.startVoiceInput(
                onText = { recognized ->
                    draft = listOf(draft.trim(), recognized).filter(String::isNotBlank).joinToString(" ")
                },
                onFinished = { isListening = false },
            )
        } else {
            errorMessage = "Microphone permission is needed for voice input."
        }
    }

    fun submit() {
        val prompt = draft.trim()
        if (prompt.isBlank() || isLoading) return
        if (apiKey.isBlank()) {
            errorMessage = "Add your OpenAI API key in settings to get started."
            showSettings = true
            return
        }

        val generateImage = isImageMode
        val userMessage = ChatMessage(role = "user", text = prompt)
        val previousMessages = messages
        messages = messages + userMessage
        draft = ""
        errorMessage = null
        isLoading = true

        scope.launch {
            try {
                if (generateImage) {
                    val image = OpenAiApi.generateImage(apiKey.trim(), prompt)
                    messages = messages + ChatMessage(
                        role = "assistant",
                        text = "Image created from: $prompt",
                        imageBase64 = image,
                    )
                } else {
                    val history = (previousMessages + userMessage)
                        .filter { it.imageBase64 == null }
                        .map { ConversationTurn(it.role, it.text) }
                    val answer = OpenAiApi.reply(apiKey.trim(), history)
                    messages = messages + ChatMessage(role = "assistant", text = answer)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                errorMessage = exception.message ?: "The request could not be completed."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(messages.size, isLoading) {
        val lastItem = messages.size + if (isLoading) 0 else -1
        if (lastItem >= 0) listState.animateScrollToItem(lastItem)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 14.dp, end = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.background,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nova", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Your AI companion", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleTheme) {
                    Icon(
                        if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (darkMode) "Switch to light mode" else "Switch to dark mode",
                    )
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Outlined.Settings, contentDescription = "API key settings")
                }
                IconButton(
                    onClick = {
                        messages = emptyList()
                        errorMessage = null
                        isImageMode = false
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Start a new chat")
                }
            }

            if (messages.isEmpty()) {
                WelcomePanel(
                    modifier = Modifier.weight(1f),
                    onSuggestion = { draft = it },
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 18.dp,
                        vertical = 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(messages, key = { it.id }) { message ->
                        MessageRow(message = message, onSpeak = speak)
                    }
                    if (isLoading) {
                        item(key = "loading") {
                            Row(
                                modifier = Modifier.padding(start = 42.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (isImageMode) "Creating your image…" else "Thinking…",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }

            errorMessage?.let { message ->
                Text(
                    message,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            if (isImageMode) {
                Row(
                    modifier = Modifier.padding(start = 18.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Image generation is on", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }
            }

            Composer(
                draft = draft,
                onDraftChange = { draft = it },
                isLoading = isLoading,
                isListening = isListening,
                isImageMode = isImageMode,
                onToggleImageMode = { isImageMode = !isImageMode },
                onMic = { microphonePermission.launch(Manifest.permission.RECORD_AUDIO) },
                onSend = ::submit,
            )
        }
    }

    if (showSettings) {
        ApiKeyDialog(
            currentKey = apiKey,
            onDismiss = { showSettings = false },
            onSave = {
                apiKey = it.trim()
                showSettings = false
                errorMessage = null
            },
        )
    }
}

@Composable
private fun WelcomePanel(modifier: Modifier = Modifier, onSuggestion: (String) -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("A little more possible.", fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Ask a question, explore an idea, or make something visual.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        )
        Spacer(Modifier.height(25.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { onSuggestion("Give me three ideas for a creative weekend.") }, label = { Text("Find inspiration") })
            AssistChip(onClick = { onSuggestion("Explain a tricky idea in simple terms.") }, label = { Text("Learn something") })
        }
    }
}

@Composable
private fun MessageRow(message: ChatMessage, onSpeak: (String) -> Unit) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (message.imageBase64 != null) 0.88f else 0.86f)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                    )
                )
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface
                )
                .padding(horizontal = 16.dp, vertical = 13.dp),
        ) {
            Text(
                message.text,
                color = if (isUser) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            message.imageBase64?.let { GeneratedImage(it) }
            if (!isUser && message.imageBase64 == null) {
                IconButton(
                    onClick = { onSpeak(message.text) },
                    modifier = Modifier
                        .align(Alignment.End)
                        .size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.VolumeUp,
                        contentDescription = "Read response aloud",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratedImage(base64: String) {
    val bitmap = remember(base64) {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
    bitmap?.let {
        Spacer(Modifier.height(12.dp))
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = "AI-generated image",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(14.dp)),
        )
    }
}

@Composable
private fun Composer(
    draft: String,
    onDraftChange: (String) -> Unit,
    isLoading: Boolean,
    isListening: Boolean,
    isImageMode: Boolean,
    onToggleImageMode: () -> Unit,
    onMic: () -> Unit,
    onSend: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleImageMode,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isImageMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else Color.Transparent
                    ),
            ) {
                Icon(
                    Icons.Outlined.Image,
                    contentDescription = if (isImageMode) "Turn off image generation" else "Create an image",
                    tint = if (isImageMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isImageMode) {
                Text("Create image", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
            }
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(25.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 17.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (draft.isBlank()) {
                            Text(
                                if (isImageMode) "Describe an image…" else "Message Nova…",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp,
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = onDraftChange,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isLoading,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                            ),
                            keyboardOptions = KeyboardOptions.Default,
                            maxLines = 4,
                        )
                    }
                    IconButton(onClick = onMic, enabled = !isLoading) {
                        Icon(
                            Icons.Outlined.Mic,
                            contentDescription = if (isListening) "Listening" else "Dictate message",
                            tint = if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onSend,
                        enabled = draft.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (draft.isNotBlank() && !isLoading) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                    ) {
                        Icon(
                            Icons.Outlined.Send,
                            contentDescription = "Send message",
                            tint = if (draft.isNotBlank() && !isLoading) MaterialTheme.colorScheme.background
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiKeyDialog(
    currentKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var key by remember(currentKey) { mutableStateOf(currentKey) }
    var showKey by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect Nova") },
        text = {
            Column {
                Text(
                    "Enter your OpenAI API key. It stays in memory and is cleared when the app closes.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("OpenAI API key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "Hide" else "Show")
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(key) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
