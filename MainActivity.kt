package com.ilia.saraai

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale("fa", "IR")
        }
        setContent {
            var heard by remember { mutableStateOf("برای شروع روی دکمه میکروفون بزن") }
            var answer by remember { mutableStateOf("سلام! من سارا هستم.") }
            val launcher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    heard = text
                    answer = handleCommand(text)
                    tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "sara_reply")
                }
            }
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFFF3030), background = Color(0xFF090909),
                surface = Color(0xFF171717), onBackground = Color.White, onSurface = Color.White
            )) {
                Column(
                    Modifier.fillMaxSize().background(Color(0xFF090909)).padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SARA AI", color = Color(0xFFFF3030), fontSize = 30.sp)
                        Text("دستیار صوتی فارسی", color = Color.LightGray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("« سارا »", color = Color(0xFFFF3030), fontSize = 34.sp)
                        Spacer(Modifier.height(18.dp))
                        Text("فرمان شما:", color = Color.Gray)
                        Text(heard, color = Color.White)
                        Spacer(Modifier.height(12.dp))
                        Text(answer, color = Color(0xFFFF7777))
                    }
                    Button(
                        onClick = {
                            if (SpeechRecognizer.isRecognitionAvailable(this@MainActivity)) {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "با سارا صحبت کن")
                                }
                                launcher.launch(intent)
                            } else {
                                answer = "تشخیص گفتار روی این دستگاه در دسترس نیست."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB00020)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp)
                    ) { Text("🎙 صحبت با سارا", fontSize = 18.sp) }
                }
            }
        }
    }

    private fun handleCommand(command: String): String {
        val c = command.lowercase(Locale.ROOT)
        return when {
            "دوربین" in c -> {
                runCatching { startActivity(Intent("android.media.action.IMAGE_CAPTURE")) }
                "در حال باز کردن دوربین."
            }
            "وای فای" in c || "وای‌فای" in c -> {
                runCatching { startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) }
                "تنظیمات وای فای را باز کردم."
            }
            "بلوتوث" in c -> {
                runCatching { startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
                "تنظیمات بلوتوث را باز کردم."
            }
            "تنظیمات" in c -> {
                runCatching { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
                "تنظیمات را باز کردم."
            }
            "پیامک" in c || "پیام" in c -> {
                runCatching { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)) }
                "برنامه پیام‌ها را باز کردم. قبل از ارسال، متن را بررسی کن."
            }
            "تماس" in c || "شماره گیر" in c || "شماره‌گیر" in c -> {
                runCatching { startActivity(Intent(Intent.ACTION_DIAL)) }
                "شماره‌گیر را باز کردم."
            }
            "تلگرام" in c -> openPackage("org.telegram.messenger", "تلگرام")
            "واتساپ" in c -> openPackage("com.whatsapp", "واتساپ")
            "دلار" in c || "طلا" in c || "هوا" in c || "آب و هوا" in c ->
                "برای اطلاعات به‌روز، جست‌وجوی اینترنتی را در نسخه بعدی اضافه می‌کنیم."
            else -> "این فرمان هنوز به سارا اضافه نشده. در نسخه‌های بعدی کامل‌ترش می‌کنیم."
        }
    }

    private fun openPackage(packageName: String, label: String): String {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) startActivity(intent)
        return if (intent != null) "$label را باز کردم." else "$label روی گوشی پیدا نشد."
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
