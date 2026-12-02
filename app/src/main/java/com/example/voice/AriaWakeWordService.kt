package com.example.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.os.Bundle
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Locale

class AriaWakeWordService : Service(), RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var wakeDetected = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoring()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        wakeDetected = false
        val notification = buildNotification(detected = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startRecognition()
        return START_STICKY
    }

    private fun startRecognition() {
        if (wakeDetected) return
        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(applicationContext).also {
                    it.setRecognitionListener(this)
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            recognizer?.startListening(intent)
        } catch (error: Exception) {
            Log.e(TAG, "Could not start wake-word recognition", error)
            scheduleRestart()
        }
    }

    private fun scheduleRestart() {
        if (!wakeDetected) handler.postDelayed({ startRecognition() }, RESTART_DELAY_MS)
    }

    private fun checkWakePhrase(values: Bundle?) {
        if (wakeDetected || values == null) return
        val matches = values.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        val heard = matches.any { phrase ->
            val normalized = phrase.lowercase(Locale.ROOT)
                .replace(" ", "")
                .replace("।", "")
                .replace("া", "া")
            normalized.contains("helloaria") ||
                normalized.contains("হ্যালোআরিয়া") ||
                normalized.contains("হ্যালোআরিয়া") ||
                normalized.contains("হেইআরিয়া") ||
                normalized.contains("হেইআরিয়া")
        }
        if (heard) {
            wakeDetected = true
            handler.removeCallbacksAndMessages(null)
            runCatching { recognizer?.cancel() }
            updateNotification(detected = true)
        }
    }

    override fun onPartialResults(results: Bundle?) = checkWakePhrase(results)
    override fun onResults(results: Bundle?) {
        checkWakePhrase(results)
        if (!wakeDetected) scheduleRestart()
    }
    override fun onError(error: Int) {
        if (!wakeDetected) scheduleRestart()
    }
    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() = Unit
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    private fun buildNotification(detected: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WAKE_WORD_DETECTED, detected)
        }
        val openPendingIntent = PendingIntent.getActivity(
            this, 101, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, AriaWakeWordService::class.java).setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this, 102, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(if (detected) "Aria heard “Hello Aria”" else "Hello Aria is listening")
            .setContentText(
                if (detected) "Tap to open Aria. Wake-word monitor is paused."
                else "Say “Hello Aria” to wake the assistant. Microphone is active."
            )
            .setContentIntent(openPendingIntent)
            .setOngoing(!detected)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Stop", stopPendingIntent)
            .build()
    }

    private fun updateNotification(detected: Boolean) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(detected))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Aria Wake Word", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun stopMonitoring() {
        wakeDetected = true
        handler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopMonitoring()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.aria.action.START_WAKE_WORD"
        const val ACTION_STOP = "com.example.aria.action.STOP_WAKE_WORD"
        const val EXTRA_WAKE_WORD_DETECTED = "aria_wake_word_detected"
        private const val TAG = "AriaWakeWord"
        private const val CHANNEL_ID = "aria_wake_word"
        private const val NOTIFICATION_ID = 4401
        private const val RESTART_DELAY_MS = 900L
    }
}
