package `in`.bwrcart.admin

import android.app.Application
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import `in`.bwrcart.admin.data.AdminRepository
import `in`.bwrcart.admin.notifications.AdminNotificationHelper
import `in`.bwrcart.core.config.BackendConfig
import `in`.bwrcart.core.geo.NetworkStatusMonitor
import `in`.bwrcart.core.network.SupabaseGateway
import `in`.bwrcart.core.security.SecureSessionStorage

class AdminApplication : Application() {

    lateinit var sessionStorage: SecureSessionStorage
        private set

    lateinit var gateway: SupabaseGateway
        private set

    lateinit var repository: AdminRepository
        private set

    lateinit var networkMonitor: NetworkStatusMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        AdminNotificationHelper.ensureChannel(this)
        val config = BackendConfig(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
            routingApiUrl = BuildConfig.ROUTING_API_URL
        )
        sessionStorage = SecureSessionStorage(this, keyAliasSuffix = "admin")
        gateway = SupabaseGateway(config, sessionStorage)
        repository = AdminRepository(gateway)
        networkMonitor = NetworkStatusMonitor(this)

        // onNewToken only runs when Firebase rotates its token. Re-register on upgrades too.
        runCatching { FirebaseMessaging.getInstance().token }.getOrNull()?.addOnSuccessListener { token ->
            CoroutineScope(Dispatchers.IO).launch { gateway.registerPushToken(token) }
        }
    }
}
