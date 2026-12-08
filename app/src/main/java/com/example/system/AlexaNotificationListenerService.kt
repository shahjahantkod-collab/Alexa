package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.domain.model.CapturedNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AlexaNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val existing = activeNotifications
                ?.filter { !it.isOngoing }
                ?.take(20)
                ?.mapNotNull { toCaptured(it) }
                .orEmpty()
            _notifications.value = existing
        } catch (_: Exception) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.isOngoing || sbn.packageName == packageName) return
        val item = toCaptured(sbn) ?: return
        val updated = (listOf(item) + _notifications.value.filterNot { it.id == item.id }).take(25)
        _notifications.value = updated
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        _notifications.value = _notifications.value.filterNot { it.id == sbn.key }
    }

    private fun toCaptured(sbn: StatusBarNotification): CapturedNotification? {
        val extras = sbn.notification?.extras ?: return null
        val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null
        val appLabel = try {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            sbn.packageName
        }
        return CapturedNotification(
            id = sbn.key,
            appName = appLabel,
            title = title.ifBlank { appLabel },
            text = text,
            timestampMs = sbn.postTime
        )
    }

    companion object {
        private val _notifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
        val notifications: StateFlow<List<CapturedNotification>> = _notifications.asStateFlow()

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val cn = ComponentName(context, AlexaNotificationListenerService::class.java)
            return flat.split(":").any {
                ComponentName.unflattenFromString(it) == cn
            }
        }

        fun openNotificationAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
