package `in`.bwrcart.partner

import android.app.Application
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import `in`.bwrcart.core.config.BackendConfig
import `in`.bwrcart.core.geo.NetworkStatusMonitor
import `in`.bwrcart.core.geo.RealLocationHelper
import `in`.bwrcart.core.network.SupabaseGateway
import `in`.bwrcart.core.security.SecureSessionStorage
import `in`.bwrcart.partner.data.PartnerRepository
import `in`.bwrcart.partner.notifications.PartnerNotificationHelper
import `in`.bwrcart.partner.service.IncomingOrderAlertManager

class PartnerApplication : Application() {

    lateinit var sessionStorage: SecureSessionStorage
        private set

    lateinit var gateway: SupabaseGateway
        private set

    lateinit var repository: PartnerRepository
        private set

    lateinit var networkMonitor: NetworkStatusMonitor
        private set

    lateinit var locationHelper: RealLocationHelper
        private set

    lateinit var alertManager: IncomingOrderAlertManager
        private set

    override fun onCreate() {
        super.onCreate()
        PartnerNotificationHelper.ensureChannels(this)
        val config = BackendConfig(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
            routingApiUrl = BuildConfig.ROUTING_API_URL
        )
        sessionStorage = SecureSessionStorage(this, keyAliasSuffix = "partner")
        gateway = SupabaseGateway(config, sessionStorage)
        repository = PartnerRepository(gateway)
        networkMonitor = NetworkStatusMonitor(this)
        locationHelper = RealLocationHelper(this)
        alertManager = IncomingOrderAlertManager(this)

        // onNewToken only runs when Firebase rotates its token. Re-register on upgrades too.
        runCatching { FirebaseMessaging.getInstance().token }.getOrNull()?.addOnSuccessListener { token ->
            CoroutineScope(Dispatchers.IO).launch { gateway.registerPushToken(token) }
        }
    }
}
