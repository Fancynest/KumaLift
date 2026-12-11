package com.bearbones.kumalift.core.widget

import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.widget.KumaWidgetSyncBus
import com.bearbones.kumalift.widget.KumaWidgetUpdateHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

actual object KumaWidgetNotifier {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private var isUpdating = false
    private var pendingFollowUp = false

    actual fun notifyWidgetDataChanged() {
        // Immediately notify active in-process Glance sessions (<1 frame)
        KumaWidgetSyncBus.bump()

        val context = AndroidAppProvider.appContext ?: return
        val shouldStart = synchronized(lock) {
            if (isUpdating) {
                pendingFollowUp = true
                false
            } else {
                isUpdating = true
                pendingFollowUp = false
                true
            }
        }
        if (!shouldStart) return

        scope.launch {
            while (true) {
                try {
                    KumaWidgetUpdateHelper.refreshAll(context)
                } catch (_: Throwable) {
                }
                val again = synchronized(lock) {
                    if (pendingFollowUp) {
                        pendingFollowUp = false
                        true
                    } else {
                        isUpdating = false
                        false
                    }
                }
                if (!again) break
            }
        }
    }
}
