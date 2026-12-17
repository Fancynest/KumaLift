package com.bearbones.kumalift.core.smartwatch

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.bearbones.kumalift.MainActivity
import com.bearbones.kumalift.core.logging.KumaLogger
import com.bearbones.kumalift.core.notification.PlatformNotificationChannels
import com.bearbones.kumalift.domain.model.AppLanguage
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.domain.model.SmartwatchConnectionStatus
import com.bearbones.kumalift.domain.model.SmartwatchDeviceType
import com.bearbones.kumalift.domain.model.SmartwatchSyncEvent
import com.bearbones.kumalift.domain.model.SmartwatchWorkoutPayload
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

actual object SmartwatchCompanionManager : MessageClient.OnMessageReceivedListener {
    actual val deviceType: SmartwatchDeviceType = SmartwatchDeviceType.WEAR_OS

    private val _connectionStatus = MutableStateFlow(SmartwatchConnectionStatus.DISCONNECTED)
    actual val connectionStatus: StateFlow<SmartwatchConnectionStatus> = _connectionStatus.asStateFlow()

    private var eventListener: ((SmartwatchSyncEvent) -> Unit)? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private const val PATH_WORKOUT_UPDATE = "/kumalift/workout_update"
    private const val PATH_TIMER_TICK = "/kumalift/timer_tick"
    private const val PATH_HAPTIC = "/kumalift/haptic"
    private const val PATH_EVENT = "/kumalift/event"
    private const val NOTIF_ID_SMARTBAND_TEST = 2005

    var isTestMode: Boolean = false

    actual fun connect() {
        if (isTestMode || AndroidAppProvider.appContext == null) {
            _connectionStatus.value = SmartwatchConnectionStatus.CONNECTED
            return
        }
        val context = AndroidAppProvider.appContext ?: return
        _connectionStatus.value = SmartwatchConnectionStatus.CONNECTING
        scope.launch {
            try {
                val nodes = Tasks.await(
                    Wearable.getNodeClient(context).connectedNodes,
                    5L,
                    TimeUnit.SECONDS
                )
                if (nodes.isNotEmpty()) {
                    _connectionStatus.value = SmartwatchConnectionStatus.CONNECTED
                    KumaLogger.i("SmartwatchCompanionManager", "Wear OS node connected: ${nodes.first().id}")
                } else {
                    _connectionStatus.value = SmartwatchConnectionStatus.DISCONNECTED
                    KumaLogger.i("SmartwatchCompanionManager", "No Wear OS nodes found")
                }
                Wearable.getMessageClient(context).addListener(this@SmartwatchCompanionManager)
            } catch (e: Exception) {
                KumaLogger.w("SmartwatchCompanionManager", "Failed to connect Wear OS: ${e.message}")
                _connectionStatus.value = SmartwatchConnectionStatus.DISCONNECTED
            }
        }
    }

    actual fun disconnect() {
        val context = AndroidAppProvider.appContext
        if (context != null) {
            try {
                Wearable.getMessageClient(context).removeListener(this)
            } catch (e: Exception) {
                KumaLogger.w("SmartwatchCompanionManager", "Failed to remove listener: ${e.message}")
            }
        }
        _connectionStatus.value = SmartwatchConnectionStatus.DISCONNECTED
        KumaLogger.i("SmartwatchCompanionManager", "Wear OS companion disconnected")
    }

    actual fun sendActiveWorkoutUpdate(payload: SmartwatchWorkoutPayload) {
        if (_connectionStatus.value != SmartwatchConnectionStatus.CONNECTED) return
        val context = AndroidAppProvider.appContext ?: return
        scope.launch {
            try {
                val json = Json.encodeToString(payload)
                val bytes = json.toByteArray(Charsets.UTF_8)
                val nodes = Tasks.await(
                    Wearable.getNodeClient(context).connectedNodes,
                    5L,
                    TimeUnit.SECONDS
                )
                for (node in nodes) {
                    Wearable.getMessageClient(context).sendMessage(node.id, PATH_WORKOUT_UPDATE, bytes)
                }
            } catch (e: Exception) {
                KumaLogger.w("SmartwatchCompanionManager", "Error sending workout update: ${e.message}")
            }
        }
    }

    actual fun sendRestTimerTick(remainingSeconds: Int) {
        if (_connectionStatus.value != SmartwatchConnectionStatus.CONNECTED) return
        val context = AndroidAppProvider.appContext ?: return
        scope.launch {
            try {
                val bytes = remainingSeconds.toString().toByteArray(Charsets.UTF_8)
                val nodes = Tasks.await(
                    Wearable.getNodeClient(context).connectedNodes,
                    5L,
                    TimeUnit.SECONDS
                )
                for (node in nodes) {
                    Wearable.getMessageClient(context).sendMessage(node.id, PATH_TIMER_TICK, bytes)
                }
            } catch (e: Exception) {
                // Ignore dropped ticks
            }
        }
    }

    actual fun sendHapticPulse() {
        if (_connectionStatus.value != SmartwatchConnectionStatus.CONNECTED) return
        val context = AndroidAppProvider.appContext ?: return
        scope.launch {
            try {
                val nodes = Tasks.await(
                    Wearable.getNodeClient(context).connectedNodes,
                    5L,
                    TimeUnit.SECONDS
                )
                for (node in nodes) {
                    Wearable.getMessageClient(context).sendMessage(node.id, PATH_HAPTIC, ByteArray(0))
                }
            } catch (e: Exception) {
                KumaLogger.w("SmartwatchCompanionManager", "Error sending haptic: ${e.message}")
            }
        }
    }

    actual fun sendTestWristAlert(title: String, message: String): Boolean {
        if (isTestMode) return true
        val context = AndroidAppProvider.appContext ?: return false
        sendHapticPulse()
        return try {
            val prefs = context.getSharedPreferences("kumalift_reminders", Context.MODE_PRIVATE)
            val langStr = prefs.getString("language_code", null)
            val appLanguage = runCatching {
                if (langStr != null) AppLanguage.valueOf(langStr) else AppLanguage.SYSTEM
            }.getOrDefault(AppLanguage.SYSTEM)
            PlatformNotificationChannels.ensureChannels(context, appLanguage)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !manager.areNotificationsEnabled()) {
                return false
            }
            val appIconRes = context.applicationInfo.icon.let { if (it != 0) it else android.R.drawable.ic_dialog_info }
            val contentIntent = PendingIntent.getActivity(
                context,
                com.bearbones.kumalift.core.notification.NotificationRequestCodes.SMARTBAND_ALERT_CONTENT,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, PlatformNotificationChannels.CHANNEL_SMARTBAND_ALERT)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            builder.setSmallIcon(appIconRes)
                .setContentTitle(title)
                .setContentText(message)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setLocalOnly(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                builder.setCategory(Notification.CATEGORY_REMINDER)
            }
            manager.notify(NOTIF_ID_SMARTBAND_TEST, builder.build())
            true
        } catch (e: Throwable) {
            KumaLogger.w("SmartwatchCompanionManager", "Failed to post wrist test alert: ${e.message}")
            false
        }
    }

    actual fun registerEventListener(listener: (SmartwatchSyncEvent) -> Unit) {
        eventListener = listener
    }

    actual fun unregisterEventListener() {
        eventListener = null
    }

    private val watchJson = Json { ignoreUnknownKeys = true }

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == PATH_EVENT) {
            try {
                val raw = String(event.data, Charsets.UTF_8)
                val syncEvent = watchJson.decodeFromString<SmartwatchSyncEvent>(raw)
                scope.launch {
                    dispatchIncomingEvent(syncEvent)
                }
            } catch (e: Exception) {
                KumaLogger.e("SmartwatchCompanionManager", "Failed to deserialize watch event: ${e.message}")
            }
        }
    }

    fun dispatchIncomingEvent(event: SmartwatchSyncEvent) {
        eventListener?.invoke(event)
    }
}
