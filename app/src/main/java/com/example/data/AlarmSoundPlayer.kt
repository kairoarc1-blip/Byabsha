package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val ALARM_TAG = "AlarmSoundPlayer"
private const val SAMPLE_RATE = 44100
private const val PATTERN_DURATION_SEC = 1.6

enum class AlarmRingtonePreset(
    val key: String,
    val labelEn: String,
    val labelBn: String
) {
    CLASSIC_CHIME("classic_chime", "Classic Chime", "ক্লাসিক চাইম"),
    BRIGHT_BELL("bright_bell", "Bright Bell", "উজ্জ্বল ঘণ্টা"),
    URGENT_PULSE("urgent_pulse", "Urgent Pulse", "জরুরি অ্যালার্ম");

    companion object {
        fun fromKey(key: String?): AlarmRingtonePreset =
            entries.firstOrNull { it.key == key } ?: CLASSIC_CHIME
    }
}

enum class ActiveAlarmType {
    OPENING,
    CLOSING
}

/**
 * Reliable offline alarm sound engine with 3 playback tiers:
 * 1. AudioTrack MODE_STATIC (zero streaming underrun, instant hardware loop)
 * 2. System RingtoneManager fallback
 * 3. ToneGenerator fallback
 *
 * Routes audio to USAGE_MEDIA when [preferMediaStream] is true (e.g. Test Sound) or when the
 * device's STREAM_ALARM volume is muted/0, ensuring audible playback on both phones and emulators.
 */
object AlarmSoundPlayer {
    private val lock = Any()
    private val playToken = AtomicLong(0L)
    private var playJob: Job? = null
    private var currentTrack: AudioTrack? = null
    private var fallbackRingtone: Ringtone? = null
    private var fallbackToneGen: ToneGenerator? = null
    private var activeVibrator: Vibrator? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun startLoop(
        preset: AlarmRingtonePreset,
        volume: Float,
        singleBurst: Boolean = false,
        context: Context? = null,
        preferMediaStream: Boolean = false,
        onStatus: ((String) -> Unit)? = null
    ) {
        val token = playToken.incrementAndGet()
        stopInternal(bumpToken = false)

        val safeVol = volume.coerceIn(0.15f, 1.0f)
        val appContext = context?.applicationContext
        val alarmMuted = appContext != null && isAlarmStreamMuted(appContext)
        val mediaMuted = appContext != null && isMediaStreamMuted(appContext)
        val useMediaStream = preferMediaStream || alarmMuted

        if (appContext != null) {
            startVibration(appContext, singleBurst)
        }

        val job = scope.launch {
            var localTrack: AudioTrack? = null
            try {
                val pcm = synthesizePattern(preset)
                val byteSize = pcm.size * 2
                val usage = if (useMediaStream) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM
                val contentType = if (useMediaStream) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION

                val built = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(contentType)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (built.state != AudioTrack.STATE_INITIALIZED) {
                    built.release()
                    throw IllegalStateException("AudioTrack failed to initialize")
                }

                // Write static PCM buffer BEFORE calling play() to avoid any underrun or silent HAL stall.
                val written = built.write(pcm, 0, pcm.size)
                if (written <= 0) {
                    built.release()
                    throw IllegalStateException("AudioTrack.write returned $written")
                }

                if (!singleBurst) {
                    built.setLoopPoints(0, pcm.size, -1)
                }

                if (playToken.get() != token || !isActive) {
                    built.release()
                    return@launch
                }

                localTrack = built
                synchronized(lock) {
                    if (playToken.get() != token) {
                        built.release()
                        localTrack = null
                        return@launch
                    }
                    currentTrack = built
                }

                built.setVolume(safeVol)
                built.play()

                val statusText = when {
                    alarmMuted && mediaMuted -> "Both Alarm & Media volumes are 0 — please raise volume!"
                    useMediaStream -> "Playing ${preset.labelEn} (Media)"
                    else -> "Playing ${preset.labelEn} (Alarm)"
                }
                notifyMain(onStatus, statusText)

                if (singleBurst) {
                    delay((PATTERN_DURATION_SEC * 1000.0).toLong() + 250L)
                } else {
                    while (isActive && playToken.get() == token) {
                        delay(500L)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(ALARM_TAG, "Static AudioTrack error: ${e.message}")
                if (appContext != null && playToken.get() == token) {
                    val ok = playSystemFallbackRingtone(appContext, token, singleBurst, useMediaStream)
                    if (!ok && playToken.get() == token) {
                        val toneOk = playToneGeneratorFallback(token, singleBurst, useMediaStream)
                        if (toneOk) {
                            notifyMain(onStatus, "Playing fallback tone")
                        } else {
                            notifyMain(onStatus, "Audio error: ${e.localizedMessage ?: "Check volume"}")
                        }
                    } else if (ok) {
                        notifyMain(onStatus, "Playing system ringtone")
                    }
                } else if (playToken.get() == token) {
                    val toneOk = playToneGeneratorFallback(token, singleBurst, useMediaStream)
                    if (toneOk) notifyMain(onStatus, "Playing fallback tone")
                }
            } finally {
                val trackToRelease = localTrack
                if (trackToRelease != null) {
                    synchronized(lock) {
                        if (currentTrack === trackToRelease) {
                            currentTrack = null
                        }
                    }
                    releaseTrackInstance(trackToRelease)
                }
                if (singleBurst && playToken.get() == token) {
                    stopVibration()
                }
            }
        }

        synchronized(lock) {
            if (playToken.get() == token) {
                playJob = job
            } else {
                job.cancel()
            }
        }
    }

    private suspend fun notifyMain(callback: ((String) -> Unit)?, message: String) {
        if (callback == null) return
        withContext(Dispatchers.Main) {
            callback(message)
        }
    }

    private suspend fun playSystemFallbackRingtone(
        context: Context,
        token: Long,
        singleBurst: Boolean,
        useMediaStream: Boolean
    ): Boolean {
        return try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return false
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return false
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(if (useMediaStream) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !singleBurst) {
                ringtone.isLooping = true
            }
            synchronized(lock) {
                if (playToken.get() != token) return false
                fallbackRingtone = ringtone
            }
            ringtone.play()
            if (singleBurst) {
                delay(2400L)
                synchronized(lock) {
                    if (fallbackRingtone === ringtone) {
                        try { ringtone.stop() } catch (_: Exception) {}
                        fallbackRingtone = null
                    }
                }
            } else {
                while (playToken.get() == token) {
                    if (!ringtone.isPlaying) {
                        try { ringtone.play() } catch (_: Exception) {}
                    }
                    delay(1200L)
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(ALARM_TAG, "Fallback ringtone failed: ${e.message}")
            false
        }
    }

    private suspend fun playToneGeneratorFallback(
        token: Long,
        singleBurst: Boolean,
        useMediaStream: Boolean
    ): Boolean {
        return try {
            val stream = if (useMediaStream) AudioManager.STREAM_MUSIC else AudioManager.STREAM_ALARM
            val tg = ToneGenerator(stream, 100)
            synchronized(lock) {
                if (playToken.get() != token) {
                    tg.release()
                    return false
                }
                fallbackToneGen = tg
            }
            if (singleBurst) {
                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900)
                delay(1000L)
            } else {
                while (playToken.get() == token) {
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
                    delay(900L)
                }
            }
            synchronized(lock) {
                if (fallbackToneGen === tg) {
                    fallbackToneGen = null
                }
            }
            tg.release()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(ALARM_TAG, "ToneGenerator fallback failed: ${e.message}")
            false
        }
    }

    fun stop() {
        stopInternal(bumpToken = true)
    }

    private fun stopInternal(bumpToken: Boolean) {
        if (bumpToken) {
            playToken.incrementAndGet()
        }
        val jobToCancel: Job?
        val trackToStop: AudioTrack?
        val ringtoneToStop: Ringtone?
        val tgToStop: ToneGenerator?
        synchronized(lock) {
            jobToCancel = playJob
            playJob = null
            trackToStop = currentTrack
            currentTrack = null
            ringtoneToStop = fallbackRingtone
            fallbackRingtone = null
            tgToStop = fallbackToneGen
            fallbackToneGen = null
        }
        jobToCancel?.cancel()
        if (trackToStop != null) releaseTrackInstance(trackToStop)
        if (ringtoneToStop != null) {
            try { ringtoneToStop.stop() } catch (_: Exception) {}
        }
        if (tgToStop != null) {
            try { tgToStop.stopTone(); tgToStop.release() } catch (_: Exception) {}
        }
        stopVibration()
    }

    private fun releaseTrackInstance(track: AudioTrack) {
        try {
            track.pause()
            track.flush()
            track.stop()
        } catch (_: Exception) {}
        try {
            track.release()
        } catch (_: Exception) {}
    }

    private fun startVibration(context: Context, singleBurst: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            activeVibrator = vibrator
            val timings = longArrayOf(0L, 450L, 250L, 450L, 450L)
            val amplitudes = intArrayOf(0, 230, 0, 230, 0)
            val repeat = if (singleBurst) -1 else 0
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, repeat))
        } catch (e: Exception) {
            Log.w(ALARM_TAG, "Vibration skipped: ${e.message}")
        }
    }

    private fun stopVibration() {
        try { activeVibrator?.cancel() } catch (_: Exception) {}
        activeVibrator = null
    }

    fun isAlarmStreamMuted(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            am.getStreamVolume(AudioManager.STREAM_ALARM) <= 0
        } catch (_: Exception) {
            false
        }
    }

    fun isMediaStreamMuted(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            am.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0
        } catch (_: Exception) {
            false
        }
    }

    private fun synthesizePattern(preset: AlarmRingtonePreset): ShortArray {
        val totalSamples = (SAMPLE_RATE * PATTERN_DURATION_SEC).toInt()
        val buf = ShortArray(totalSamples)

        when (preset) {
            AlarmRingtonePreset.CLASSIC_CHIME -> {
                val notes = listOf(
                    Triple(0.0, 0.28, 523.25),   // C5
                    Triple(0.22, 0.28, 659.25),  // E5
                    Triple(0.44, 0.32, 783.99),  // G5
                    Triple(0.70, 0.45, 1046.50)  // C6
                )
                for ((startSec, durSec, freq) in notes) {
                    addTone(buf, startSec, durSec, freq, 0.78)
                }
            }
            AlarmRingtonePreset.BRIGHT_BELL -> {
                val hits = listOf(0.0, 0.38, 0.76)
                for (startSec in hits) {
                    addTone(buf, startSec, 0.32, 880.0, 0.65)
                    addTone(buf, startSec, 0.32, 1760.0, 0.30)
                }
            }
            AlarmRingtonePreset.URGENT_PULSE -> {
                val beeps = listOf(0.0, 0.20, 0.40, 0.80, 1.00, 1.20)
                for (startSec in beeps) {
                    addTone(buf, startSec, 0.14, 987.77, 0.85)
                }
            }
        }
        return buf
    }

    private fun addTone(buf: ShortArray, startSec: Double, durSec: Double, freqHz: Double, amp: Double) {
        val startIdx = (startSec * SAMPLE_RATE).toInt().coerceIn(0, buf.size)
        val count = (durSec * SAMPLE_RATE).toInt()
        val endIdx = (startIdx + count).coerceAtMost(buf.size)
        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toDouble() / SAMPLE_RATE
            val env = exp(-t * 5.2) * (if (t < 0.008) t / 0.008 else 1.0)
            val sample = (sin(2.0 * PI * freqHz * t) * env * amp * Short.MAX_VALUE).toInt()
            val mixed = (buf[i].toInt() + sample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buf[i] = mixed.toShort()
        }
    }

    /**
     * Launches Android's native Clock app pre-filled with the requested Opening/Closing alarm.
     * Falls back cleanly to copying a reminder string if no Clock handler is available.
     */
    fun launchNativeAlarmOrCopy(
        context: Context,
        timeHhMm: String,
        label: String
    ): Boolean {
        val normalized = FormatUtils.normalizeClosingTime(timeHhMm) ?: "21:00"
        val hour = normalized.substringBefore(":").toIntOrNull() ?: 21
        val minute = normalized.substringAfter(":").toIntOrNull() ?: 0
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            copyReminderToClipboard(context, "$label — ${FormatUtils.formatTime12h(normalized)}")
            false
        }
    }

    fun copyReminderToClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Byabsha Alarm", text))
    }
}
