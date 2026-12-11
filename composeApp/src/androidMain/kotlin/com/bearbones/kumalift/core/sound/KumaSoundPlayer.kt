package com.bearbones.kumalift.core.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.bearbones.kumalift.R
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.domain.model.RestTimerSoundSource
import com.bearbones.kumalift.domain.model.SoundVolume
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlin.math.sqrt

object KumaSoundPlayer {

    private const val TAG = "KumaSoundPlayer"

    private val soundPoolLock = Any()
    @Volatile
    private var soundPool: SoundPool? = null

    private val soundIdMap = ConcurrentHashMap<SoundEvent, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val activeSoundPoolStreamIds = ConcurrentHashMap.newKeySet<Int>()

    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private val backgroundExecutor = Executors.newSingleThreadExecutor()

    private val eventToResource = mapOf(
        SoundEvent.REST_END to R.raw.kumalift_rest_end,
        SoundEvent.TICK to R.raw.kumalift_tick,
        SoundEvent.SET_DONE to R.raw.kumalift_set_done,
        SoundEvent.PR to R.raw.kumalift_pr,
        SoundEvent.WORKOUT_DONE to R.raw.kumalift_workout_done,
        SoundEvent.REMINDER to R.raw.kumalift_reminder,
        SoundEvent.ERROR to R.raw.kumalift_error
    )

    private val soundDurationsMs = mapOf(
        SoundEvent.REST_END to 1000L,
        SoundEvent.TICK to 120L,
        SoundEvent.SET_DONE to 150L,
        SoundEvent.PR to 1400L,
        SoundEvent.WORKOUT_DONE to 1800L,
        SoundEvent.REMINDER to 1200L,
        SoundEvent.ERROR to 500L
    )

    var onCustomSoundCompletion: (() -> Unit)? = null

    fun initialize(context: Context) {
        val appContext = context.applicationContext ?: context
        backgroundExecutor.execute {
            initializeInternal(appContext)
        }
    }

    private fun initializeInternal(context: Context) {
        synchronized(soundPoolLock) {
            if (soundPool != null) return

            try {
                // AudioAttributes.USAGE_MEDIA routes through STREAM_MUSIC (Media Volume),
                // matching the in-app sound volume slider and ensuring ducking with background music works reliably.
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(audioAttributes)
                    .build()

                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds.add(sampleId)
                        KumaLogger.i(TAG, "SoundPool sample loaded: $sampleId")
                    } else {
                        KumaLogger.w(TAG, "SoundPool sample load failed with status=$status for sampleId=$sampleId")
                    }
                }

                soundPool = pool

                for ((event, resId) in eventToResource) {
                    try {
                        val sampleId = pool.load(context, resId, 1)
                        if (sampleId != 0) {
                            soundIdMap[event] = sampleId
                            KumaLogger.i(TAG, "SoundPool registered $event -> sampleId=$sampleId")
                        }
                    } catch (t: Throwable) {
                        KumaLogger.w(TAG, "SoundPool load failed for $event: ${t.message}")
                    }
                }
            } catch (t: Throwable) {
                KumaLogger.e(TAG, "SoundPool initialization exception", t)
            }
        }
    }

    fun resolveAudioGain(volumePercent: Int): Float {
        val linear = (volumePercent / 100f).coerceIn(0f, 1f)
        return if (linear <= 0f) 0f else sqrt(linear)
    }

    fun play(context: Context, event: SoundEvent, volumePercent: Int) {
        val appContext = context.applicationContext ?: context
        val volumeMultiplier = resolveAudioGain(volumePercent)
        if (volumeMultiplier <= 0f) {
            KumaLogger.d(TAG, "Muted (volume 0%) for $event")
            return
        }
        stopCustomSound()
        stopFallbackPlayer()
        val resId = eventToResource[event]

        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.let { am ->
            requestTransientDuckFocus(am)
        }

        val pool = soundPool
        val soundId = soundIdMap[event]
        var playedViaSoundPool = false

        if (pool != null && soundId != null && loadedSoundIds.contains(soundId)) {
            try {
                val streamId = pool.play(
                    soundId,
                    volumeMultiplier,
                    volumeMultiplier,
                    1,
                    0,
                    1.0f
                )
                if (streamId != 0) {
                    playedViaSoundPool = true
                    activeSoundPoolStreamIds.add(streamId)
                    KumaLogger.i(TAG, "Played $event via SoundPool (streamId=$streamId, vol=$volumeMultiplier)")
                } else {
                    KumaLogger.w(TAG, "SoundPool.play returned 0 for $event; falling back to MediaPlayer")
                }
            } catch (t: Throwable) {
                KumaLogger.w(TAG, "SoundPool.play exception for $event: ${t.message}")
            }
        }

        // Guaranteed fallback if SoundPool is not yet loaded, missing, or failed to start playback
        if (!playedViaSoundPool && resId != null) {
            playFallbackMediaPlayer(appContext, resId, volumeMultiplier)
            if (soundPool == null) {
                initialize(appContext)
            }
        }

        val duration = soundDurationsMs[event] ?: 1000L
        audioManager?.let { scheduleAbandonFocus(it, duration) }
    }

    private var activeFallbackPlayer: MediaPlayer? = null

    private fun playFallbackMediaPlayer(context: Context, resId: Int, volumeMultiplier: Float) {
        var mp: MediaPlayer? = null
        try {
            stopFallbackPlayer()
            val afd = context.resources.openRawResourceFd(resId) ?: return
            val player = MediaPlayer()
            mp = player
            afd.use { descriptor ->
                player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            }
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val useAlarmStream = resolveTimerAudioUsage(audioManager, preferAlarmStream = false)
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setOnCompletionListener {
                synchronized(customPlayerLock) {
                    if (activeFallbackPlayer === it) {
                        activeFallbackPlayer = null
                    }
                }
                try { it.release() } catch (_: Throwable) {}
            }
            player.setOnErrorListener { it, _, _ ->
                synchronized(customPlayerLock) {
                    if (activeFallbackPlayer === it) {
                        activeFallbackPlayer = null
                    }
                }
                try { it.release() } catch (_: Throwable) {}
                true
            }
            player.prepare()
            player.setVolume(volumeMultiplier, volumeMultiplier)
            player.start()
            synchronized(customPlayerLock) {
                activeFallbackPlayer = player
            }
            KumaLogger.i(TAG, "Fallback MediaPlayer played resId=$resId (vol=$volumeMultiplier)")
        } catch (t: Throwable) {
            try { mp?.release() } catch (_: Throwable) {}
            KumaLogger.e(TAG, "Fallback MediaPlayer failed for resId=$resId", t)
        }
    }

    fun stopFallbackPlayer() {
        val player = synchronized(customPlayerLock) {
            val p = activeFallbackPlayer
            activeFallbackPlayer = null
            p
        }
        if (player != null) {
            try { player.stop() } catch (_: Throwable) {}
            try { player.reset() } catch (_: Throwable) {}
            try { player.release() } catch (_: Throwable) {}
        }
    }

    private val focusLock = Any()
    private var activeFocusRequest: AudioFocusRequest? = null
    private var pendingAbandonRunnable: Runnable? = null

    private fun requestTransientDuckFocus(audioManager: AudioManager, useAlarmUsage: Boolean = false) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val playbackAttributes = AudioAttributes.Builder()
                    .setUsage(if (useAlarmUsage) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(playbackAttributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { /* Ducking handled by system */ }
                    .build()

                synchronized(focusLock) {
                    activeFocusRequest = focusRequest
                }
                audioManager.requestAudioFocus(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    if (useAlarmUsage) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (t: Throwable) {
            KumaLogger.w(TAG, "Failed to request audio focus: ${t.message}")
        }
    }

    private fun scheduleAbandonFocus(audioManager: AudioManager, durationMs: Long) {
        val runnable = Runnable {
            abandonFocus(audioManager)
        }
        synchronized(focusLock) {
            pendingAbandonRunnable?.let { handler.removeCallbacks(it) }
            pendingAbandonRunnable = runnable
        }
        handler.postDelayed(runnable, durationMs + 100L)
    }

    private fun abandonFocus(audioManager: AudioManager) {
        try {
            val request = synchronized(focusLock) {
                pendingAbandonRunnable?.let { handler.removeCallbacks(it) }
                pendingAbandonRunnable = null
                val req = activeFocusRequest
                activeFocusRequest = null
                req
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                request?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (t: Throwable) {
            KumaLogger.w(TAG, "Failed to abandon audio focus: ${t.message}")
        }
    }

    fun release() {
        stopCustomSound()
        synchronized(soundPoolLock) {
            soundPool?.release()
            soundPool = null
            loadedSoundIds.clear()
            soundIdMap.clear()
        }
    }

    fun play(context: Context, event: SoundEvent, volume: SoundVolume) {
        play(context, event, volume.percent)
    }

    private var activeCustomPlayer: MediaPlayer? = null
    private val customPlayerLock = Any()

    private val loopSafetyLock = Any()
    private var loopSafetyRunnable: Runnable? = null

    private fun scheduleLoopSafetyStop(context: Context) {
        val appContext = context.applicationContext ?: context
        val runnable = Runnable { stopAllSounds(appContext) }
        synchronized(loopSafetyLock) {
            loopSafetyRunnable?.let { handler.removeCallbacks(it) }
            loopSafetyRunnable = runnable
        }
        handler.postDelayed(runnable, 300_000L)
    }

    private fun cancelLoopSafetyStop() {
        synchronized(loopSafetyLock) {
            loopSafetyRunnable?.let { handler.removeCallbacks(it) }
            loopSafetyRunnable = null
        }
    }

    fun playCustomSound(
        context: Context,
        filePath: String,
        volumeMultiplier: Float,
        loop: Boolean = false,
        preferAlarmStream: Boolean = false
    ) {
        stopCustomSound()
        if (volumeMultiplier <= 0f) {
            KumaLogger.d(TAG, "Muted (volume 0%) for custom sound")
            return
        }
        val appContext = context.applicationContext ?: context
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) {
            KumaLogger.w(TAG, "Custom sound file not found or unreadable: $filePath. Falling back to built-in sound.")
            if (loop) {
                playBuiltinRestEnd(appContext, (volumeMultiplier * 100).toInt(), volumeMultiplier, forceAlarmStream = preferAlarmStream, loop = true)
            } else {
                play(appContext, SoundEvent.REST_END, (volumeMultiplier * 100).toInt())
            }
            return
        }

        playAlarmMediaPlayer(
            appContext,
            volumeMultiplier,
            "custom sound from $filePath",
            loop = loop,
            forceUsageMedia = !preferAlarmStream
        ) { mp ->
            mp.setDataSource(file.absolutePath)
        }
    }

    fun playSystemDefaultSound(
        context: Context,
        volumeMultiplier: Float,
        loop: Boolean = false,
        preferAlarmStream: Boolean = false
    ) {
        stopCustomSound()
        if (volumeMultiplier <= 0f) {
            KumaLogger.d(TAG, "Muted (volume 0%) for system default sound")
            return
        }
        val appContext = context.applicationContext ?: context
        val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (defaultUri == null) {
            if (loop) {
                playBuiltinRestEnd(appContext, (volumeMultiplier * 100).toInt(), volumeMultiplier, forceAlarmStream = preferAlarmStream, loop = true)
            } else {
                play(appContext, SoundEvent.REST_END, (volumeMultiplier * 100).toInt())
            }
            return
        }

        playAlarmMediaPlayer(
            appContext,
            volumeMultiplier,
            "system default sound",
            loop = loop,
            forceUsageMedia = !preferAlarmStream
        ) { mp ->
            mp.setDataSource(appContext, defaultUri)
        }
    }

    private fun resolveTimerAudioUsage(audioManager: AudioManager?, preferAlarmStream: Boolean): Boolean {
        if (audioManager == null) return preferAlarmStream
        val alarmVol = try { audioManager.getStreamVolume(AudioManager.STREAM_ALARM) } catch (_: Throwable) { 1 }
        val mediaVol = try { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) } catch (_: Throwable) { 0 }
        return resolveTimerStreamUseAlarm(preferAlarmStream, alarmVol, mediaVol)
    }

    private fun playAlarmMediaPlayer(
        appContext: Context,
        volumeMultiplier: Float,
        label: String,
        loop: Boolean = false,
        forceUsageMedia: Boolean = false,
        configureSource: (MediaPlayer) -> Unit
    ) {
        var mp: MediaPlayer? = null
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val useAlarmUsage = resolveTimerAudioUsage(audioManager, preferAlarmStream = !forceUsageMedia)
        try {
            audioManager?.let { requestTransientDuckFocus(it, useAlarmUsage = useAlarmUsage) }

            val player = MediaPlayer()
            mp = player
            configureSource(player)
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(if (useAlarmUsage) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.isLooping = loop
            player.setOnCompletionListener {
                if (loop && activeCustomPlayer === it && isLoopScheduled()) {
                    // Fallback for OEM streams that ignore native isLooping
                    try {
                        it.seekTo(0)
                        it.start()
                        return@setOnCompletionListener
                    } catch (_: Throwable) {}
                }
                synchronized(customPlayerLock) {
                    if (activeCustomPlayer === it) {
                        activeCustomPlayer = null
                    }
                }
                try { it.release() } catch (_: Throwable) {}
                audioManager?.let { am -> abandonFocus(am) }
                notifyPlaybackStopped()
            }
            player.setOnErrorListener { it, what, extra ->
                KumaLogger.w(TAG, "MediaPlayer $label error what=$what extra=$extra. Falling back to built-in.")
                synchronized(customPlayerLock) {
                    if (activeCustomPlayer === it) {
                        activeCustomPlayer = null
                    }
                }
                try { it.release() } catch (_: Throwable) {}
                audioManager?.let { am -> abandonFocus(am) }
                notifyPlaybackStopped()
                if (loop) {
                    playBuiltinRestEnd(appContext, (volumeMultiplier * 100).toInt(), volumeMultiplier, forceAlarmStream = !forceUsageMedia, loop = true)
                } else {
                    play(appContext, SoundEvent.REST_END, (volumeMultiplier * 100).toInt())
                }
                true
            }
            player.prepare()
            player.setVolume(volumeMultiplier, volumeMultiplier)
            player.start()
            synchronized(customPlayerLock) {
                activeCustomPlayer = player
            }
            if (loop) {
                scheduleLoopSafetyStop(appContext)
            }
            KumaLogger.i(TAG, "Playing $label at volume $volumeMultiplier (loop=$loop)")
        } catch (e: Exception) {
            KumaLogger.e(TAG, "Failed to play $label: ${e.message}. Falling back.", e)
            try { mp?.release() } catch (_: Throwable) {}
            audioManager?.let { abandonFocus(it) }
            stopCustomSound()
            if (loop) {
                playBuiltinRestEnd(appContext, (volumeMultiplier * 100).toInt(), volumeMultiplier, forceAlarmStream = !forceUsageMedia, loop = true)
            } else {
                play(appContext, SoundEvent.REST_END, (volumeMultiplier * 100).toInt())
            }
        }
    }

    private fun isLoopScheduled(): Boolean = synchronized(loopSafetyLock) { loopSafetyRunnable != null }

    private fun notifyPlaybackStopped() {
        try {
            handler.post {
                onCustomSoundCompletion?.invoke()
            }
        } catch (_: Throwable) {
            onCustomSoundCompletion?.invoke()
        }
    }

    fun playRestTimerSound(
        context: Context,
        volumePercent: Int,
        source: RestTimerSoundSource,
        customPath: String?,
        forceAlarmStream: Boolean = false,
        loop: Boolean = false
    ) {
        val volumeMultiplier = resolveAudioGain(volumePercent)
        if (volumeMultiplier <= 0f) {
            KumaLogger.d(TAG, "Muted (volume 0%) for rest timer sound")
            return
        }
        val appContext = context.applicationContext ?: context
        when (source) {
            RestTimerSoundSource.CUSTOM -> {
                if (!customPath.isNullOrBlank()) {
                    playCustomSound(appContext, customPath, volumeMultiplier, loop = loop, preferAlarmStream = forceAlarmStream)
                } else {
                    playBuiltinRestEnd(appContext, volumePercent, volumeMultiplier, forceAlarmStream, loop = loop)
                }
            }
            RestTimerSoundSource.SYSTEM_DEFAULT -> {
                playSystemDefaultSound(appContext, volumeMultiplier, loop = loop, preferAlarmStream = forceAlarmStream)
            }
            RestTimerSoundSource.BUILTIN -> {
                playBuiltinRestEnd(appContext, volumePercent, volumeMultiplier, forceAlarmStream, loop = loop)
            }
        }
    }

    private fun playBuiltinRestEnd(
        appContext: Context,
        volumePercent: Int,
        volumeMultiplier: Float,
        forceAlarmStream: Boolean,
        loop: Boolean = false
    ) {
        if (!forceAlarmStream && !loop) {
            play(appContext, SoundEvent.REST_END, volumePercent)
            return
        }
        stopCustomSound()
        stopFallbackPlayer()
        // Unified MediaPlayer path supports hardware isLooping for 1s/2s+ alarms in foreground (USAGE_MEDIA) and background (USAGE_ALARM)
        playAlarmMediaPlayer(
            appContext,
            volumeMultiplier,
            if (forceAlarmStream) "builtin rest_end alarm" else "builtin rest_end media",
            loop = loop,
            forceUsageMedia = !forceAlarmStream
        ) { mp ->
            val afd = appContext.resources.openRawResourceFd(R.raw.kumalift_rest_end)
                ?: throw IllegalStateException("Missing raw resource kumalift_rest_end")
            afd.use { d -> mp.setDataSource(d.fileDescriptor, d.startOffset, d.length) }
        }
    }

    fun playRestTimerSound(
        context: Context,
        volume: SoundVolume,
        source: RestTimerSoundSource,
        customPath: String?
    ) {
        playRestTimerSound(context, volume.percent, source, customPath)
    }

    fun stopCustomSound() {
        cancelLoopSafetyStop()
        val player = synchronized(customPlayerLock) {
            val p = activeCustomPlayer
            activeCustomPlayer = null
            p
        }
        if (player != null) {
            try { player.stop() } catch (_: Throwable) {}
            try { player.reset() } catch (_: Throwable) {}
            try { player.release() } catch (_: Throwable) {}
        }
        val ctx = AndroidAppProvider.appContext
        val audioManager = ctx?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.let { abandonFocus(it) }
    }

    /**
     * Stops only looping/alarm rest-timer players without killing short SoundPool feedback
     * (e.g. SET_DONE or PR chimes triggered right as auto-rest starts).
     */
    fun stopRestTimerAlarmOnly(context: Context? = null) {
        cancelLoopSafetyStop()
        stopRestTimerRingingLoop(context)
        stopCustomSound()
    }

    fun stopAllSounds(context: Context? = null) {
        stopRestTimerAlarmOnly(context)
        stopFallbackPlayer()
        synchronized(soundPoolLock) {
            try {
                soundPool?.let { pool ->
                    activeSoundPoolStreamIds.forEach { sId ->
                        try { pool.stop(sId) } catch (_: Throwable) {}
                    }
                    activeSoundPoolStreamIds.clear()
                    pool.autoPause()
                }
            } catch (_: Throwable) {}
        }
        val ctx = context ?: AndroidAppProvider.appContext
        val audioManager = ctx?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.let { abandonFocus(it) }
    }

    @Volatile
    private var ringingLoopActive = false
    private var ringingLoopRunnable: Runnable? = null

    fun startRestTimerRingingLoop(
        context: Context,
        volumePercent: Int,
        source: RestTimerSoundSource,
        customPath: String?,
        playSound: Boolean,
        vibrate: Boolean
    ) {
        val appContext = context.applicationContext ?: context
        stopRestTimerRingingLoop(appContext)
        ringingLoopActive = true
        if (playSound && volumePercent > 0) {
            playRestTimerSound(appContext, volumePercent, source, customPath, forceAlarmStream = true, loop = true)
        }
        if (!vibrate) return
        val startedAtMs = System.currentTimeMillis()
        val runnable = object : Runnable {
            override fun run() {
                if (!ringingLoopActive) return
                // Safety cap after 5 minutes so an unattended timer cannot drain battery endlessly
                if (System.currentTimeMillis() - startedAtMs >= 300_000L) {
                    stopRestTimerRingingLoop(appContext)
                    return
                }
                triggerAlarmPulseVibration(appContext)
                if (ringingLoopActive) {
                    handler.postDelayed(this, 2_400L)
                }
            }
        }
        ringingLoopRunnable = runnable
        handler.post(runnable)
    }

    fun stopRestTimerRingingLoop(context: Context? = null) {
        ringingLoopActive = false
        ringingLoopRunnable?.let { handler.removeCallbacks(it) }
        ringingLoopRunnable = null
        val ctx = context ?: AndroidAppProvider.appContext ?: return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.cancel()
        } catch (_: Throwable) {}
    }

    private fun triggerAlarmPulseVibration(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 350, 200, 350), -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 350, 200, 350), -1)
                }
            }
        } catch (_: Throwable) {}
    }
}

internal fun resolveTimerStreamUseAlarm(
    preferAlarmStream: Boolean,
    alarmVolume: Int,
    mediaVolume: Int
): Boolean = if (preferAlarmStream) {
    alarmVolume > 0 || mediaVolume <= 0
} else {
    // Foreground timer & Settings previews honor STREAM_MUSIC (Media Volume & Bluetooth)
    // when available, falling back to ALARM only if Media Volume is muted while Alarm > 0.
    mediaVolume <= 0 && alarmVolume > 0
}
