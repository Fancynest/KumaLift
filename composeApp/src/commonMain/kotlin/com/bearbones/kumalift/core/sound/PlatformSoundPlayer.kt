package com.bearbones.kumalift.core.sound

import com.bearbones.kumalift.domain.model.RestTimerSoundSource

expect object PlatformSoundPlayer {
    fun playSound(event: SoundEvent, volumePercent: Int)
    fun playRestTimerSound(
        volumePercent: Int,
        source: RestTimerSoundSource,
        customPath: String?
    )
    fun playCustomSound(filePath: String, volumePercent: Int)
    fun playSystemDefaultSound(volumePercent: Int)
    fun stopRestTimerSound()
    fun playHaptic()
    fun cancelRestFinishedNotification()
    fun postRestFinishedNotification(channelVariant: ChannelVariant)
    fun isAppInForeground(): Boolean
    fun isScreenInteractive(): Boolean
    fun getRingerMode(): RingerMode
    fun isDoNotDisturbActive(): Boolean
    fun hasNotificationPermission(): Boolean
}
