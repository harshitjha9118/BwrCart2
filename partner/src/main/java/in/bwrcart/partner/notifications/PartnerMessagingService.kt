package `in`.bwrcart.partner.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import `in`.bwrcart.partner.PartnerApplication
import `in`.bwrcart.partner.PartnerMainActivity
import `in`.bwrcart.partner.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object PartnerNotificationHelper {
    const val CHANNEL_DISPATCH = "bwrcart_partner_dispatch"
    const val CHANNEL_LOCATION_TRACKING = "bwrcart_partner_gps"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val dispatchChannel = NotificationChannel(
            CHANNEL_DISPATCH,
            "New Delivery Requests",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Loud alerts for incoming Barua Sagar delivery assignments"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 250, 400)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        val gpsChannel = NotificationChannel(
            CHANNEL_LOCATION_TRACKING,
            "Active Rider GPS Tracking",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent status while online for delivery dispatch"
        }

        nm.createNotificationChannel(dispatchChannel)
        nm.createNotificationChannel(gpsChannel)
    }

    fun showDispatchNotification(context: Context, orderId: String, title: String, body: String) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, PartnerMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("dispatch_order_id", orderId)
        }
        val pi = PendingIntent.getActivity(
            context,
            orderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_DISPATCH)
            .setSmallIcon(R.drawable.ic_partner_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        NotificationManagerCompat.from(context).notify(orderId.hashCode(), notification)
    }
}

class PartnerMessagingService : FirebaseMessagingService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = application as? PartnerApplication ?: return
        scope.launch {
            app.gateway.registerPushToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val orderId = message.data["order_id"] ?: Regex("#([0-9]+)").find(message.notification?.body.orEmpty())?.groupValues?.get(1) ?: return
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "New BwrCart Delivery Request"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Tap to view pickup details and accept in Barua Sagar."
        PartnerNotificationHelper.showDispatchNotification(applicationContext, orderId, title, body)
    }
}
