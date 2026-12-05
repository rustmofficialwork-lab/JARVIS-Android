package com.jarvis.assistant

import android.Manifest
import androidx.activity.ComponentActivity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private lateinit var transcript: LinearLayout
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var chooseModelButton: Button
    private var tts: TextToSpeech? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var engine: InferenceEngine? = null
    private var modelReady = false
    private val cyan = Color.rgb(0, 229, 255)
    private val background = Color.rgb(2, 11, 20)

    private val modelPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importAndLoadModel(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        tts = TextToSpeech(this, this)
        buildUi()
        initializeEngine()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 16)
            setBackgroundColor(background)
        }
        val header = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 28f
            letterSpacing = 0.18f
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }
        root.addView(header, LinearLayout.LayoutParams(-1, 58))
        status = TextView(this).apply {
            text = "INITIALIZING LOCAL AI ENGINE..."
            textSize = 11f
            letterSpacing = 0.08f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        root.addView(status, LinearLayout.LayoutParams(-1, 32))
        chooseModelButton = Button(this).apply {
            text = "SELECT QWEN GGUF MODEL"
            isEnabled = false
            setOnClickListener { modelPicker.launch(arrayOf("application/octet-stream", "application/*", "*/*")) }
        }
        root.addView(chooseModelButton, LinearLayout.LayoutParams(-1, 52))
        val scroll = ScrollView(this)
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 12, 4, 12)
        }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        input = EditText(this).apply {
            hint = "Type in Hindi, Hinglish or English..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(12, 28, 40))
            setPadding(16, 12, 16, 12)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, 54))
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val send = Button(this).apply { text = "SEND"; setOnClickListener { sendMessage() } }
        val mic = Button(this).apply { text = "VOICE"; setOnClickListener { startVoiceInput() } }
        actions.addView(send, LinearLayout.LayoutParams(0, 52, 1f))
        actions.addView(mic, LinearLayout.LayoutParams(0, 52, 1f))
        root.addView(actions, LinearLayout.LayoutParams(-1, 58))
        setContentView(root)
        addLine("JARVIS", "Local AI engine initialize ho raha hai. Qwen GGUF file select karein.")
    }

    private fun initializeEngine() {
        scope.launch {
            try {
                val localEngine = withContext(Dispatchers.IO) { AiChat.getInferenceEngine(applicationContext) }
                engine = localEngine
                localEngine.state.first {
                    it is InferenceEngine.State.Initialized ||
                    it is InferenceEngine.State.ModelReady ||
                    it is InferenceEngine.State.Error
                }
                when (val current = localEngine.state.value) {
                    is InferenceEngine.State.Error -> throw current.exception
                    is InferenceEngine.State.ModelReady -> {
                        modelReady = true
                        status.text = "QWEN 3.5 2B READY • ON-DEVICE"
                        chooseModelButton.text = "CHANGE MODEL"
                        chooseModelButton.isEnabled = true
                    }
                    else -> {
                        status.text = "LLAMA.CPP ENGINE READY • MODEL NOT LOADED"
                        chooseModelButton.isEnabled = true
                        val saved = File(filesDir, "models/Qwen3.5-2B-Q4_K_M.gguf")
                        if (saved.exists() && saved.length() > 100_000_000L) loadModel(saved)
                    }
                }
            } catch (e: UnsatisfiedLinkError) {
                status.text = "NATIVE ENGINE LOAD FAILED"
                addLine("JARVIS", "Native library load nahi hui. Android Studio build/NDK setup check karein.")
            } catch (e: Exception) {
                status.text = "ENGINE INIT FAILED"
                addLine("JARVIS", "Local engine initialize nahi hua: ${e.message ?: "unknown error"}")
            }
        }
    }

    private fun importAndLoadModel(uri: Uri) {
        chooseModelButton.isEnabled = false
        status.text = "COPYING MODEL INTO APP STORAGE..."
        scope.launch {
            try {
                val destination = withContext(Dispatchers.IO) {
                    val directory = File(filesDir, "models").apply { mkdirs() }
                    val target = File(directory, "Qwen3.5-2B-Q4_K_M.gguf")
                    val temporary = File(directory, "model.importing")
                    contentResolver.openInputStream(uri).use { source ->
                        requireNotNull(source) { "Selected file could not be opened" }
                        temporary.outputStream().buffered().use { output -> source.copyTo(output) }
                    }
                    require(temporary.length() > 100_000_000L) { "Selected file is too small to be a 2B GGUF model" }
                    if (target.exists()) target.delete()
                    check(temporary.renameTo(target)) { "Could not move model into app storage" }
                    target
                }
                loadModel(destination)
            } catch (e: Exception) {
                status.text = "MODEL IMPORT FAILED"
                addLine("JARVIS", "Model import failed: ${e.message ?: "unknown error"}")
                chooseModelButton.isEnabled = true
            }
        }
    }

    private suspend fun loadModel(file: File) {
        status.text = "LOADING QWEN MODEL • FIRST LOAD MAY TAKE TIME"
        chooseModelButton.isEnabled = false
        modelReady = false
        addLine("JARVIS", "Model load ho raha hai. Is dauran app ko close na karein.")
        try {
            val localEngine = engine ?: error("Inference engine is not initialized")
            withContext(Dispatchers.IO) {
                if (localEngine.state.value is InferenceEngine.State.ModelReady ||
                    localEngine.state.value is InferenceEngine.State.Error) {
                    localEngine.cleanUp()
                }
                localEngine.loadModel(file.absolutePath)
            }
            withContext(Dispatchers.IO) {
                localEngine.setSystemPrompt("You are JARVIS, a helpful Android personal assistant. Understand and reply naturally in the language used by the user: Hindi, Hinglish, or English. Be concise, accurate, and honest. Do not claim to perform phone actions unless an Android action tool has actually executed them.")
            }
            modelReady = true
            status.text = "QWEN 3.5 2B READY • ON-DEVICE"
            chooseModelButton.text = "CHANGE MODEL"
            chooseModelButton.isEnabled = true
            addLine("JARVIS", "Qwen 3.5 2B load ho gaya. Ab local model se chat kar sakte hain.")
        } catch (e: Exception) {
            modelReady = false
            status.text = "MODEL LOAD FAILED"
            chooseModelButton.isEnabled = true
            addLine("JARVIS", "Model load nahi hua: ${e.message ?: "unknown error"}")
        }
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        if (!modelReady) {
            addLine("JARVIS", "Pehle SELECT QWEN GGUF MODEL se apni Qwen 3.5 2B GGUF file select karein.")
            return
        }
        addLine("YOU", message)
        input.text.clear()
        val actionResult = PhoneActionRouter(this).execute(message)
        if (actionResult != null) {
            addLine("JARVIS", actionResult)
            speak(actionResult)
            return
        }
        scope.launch {
            val answer = StringBuilder()
            try {
                val localEngine = engine ?: error("Engine unavailable")
                localEngine.sendUserPrompt(message, 384).collect { token ->
                    answer.append(token)
                    status.text = "QWEN GENERATING..."
                }
                val reply = answer.toString().trim().ifEmpty { "Model ne koi text response nahi diya." }
                addLine("JARVIS", reply)
                speak(reply)
                status.text = "QWEN 3.5 2B READY • ON-DEVICE"
            } catch (e: Exception) {
                status.text = "INFERENCE ERROR"
                addLine("JARVIS", "Inference error: ${e.message ?: "unknown error"}")
            }
        }
    }

    private fun startVoiceInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS ko bolkar command dein")
        }
        try {
            startActivityForResult(intent, 42)
        } catch (_: Exception) {
            addLine("JARVIS", "Voice recognition service is not available on this device.")
        }
    }

    @Deprecated("Platform speech-recognition activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                input.setText(spoken)
                sendMessage()
            }
        }
    }

    private fun addLine(who: String, message: String) {
        val line = TextView(this).apply {
            text = "$who\n$message"
            textSize = 15f
            setTextColor(if (who == "JARVIS") cyan else Color.WHITE)
            setPadding(12, 12, 12, 12)
        }
        transcript.addView(line, ViewGroup.LayoutParams(-1, -2))
    }

    private fun speak(message: String) {
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.US
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        scope.cancel()
        super.onDestroy()
    }
}
