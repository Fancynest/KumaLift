package com.bearbones.kumalift.core.sound

import com.bearbones.kumalift.core.util.currentEpochMillis
import com.bearbones.kumalift.domain.model.UserSettings

object SoundManager {
    val policy = SoundPolicy()

    fun trigger(
        event: SoundEvent,
        settings: UserSettings,
        secondsRemaining: Int? = null
    ) {
        val appInForeground = PlatformSoundPlayer.isAppInForeground()
        val screenInteractive = PlatformSoundPlayer.isScreenInteractive()
        val ringerMode = PlatformSoundPlayer.getRingerMode()
        val dnd = PlatformSoundPlayer.isDoNotDisturbActive()
        val notifPerm = PlatformSoundPlayer.hasNotificationPermission()

        val decision = policy.decide(
            event = event,
            soundProfile = settings.notifications.soundProfile,
            soundAlerts = settings.logging.soundAlerts,
            restTimerAlert = settings.notifications.restTimerAlert,
            countdownBeeps = settings.notifications.countdownBeeps,
            appInForeground = appInForeground,
            screenInteractive = screenInteractive,
            ringerMode = ringerMode,
            doNotDisturbActive = dnd,
            notificationPermissionGranted = notifPerm,
            currentTimeMs = currentEpochMillis(),
            secondsRemaining = secondsRemaining
        )

        if (event == SoundEvent.REST_END) {
            val volumePercent = settings.notifications.soundVolume
            val volumeMultiplier = (volumePercent / 100f).coerceIn(0f, 1f)

            if (decision.playInAppSound && volumeMultiplier > 0f) {
                PlatformSoundPlayer.playRestTimerSound(
                    volumePercent,
                    settings.notifications.restTimerSoundSource,
                    settings.notifications.customRestTimerSoundPath
                )
            }

            if (decision.vibrate) {
                PlatformSoundPlayer.playHaptic()
            }
            return
        }

        if (decision.playInAppSound && decision.soundEventToPlay != null) {
            PlatformSoundPlayer.playSound(decision.soundEventToPlay, settings.notifications.soundVolume)
        }
        if (decision.vibrate) {
            PlatformSoundPlayer.playHaptic()
        }
        if (decision.postNotification &&
            decision.notificationChannelVariant != null &&
            event != SoundEvent.ERROR &&
            event != SoundEvent.REMINDER
        ) {
            PlatformSoundPlayer.postRestFinishedNotification(decision.notificationChannelVariant)
        }
    }

    fun isPreviewAudioAllowed(
        soundProfile: com.bearbones.kumalift.domain.model.SoundProfile,
        volumePercent: Int,
        ringerMode: RingerMode = PlatformSoundPlayer.getRingerMode(),
        doNotDisturbActive: Boolean = PlatformSoundPlayer.isDoNotDisturbActive()
    ): Boolean {
        if (volumePercent <= 0) return false
        if (soundProfile != com.bearbones.kumalift.domain.model.SoundProfile.KUMA) return false
        // In-app previews play over Media Volume so phone Vibrate mode should not silence explicit previews.
        if (ringerMode == RingerMode.SILENT) return false
        if (doNotDisturbActive) return false
        return true
    }

    fun previewSound(
        event: SoundEvent,
        volumePercent: Int,
        soundProfile: com.bearbones.kumalift.domain.model.SoundProfile =
            com.bearbones.kumalift.domain.model.SoundProfile.KUMA
    ) {
        val ringer = PlatformSoundPlayer.getRingerMode()
        val dnd = PlatformSoundPlayer.isDoNotDisturbActive()
        if (isPreviewAudioAllowed(soundProfile, volumePercent, ringer, dnd)) {
            PlatformSoundPlayer.playSound(event, volumePercent)
        } else if (soundProfile == com.bearbones.kumalift.domain.model.SoundProfile.SILENT_VIBRATE &&
            ringer != RingerMode.SILENT && !dnd
        ) {
            PlatformSoundPlayer.playHaptic()
        }
    }

    fun previewCustomSound(
        filePath: String,
        volumePercent: Int,
        soundProfile: com.bearbones.kumalift.domain.model.SoundProfile =
            com.bearbones.kumalift.domain.model.SoundProfile.KUMA
    ): Boolean {
        val ringer = PlatformSoundPlayer.getRingerMode()
        val dnd = PlatformSoundPlayer.isDoNotDisturbActive()
        if (isPreviewAudioAllowed(soundProfile, volumePercent, ringer, dnd)) {
            PlatformSoundPlayer.playCustomSound(filePath, volumePercent)
            return true
        } else if (soundProfile == com.bearbones.kumalift.domain.model.SoundProfile.SILENT_VIBRATE &&
            ringer != RingerMode.SILENT && !dnd
        ) {
            PlatformSoundPlayer.playHaptic()
        }
        return false
    }

    fun previewSystemDefaultSound(
        volumePercent: Int,
        soundProfile: com.bearbones.kumalift.domain.model.SoundProfile =
            com.bearbones.kumalift.domain.model.SoundProfile.KUMA
    ) {
        val ringer = PlatformSoundPlayer.getRingerMode()
        val dnd = PlatformSoundPlayer.isDoNotDisturbActive()
        if (isPreviewAudioAllowed(soundProfile, volumePercent, ringer, dnd)) {
            PlatformSoundPlayer.playSystemDefaultSound(volumePercent)
        } else if (soundProfile == com.bearbones.kumalift.domain.model.SoundProfile.SILENT_VIBRATE &&
            ringer != RingerMode.SILENT && !dnd
        ) {
            PlatformSoundPlayer.playHaptic()
        }
    }

    var onPlaybackStopped: (() -> Unit)? = null

    fun stopSound() {
        PlatformSoundPlayer.stopRestTimerSound()
        onPlaybackStopped?.invoke()
    }
}
