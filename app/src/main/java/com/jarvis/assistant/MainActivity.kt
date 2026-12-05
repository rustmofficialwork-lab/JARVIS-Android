package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var transcript: LinearLayout
    private lateinit var input: EditText
    private var tts: TextToSpeech? = null

    private val cyan = Color.rgb(0, 229, 255)
    private val background = Color.rgb(2, 11, 20)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 28, 20, 20)
            setBackgroundColor(background)
        }

        val header = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 28f
            letterSpacing = 0.18f
            setTextColor(cyan)
            gravity = Gravity.CENTER
        }
        root.addView(header, LinearLayout.LayoutParams(-1, 64))

        val subtitle = TextView(this).apply {
            text = "PERSONAL ASSISTANT  •  INITIAL BUILD"
            textSize = 11f
            letterSpacing = 0.12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        root.addView(subtitle, LinearLayout.LayoutParams(-1, 32))

        val scroll = ScrollView(this)
        transcript = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 12, 4, 12)
        }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        input = EditText(this).apply {
            hint = "Type a message..."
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
        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener { sendMessage() }
        }
        val mic = Button(this).apply {
            text = "VOICE"
            setOnClickListener { startVoiceInput() }
        }
        actions.addView(send, LinearLayout.LayoutParams(0, 52, 1f))
        actions.addView(mic, LinearLayout.LayoutParams(0, 52, 1f))
        root.addView(actions, LinearLayout.LayoutParams(-1, 60))

        setContentView(root)
        addLine("JARVIS", "System initialized. Qwen model is not connected yet.")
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

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        addLine("YOU", message)
        input.text.clear()
        val reply = "Abhi main starter mode mein hoon. Qwen 3.5 2B integration agle milestone mein add hogi."
        addLine("JARVIS (PLACEHOLDER)", reply)
        speak(reply)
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

    @Deprecated("Uses the platform speech-recognition activity for broad device compatibility.")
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

    private fun speak(message: String) {
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val hindi = tts?.setLanguage(Locale("hi", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (hindi == TextToSpeech.LANG_MISSING_DATA || hindi == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.US
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
