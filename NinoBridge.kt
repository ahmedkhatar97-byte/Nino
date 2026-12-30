package com.lifeos.nino

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import java.util.Locale

class NinoBridge(private val context: Context) {
    private var tts: TextToSpeech? = null

    @JavascriptInterface fun startWakeWord() {
        val i = Intent(context, NinoWakeService::class.java).setAction(NinoWakeService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
    }

    @JavascriptInterface fun stopWakeWord() {
        context.startService(Intent(context, NinoWakeService::class.java).setAction(NinoWakeService.ACTION_STOP))
    }

    @JavascriptInterface fun speak(message: String) {
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) speakNow(message)
            }
        } else speakNow(message)
    }

    private fun speakNow(message: String) {
        tts?.language = Locale("ar", "EG")
        tts?.speak(message.take(250), TextToSpeech.QUEUE_FLUSH, null, "nino_reply")
    }
}
