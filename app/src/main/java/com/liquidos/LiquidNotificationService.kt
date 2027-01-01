package com.liquidos

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiquidNotification(
    val key: String,
    val appName: String,
    val title: String,
    val text: String
)

class LiquidNotificationService : NotificationListenerService() {
    override fun onCreate() {
        super.onCreate()
        companionListener = this
    }

    override fun onDestroy() {
        if (companionListener === this) companionListener = null
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        val current = activeNotifications?.mapNotNull { sbn ->
            val extras = sbn.notification.extras
            val title = extras.getCharSequence("android.title")?.toString().orEmpty()
            val text = extras.getCharSequence("android.text")?.toString().orEmpty()
            if (title.isBlank() && text.isBlank()) return@mapNotNull null

            LiquidNotification(
                key = sbn.key,
                appName = sbn.packageName.substringAfterLast('.'),
                title = title,
                text = text
            )
        }.orEmpty()

        _notifications.value = current
    }

    companion object {
        private val _notifications = MutableStateFlow<List<LiquidNotification>>(emptyList())
        val notifications: StateFlow<List<LiquidNotification>> = _notifications.asStateFlow()
        private var companionListener: LiquidNotificationService? = null

        fun dismiss(key: String) {
            val listener = companionListener
            listener?.cancelNotification(key)
            _notifications.value = _notifications.value.filterNot { it.key == key }
        }

        fun clearAll() {
            val listener = companionListener
            listener?.cancelAllNotifications()
            _notifications.value = emptyList()
        }
    }
}
