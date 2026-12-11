package com.bearbones.kumalift.core.notification

internal object NotificationRequestCodes {
    const val REST_TIMER_CONTENT = 100
    const val REST_TIMER_ADD_30 = 101
    const val REST_TIMER_SKIP = 102
    const val REST_TIMER_DISMISS = 103
    const val REST_TIMER_PAUSE = 104
    const val REST_TIMER_RESUME = 105
    const val REST_TIMER_EXPIRED_ALARM = 106
    const val REST_TIMER_EXPIRED_FSI = 107
    const val REST_TIMER_ADD_60 = 108
    const val SMARTBAND_MIRROR_CONTENT = 109
    const val SMARTBAND_ALERT_CONTENT = 110
    const val SOUND_PLAYER_ALERT_CONTENT = 111
    const val WORKOUT_REMINDER_ALARM = 4001
    const val WORKOUT_REMINDER_CONTENT = 4002
    const val AUTO_BACKUP_FAILURE_CONTENT = 4101

    val all: List<Int> = listOf(
        REST_TIMER_CONTENT,
        REST_TIMER_ADD_30,
        REST_TIMER_SKIP,
        REST_TIMER_DISMISS,
        REST_TIMER_PAUSE,
        REST_TIMER_RESUME,
        REST_TIMER_EXPIRED_ALARM,
        REST_TIMER_EXPIRED_FSI,
        REST_TIMER_ADD_60,
        SMARTBAND_MIRROR_CONTENT,
        SMARTBAND_ALERT_CONTENT,
        SOUND_PLAYER_ALERT_CONTENT,
        WORKOUT_REMINDER_ALARM,
        WORKOUT_REMINDER_CONTENT,
        AUTO_BACKUP_FAILURE_CONTENT
    )
}
