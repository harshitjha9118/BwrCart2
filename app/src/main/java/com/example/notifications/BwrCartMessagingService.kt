package com.example.notifications

import com.example.BwrCartApplication
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging (FCM) integration strictly for push & background order notifications.
 * Auth, Database, Storage, and Orders remain on Supabase.
 */
class BwrCartMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = application as? BwrCartApplication ?: return
        serviceScope.launch {
            app.repository.registerFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val orderId = message.data["order_id"] ?: "order_${System.currentTimeMillis()}"
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "BwrCart Order Update"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Your Barua Sagar delivery status has been updated."

        NotificationHelper.showOrderStatusNotification(
            context = applicationContext,
            orderId = orderId,
            title = title,
            body = body
        )
    }
}
