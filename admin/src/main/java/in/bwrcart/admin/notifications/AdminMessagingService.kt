package `in`.bwrcart.admin.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import `in`.bwrcart.admin.AdminApplication
import `in`.bwrcart.admin.AdminMainActivity
import `in`.bwrcart.admin.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object AdminNotificationHelper {
    const val CHANNEL_ADMIN_ALERTS = "bwrcart_admin_alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_ADMIN_ALERTS,
            "Admin Operations Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "New customer orders, rider alerts, and COD settlement notifications"
            enableVibration(true)
        }
        nm.createNotificationChannel(ch)
    }

    fun showAdminAlert(context: Context, orderId: String, title: String, body: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val intent = Intent(context, AdminMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("admin_order_id", orderId)
        }
        val pi = PendingIntent.getActivity(
            context,
            orderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ADMIN_ALERTS)
            .setSmallIcon(R.drawable.ic_admin_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(context).notify(orderId.hashCode(), notif)
    }
}

class AdminMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = application as? AdminApplication ?: return
        scope.launch { app.gateway.registerPushToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val orderId = message.data["order_id"] ?: Regex("#([0-9]+)").find(message.notification?.body.orEmpty())?.groupValues?.get(1) ?: return
        val title = message.notification?.title ?: message.data["title"] ?: "New BwrCart Order"
        val body = message.notification?.body ?: message.data["body"] ?: "Tap to view live order dispatch in Barua Sagar."
        AdminNotificationHelper.showAdminAlert(applicationContext, orderId, title, body)
    }
}
