package com.lifeos.nino

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat

/* Prototype only: Android SpeechRecognizer is not a certified always-on hotword engine.
   OEM battery policy, Android privacy rules and recognition-provider behavior can interrupt it. */
class NinoWakeService : Service(), RecognitionListener {
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var busy = false
    private val handler = Handler(Looper.getMainLooper())
    private val channelId = "nino_listening"
    private val retry = Runnable { listenOnce() }
    override fun onCreate() { super.onCreate(); createChannel() }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopListening(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY }
            ACTION_START -> {
                val notification = NotificationCompat.Builder(this, channelId)
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .setContentTitle("LIFE OS · نينو")
                    .setContentText("وضع الاستماع مفعّل — اضغط إيقاف لإغلاق الميكروفون")
                    .setOngoing(true).build()
                startForeground(7, notification)
                beginListening()
            }
        }
        return START_STICKY
    }
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(channelId, "استماع نينو", NotificationManager.IMPORTANCE_LOW))
    }
    private fun beginListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        listening = true
        if (recognizer == null) recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { it.setRecognitionListener(this) }
        listenOnce()
    }
    private fun listenOnce() {
        if (!listening || busy) return
        busy = true
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
        }
        try { recognizer?.startListening(i) } catch (_: Exception) { busy = false; scheduleRetry() }
    }
    private fun scheduleRetry() { if (listening) handler.removeCallbacks(retry).also { handler.postDelayed(retry, 1200) } }
    override fun onResults(results: Bundle?) {
        busy = false
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        if (matches.any { val s=it.lowercase(); s.contains("هاي نينو") || s.contains("هاي نينا") || s.contains("hi nino") || s.contains("hey nino") }) {
            listening = false
            handler.removeCallbacks(retry)
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            launch?.putExtra("NINO_WAKE", true)
            if (launch != null) startActivity(launch)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else scheduleRetry()
    }
    override fun onError(error: Int) { busy = false; scheduleRetry() }
    override fun onReadyForSpeech(params: Bundle?) { busy = true }
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: Bundle?) {
        val matches=partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        if(matches.any{it.contains("هاي نينو",true)||it.contains("hi nino",true)}) onResults(partialResults)
    }
    override fun onEvent(eventType: Int, params: Bundle?) {}
    private fun stopListening() { listening=false;busy=false;handler.removeCallbacks(retry);recognizer?.cancel();recognizer?.destroy();recognizer=null }
    override fun onDestroy() { stopListening();super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
    companion object { const val ACTION_START="com.lifeos.nino.START";const val ACTION_STOP="com.lifeos.nino.STOP" }
}
