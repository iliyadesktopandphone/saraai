package com.universalvoiceassistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var listening by mutableStateOf(false)
    private var heard by mutableStateOf("Tap the microphone and speak")
    private var reply by mutableStateOf("Hello! I'm your voice assistant.")
    private var torchOn = false

    private val audioPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening() else respond("Microphone permission is required.")
    }
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) toggleFlashlightNow() else respond("Camera permission is needed to control the flashlight.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF090909)) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("UNIVERSAL", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
                        Text("VOICE ASSISTANT", color = Color(0xFFFF3434), fontSize = 25.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = { requestListening() },
                            modifier = Modifier.size(176.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB51220))
                        ) {
                            Text(if (listening) "LISTENING…" else "TAP TO\nSPEAK", color = Color.White, fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(38.dp))
                        Text(heard, color = Color.White, fontSize = 17.sp)
                        Spacer(Modifier.height(14.dp))
                        Text(reply, color = Color(0xFFFF7777), fontSize = 15.sp)
                        Spacer(Modifier.height(32.dp))
                        Text(
                            "Speaks Persian or English based on the recognized phrase. Recognition availability depends on your phone.",
                            color = Color.LightGray, fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts?.setLanguage(Locale.getDefault())
    }

    private fun requestListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            audioPermission.launch(Manifest.permission.RECORD_AUDIO)
        } else startListening()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            respond("No speech recognition service is available on this phone.")
            return
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { listening = true; heard = "Listening…" }
                    override fun onBeginningOfSpeech() { listening = true }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { listening = false }
                    override fun onError(error: Int) { listening = false; reply = "I couldn't hear that. Please try again." }
                    override fun onResults(results: Bundle?) {
                        listening = false
                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        heard = phrase.ifBlank { "I didn't catch that." }
                        if (phrase.isNotBlank()) handleCommand(phrase)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try { recognizer?.startListening(speechIntent) }
        catch (_: Exception) { listening = false; reply = "Speech recognition could not be started." }
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.ROOT).trim()
        val isPersian = raw.any { it in '\u0600'..'\u06FF' }
        when {
            command == "hello" || command == "hi" || raw.contains("سلام") ->
                respond(if (isPersian) "سلام! چطور می‌تونم کمکت کنم؟" else "Hello! How can I help?")
            command.contains("battery") || raw.contains("باتری") -> {
                val manager = getSystemService(BATTERY_SERVICE) as BatteryManager
                val percent = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                respond(if (isPersian) "شارژ باتری $percent درصده." else "Your battery is at $percent percent.")
            }
            command.contains("flashlight") || command.contains("torch") || raw.contains("چراغ قوه") ->
                requestFlashlight()
            command == "settings" || command == "open settings" || raw.contains("تنظیمات") -> {
                startActivity(Intent(Settings.ACTION_SETTINGS))
                respond(if (isPersian) "تنظیمات باز شد." else "Opening settings.")
            }
            command.startsWith("search ") || raw.startsWith("جستجو ") || raw.startsWith("جست‌وجو ") -> {
                val query = raw.substringAfter(' ').trim()
                startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", query))
                respond(if (isPersian) "در حال جستجوی $query" else "Searching the web for $query.")
            }
            command.startsWith("open ") || raw.startsWith("باز کن ") -> {
                val appName = if (isPersian) raw.removePrefix("باز کن ").trim() else command.removePrefix("open ").trim()
                openApp(appName, isPersian)
            }
            else -> respond(if (isPersian) "این فرمان هنوز پشتیبانی نمی‌شه." else "That command is not supported yet.")
        }
    }

    private fun openApp(name: String, isPersian: Boolean) {
        if (name.contains("camera", true) || name.contains("دوربین")) {
            val cameraIntent = Intent("android.media.action.IMAGE_CAPTURE")
            if (cameraIntent.resolveActivity(packageManager) != null) startActivity(cameraIntent)
            respond(if (isPersian) "دوربین باز شد." else "Opening camera.")
            return
        }
        val packages = when {
            name.contains("youtube", true) || name.contains("یوتیوب") -> listOf("com.google.android.youtube")
            name.contains("whatsapp", true) || name.contains("واتساپ") -> listOf("com.whatsapp")
            name.contains("telegram", true) || name.contains("تلگرام") -> listOf("org.telegram.messenger")
            name.contains("chrome", true) || name.contains("browser", true) || name.contains("مرورگر") -> listOf("com.android.chrome")
            else -> emptyList()
        }
        val launch = packages.firstNotNullOfOrNull { packageManager.getLaunchIntentForPackage(it) }
        if (launch != null) {
            startActivity(launch)
            respond(if (isPersian) "برنامه باز شد." else "Opening $name.")
        } else respond(if (isPersian) "این برنامه پیدا نشد." else "I couldn't find $name on this phone.")
    }

    private fun requestFlashlight() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermission.launch(Manifest.permission.CAMERA)
        } else toggleFlashlightNow()
    }

    private fun toggleFlashlightNow() {
        try {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            val id = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id == null) { respond("No flashlight is available."); return }
            torchOn = !torchOn
            manager.setTorchMode(id, torchOn)
            respond(if (torchOn) "Flashlight on." else "Flashlight off.")
        } catch (_: Exception) { respond("I couldn't control the flashlight on this phone.") }
    }

    private fun respond(message: String) {
        reply = message
        if (ttsReady) {
            val persian = message.any { it in '\u0600'..'\u06FF' }
            tts?.setLanguage(if (persian) Locale("fa", "IR") else Locale.US)
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "uva_reply")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
