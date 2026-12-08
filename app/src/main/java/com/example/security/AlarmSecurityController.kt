package com.example.security

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmSecurityController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var volumeLockJob: Job? = null
    private var fallbackToneJob: Job? = null

    @Volatile
    var isAlarmPlaying: Boolean = false
        private set

    fun startViolationAlarm() {
        if (isAlarmPlaying) return
        isAlarmPlaying = true

        forceMaxVolume()
        startVolumeEnforcementLoop()
        startNativeAlarmAudio()
    }

    fun stopAlarm() {
        isAlarmPlaying = false
        volumeLockJob?.cancel()
        volumeLockJob = null
        fallbackToneJob?.cancel()
        fallbackToneJob = null

        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }

        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        } finally {
            toneGenerator = null
        }
    }

    private fun forceMaxVolume() {
        try {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return
            val maxAlarmVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxAlarmVol, 0)
            val maxMusicVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxMusicVol, 0)
        } catch (_: Exception) {
        }
    }

    private fun startVolumeEnforcementLoop() {
        volumeLockJob?.cancel()
        volumeLockJob = scope.launch {
            while (isActive && isAlarmPlaying) {
                forceMaxVolume()
                delay(500L)
            }
        }
    }

    private fun startNativeAlarmAudio() {
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (alarmUri != null) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appContext, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                return
            } catch (_: Exception) {
                try {
                    mediaPlayer?.release()
                } catch (_: Exception) {
                }
                mediaPlayer = null
            }
        }

        startToneGeneratorFallback()
    }

    private fun startToneGeneratorFallback() {
        fallbackToneJob?.cancel()
        fallbackToneJob = scope.launch(Dispatchers.Default) {
            val tg = try {
                ToneGenerator(AudioManager.STREAM_ALARM, 100)
            } catch (_: Exception) {
                null
            }
            toneGenerator = tg
            while (isActive && isAlarmPlaying && tg != null) {
                try {
                    tg.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 450)
                } catch (_: Exception) {
                }
                delay(600L)
            }
        }
    }
}
