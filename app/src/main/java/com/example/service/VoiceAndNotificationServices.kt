package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.Translations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin

data class LocalResult(val ok: Boolean, val message: String)

class VoiceAlertService(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    @Volatile
    private var stopRequested: Boolean = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { _isSpeaking.value = true }
                override fun onDone(utteranceId: String?) { _isSpeaking.value = false }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { _isSpeaking.value = false }
            })
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    private fun containsEthiopic(text: String): Boolean =
        text.any { it in '\u1200'..'\u137F' }

    fun diagnose(lang: String): String {
        val hasAm = try {
            val res = tts?.isLanguageAvailable(Locale.forLanguageTag("am-ET")) ?: TextToSpeech.LANG_MISSING_DATA
            res >= TextToSpeech.LANG_AVAILABLE
        } catch (_: Exception) {
            false
        }
        val engines = mutableListOf<String>()
        if (ttsReady) {
            engines.add(
                if (lang == "am") {
                    if (hasAm) "የስልክ ድምፅ አንባቢ (አማርኛ + እንግሊዝኛ)" else "የስልክ ድምፅ አንባቢ (እንግሊዝኛ)"
                } else {
                    if (hasAm) "Android TTS (Amharic + EN)" else "Android TTS (Offline EN)"
                }
            )
        }
        engines.add(if (lang == "am") "4 የማንቂያ ድምፆች" else "4 Offline Alarm Sounds")
        return if (lang == "am") {
            "100% ከመስመር ውጭ · ድምፅ፦ ${engines.joinToString(" + ")}"
        } else {
            "100% Offline · Audio: ${engines.joinToString(" + ")}"
        }
    }

    fun speakAsync(
        text: String,
        lang: String = "am",
        gender: String = "female",
        rate: Float = 1.0f,
        alarmSound: String = "chime",
        vibrate: Boolean = true,
        alarmFirst: Boolean = false,
        onDone: ((Boolean, String) -> Unit)? = null
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            onDone?.invoke(false, if (lang == "am") "የሚነበብ ጽሁፍ የለም።" else "No text to speak.")
            return
        }
        stopRequested = false
        _isSpeaking.value = true

        scope.launch {
            var chimePlayed = false
            if (alarmFirst) {
                if (vibrate) vibratePattern()
                chimePlayed = playAlarmSoundBlocking(alarmSound)
            }
            if (stopRequested) {
                _isSpeaking.value = false
                return@launch
            }

            val useAmharic = containsEthiopic(cleaned) || lang == "am"
            val engine = tts
            var spoke = false
            var detail = ""

            if (engine != null && ttsReady) {
                try {
                    val targetLocale = if (useAmharic) Locale.forLanguageTag("am-ET") else Locale.US
                    val avail = engine.isLanguageAvailable(targetLocale)
                    if (avail >= TextToSpeech.LANG_AVAILABLE) {
                        engine.language = targetLocale
                    } else if (!useAmharic) {
                        engine.language = Locale.US
                    }
                    engine.setSpeechRate(rate.coerceIn(0.6f, 1.5f))
                    engine.setPitch(if (gender == "male") 0.85f else 1.08f)
                    val uttId = UUID.randomUUID().toString()
                    val code = engine.speak(cleaned.take(600), TextToSpeech.QUEUE_FLUSH, null, uttId)
                    if (code == TextToSpeech.SUCCESS) {
                        spoke = true
                        detail = if (lang == "am") {
                            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                                "በስልኩ የአማርኛ ድምፅ ተነብቧል።"
                            } else {
                                "ማንቂያ ድምፅ ተሰምቷል። ከመስመር ውጭ የአማርኛ ድምፅ ለመስማት የስልክዎን የአማርኛ ድምፅ አገልግሎት ያውርዱ።"
                            }
                        } else {
                            "Spoken offline via phone Text-to-Speech."
                        }
                    }
                } catch (_: Exception) {
                    spoke = false
                }
            }

            if (!spoke) {
                if (!chimePlayed) {
                    if (vibrate) vibratePattern()
                    chimePlayed = playAlarmSoundBlocking(alarmSound)
                }
                _isSpeaking.value = false
                onDone?.invoke(
                    chimePlayed,
                    if (chimePlayed) {
                        if (lang == "am") "የማንቂያ ድምፅ በተሳካ ሁኔታ ተሰምቷል።" else "Offline alarm sound played."
                    } else {
                        if (lang == "am") "የድምፅ ማጫወቻ አልተገኘም።" else "No audio engine available."
                    }
                )
            } else {
                onDone?.invoke(true, detail)
            }
        }
    }

    fun playAlarmSoundAsync(
        sound: String = "chime",
        vibrate: Boolean = true,
        lang: String = "am",
        onDone: ((Boolean, String) -> Unit)? = null
    ) {
        stopRequested = false
        _isSpeaking.value = true
        scope.launch {
            if (vibrate) vibratePattern()
            val ok = playAlarmSoundBlocking(sound)
            _isSpeaking.value = false
            val label = Translations.soundLabel(lang, sound)
            val msg = if (ok) {
                if (lang == "am") "የማንቂያ ድምፅ ተጫውቷል፦ $label" else "Played alarm: $label"
            } else {
                if (lang == "am") "የድምፅ ማጫወቻ አልተገኘም።" else "Audio playback unavailable."
            }
            onDone?.invoke(ok, msg)
        }
    }

    fun vibratePattern() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val timings = longArrayOf(0, 220, 120, 280)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, -1)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun tonesForSound(sound: String): List<Triple<Double, Double, Double>> = when (sound) {
        "bell" -> listOf(
            Triple(1046.5, 0.35, 0.60), // C6
            Triple(0.0, 0.08, 0.0),
            Triple(1318.5, 0.50, 0.55), // E6
            Triple(0.0, 0.12, 0.0),
            Triple(1046.5, 0.45, 0.45),
        )
        "pulse" -> listOf(
            Triple(880.0, 0.11, 0.78),
            Triple(0.0, 0.06, 0.0),
            Triple(880.0, 0.11, 0.78),
            Triple(0.0, 0.06, 0.0),
            Triple(1174.7, 0.14, 0.82),
            Triple(0.0, 0.10, 0.0),
            Triple(880.0, 0.11, 0.78),
            Triple(0.0, 0.06, 0.0),
            Triple(1174.7, 0.22, 0.85),
        )
        "harp" -> listOf(
            Triple(523.3, 0.18, 0.55), // C5
            Triple(659.3, 0.18, 0.55), // E5
            Triple(784.0, 0.18, 0.58), // G5
            Triple(1046.5, 0.32, 0.62), // C6
            Triple(1318.5, 0.42, 0.55), // E6
        )
        else -> listOf( // "chime" — classic G5 B5 D6 G6
            Triple(784.0, 0.16, 0.65),
            Triple(0.0, 0.05, 0.0),
            Triple(987.8, 0.16, 0.70),
            Triple(0.0, 0.05, 0.0),
            Triple(1174.7, 0.28, 0.75),
            Triple(0.0, 0.08, 0.0),
            Triple(1568.0, 0.36, 0.72),
        )
    }

    private fun playAlarmSoundBlocking(sound: String): Boolean {
        return try {
            val sampleRate = 22050
            val tones = tonesForSound(sound)
            val totalSamples = tones.sumOf { (sampleRate * it.second).toInt() }
            val pcm = ShortArray(totalSamples)
            var offset = 0
            for ((freq, duration, amp) in tones) {
                val count = (sampleRate * duration).toInt()
                val fadeLen = maxOf(1, minOf(count / 4, (sampleRate * 0.015).toInt()))
                for (i in 0 until count) {
                    if (offset >= pcm.size) break
                    val sample = if (freq <= 0.0) {
                        0
                    } else {
                        val t = i.toDouble() / sampleRate
                        val env = when {
                            i < fadeLen -> i.toDouble() / fadeLen
                            i > count - fadeLen -> (count - i).toDouble() / fadeLen
                            else -> 1.0
                        }
                        val wave = 0.78 * sin(2.0 * PI * freq * t) + 0.22 * sin(4.0 * PI * freq * t)
                        (wave * amp * env).coerceIn(-1.0, 1.0) * 32767.0
                    }
                    pcm[offset++] = sample.toInt().toShort()
                }
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            activeAudioTrack = track
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (totalSamples * 1000L) / sampleRate + 80L
            val started = System.currentTimeMillis()
            while (System.currentTimeMillis() - started < durationMs && !stopRequested) {
                Thread.sleep(40L)
            }
            track.stop()
            track.release()
            activeAudioTrack = null
            true
        } catch (_: Exception) {
            activeAudioTrack = null
            false
        }
    }

    fun stop() {
        stopRequested = true
        try { tts?.stop() } catch (_: Exception) {}
        try {
            activeAudioTrack?.stop()
            activeAudioTrack?.release()
        } catch (_: Exception) {}
        activeAudioTrack = null
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        try { tts?.shutdown() } catch (_: Exception) {}
    }
}

object AppNotificationService {
    const val CHANNEL_ID = "dailytask_offline_reminders"
    const val ACTION_COMPLETE_TASK = "com.example.ACTION_COMPLETE_TASK"
    const val ACTION_SNOOZE_TASK = "com.example.ACTION_SNOOZE_TASK"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun cancel(context: Context, notificationId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(notificationId)
    }

    fun notify(
        context: Context,
        title: String,
        message: String,
        lang: String = "am",
        notificationId: Int = System.currentTimeMillis().toInt(),
        taskId: Long? = null,
    ): LocalResult {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return LocalResult(
                    true,
                    if (lang == "am") "በመተግበሪያው ውስጥ ታይቷል (ለስክሪን ማሳወቂያ ፈቃድ ይስጡ)።"
                    else "Shown in app banner (allow notifications for lock-screen alerts)."
                )
            }
        }
        return try {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context, notificationId, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message.take(240))
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(openPi)

            if (taskId != null && taskId > 0L) {
                val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ACTION_COMPLETE_TASK
                    putExtra(EXTRA_TASK_ID, taskId)
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                }
                val completePi = PendingIntent.getBroadcast(
                    context, (taskId * 10 + 1).toInt(), completeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ACTION_SNOOZE_TASK
                    putExtra(EXTRA_TASK_ID, taskId)
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                }
                val snoozePi = PendingIntent.getBroadcast(
                    context, (taskId * 10 + 2).toInt(), snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder
                    .addAction(0, Translations.tr(lang, "complete"), completePi)
                    .addAction(0, "${Translations.tr(lang, "snooze")} ${Translations.tr(lang, "snooze_10")}", snoozePi)
            }

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(notificationId, builder.build())
            LocalResult(
                true,
                if (lang == "am") "የስልክ ማሳወቂያ ታይቷል።" else "Phone notification shown."
            )
        } catch (e: Exception) {
            LocalResult(false, "Notification error: ${e.message}")
        }
    }
}
