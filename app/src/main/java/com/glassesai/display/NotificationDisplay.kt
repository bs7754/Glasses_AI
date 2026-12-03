package com.glassesai.display

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/**
 * Gets replies onto the RayNeo iO without our own Bluetooth code: each reply is posted as a
 * phone notification, and RayNeo's app (notification forwarding on) shows it on the glasses.
 * Works for any glasses whose companion app forwards notifications.
 */
class NotificationDisplay(private val context: Context, private val enabled: () -> Boolean) : GlassesDisplay {
    private val nm = context.getSystemService(NotificationManager::class.java)
    private var lastId = 0

    init {
        val ch = NotificationChannel(CHANNEL, "Replies for your glasses", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Each assistant reply, so your glasses' app can show it"
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(ch)
    }

    override val name = "Glasses (via RayNeo notifications)"

    override fun status() = when {
        !enabled() -> "off (turn on in Settings)"
        !nm.areNotificationsEnabled() -> "allow notifications for Glasses AI"
        else -> "on: replies go to RayNeo's app as notifications"
    }

    override fun isReady() = enabled() && nm.areNotificationsEnabled()

    override fun showMessage(text: String) {
        if (lastId != 0) nm.cancel(lastId)
        lastId = (lastId % 1000) + 1 // new id each time so forwarders treat it as new
        val n = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Glasses AI")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        nm.notify(lastId, n)
    }

    override fun clear() {
        if (lastId != 0) nm.cancel(lastId)
    }

    companion object {
        private const val CHANNEL = "glasses_replies"
    }
}
