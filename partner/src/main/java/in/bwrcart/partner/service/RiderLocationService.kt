package `in`.bwrcart.partner.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import `in`.bwrcart.partner.PartnerApplication
import `in`.bwrcart.partner.PartnerMainActivity
import `in`.bwrcart.partner.R
import `in`.bwrcart.partner.notifications.PartnerNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import `in`.bwrcart.core.model.ApiResult
import android.location.Location
import android.os.SystemClock

/**
 * Real Foreground GPS Tracking Service for BwrCart Delivery Partners.
 * Continuously streams genuine FusedLocationProviderClient coordinates to Supabase via `report_rider` RPC.
 * Stops cleanly when rider goes offline with no active delivery.
 */
class RiderLocationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    @Volatile private var latestLocation: Location? = null
    private var heartbeat: Job? = null
    private var dispatchJob: Job? = null


    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTrackingAndService()
            return START_NOT_STICKY
        }

        if (!(application as PartnerApplication).locationHelper.hasLocationPermission()) {
            stopTrackingAndService()
            return START_NOT_STICKY
        }
        val notification = buildTrackingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        running = true
        startRealLocationUpdates()
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startRealLocationUpdates() {
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            stopTrackingAndService()
            return
        }

        if (locationCallback != null) return

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L)
            .setMinUpdateIntervalMillis(6_000L)
            .setMinUpdateDistanceMeters(0f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                latestLocation = loc
            }
        }
        locationCallback = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        dispatchJob = serviceScope.launch {
            val app = application as? PartnerApplication ?: return@launch
            var ringingId: String? = null
            var ringUntil = 0L
            while (true) {
                val session = app.repository.sessionFlow.first()
                if (!session.isAuthenticated) break
                val result = app.repository.pendingOffers(session.userId)
                if (result is ApiResult.Success) {
                    val offers = result.data
                    val now = SystemClock.elapsedRealtime()
                    if (ringingId != null && (now >= ringUntil || offers.none { it.id == ringingId })) {
                        androidx.core.app.NotificationManagerCompat.from(this@RiderLocationService).cancel(ringingId.hashCode())
                        app.alertManager.stopAlertImmediately()
                        ringingId = null
                    }
                    val offer = offers.firstOrNull()
                    if (ringingId == null && offer != null) {
                        ringingId = offer.id
                        ringUntil = now + 30_000L
                        app.alertManager.startRepeatingAlert()
                        PartnerNotificationHelper.showDispatchNotification(this@RiderLocationService, offer.id, "New delivery request", "Open BwrCart Partner to accept or reject")
                    }
                }
                if (ringingId != null && SystemClock.elapsedRealtime() >= ringUntil) {
                    app.alertManager.stopAlertImmediately()
                    ringingId = null
                }
                delay(5_000L)
            }
            app.alertManager.stopAlertImmediately()
            stopSelf()
        }
        heartbeat = serviceScope.launch {
            val app = application as? PartnerApplication ?: return@launch
            while (true) {
                val loc = latestLocation
                if (loc != null && SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos < 60_000_000_000L) {
                    app.repository.reportRiderStatus(true, loc.latitude, loc.longitude)
                }
                delay(15_000L)
            }
        }
    }

    private fun stopTrackingAndService() {
        dispatchJob?.cancel()
        dispatchJob = null
        (application as? PartnerApplication)?.alertManager?.stopAlertImmediately()
        heartbeat?.cancel()
        heartbeat = null
        latestLocation = null
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildTrackingNotification(): Notification {
        PartnerNotificationHelper.ensureChannels(this)
        val openIntent = Intent(this, PartnerMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, PartnerNotificationHelper.CHANNEL_LOCATION_TRACKING)
            .setSmallIcon(R.drawable.ic_partner_notif)
            .setContentTitle("BwrCart Partner Online")
            .setContentText("Sharing live GPS location for Barua Sagar order dispatch")
            .setOngoing(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the user-started foreground service running when the UI task is dismissed.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        (application as? PartnerApplication)?.alertManager?.stopAlertImmediately()
        running = false
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile var running = false
            private set
        private const val NOTIFICATION_ID = 7001
        private const val ACTION_START = "in.bwrcart.partner.ACTION_START_GPS"
        private const val ACTION_STOP = "in.bwrcart.partner.ACTION_STOP_GPS"

        fun start(context: Context) {
            val intent = Intent(context, RiderLocationService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, RiderLocationService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
