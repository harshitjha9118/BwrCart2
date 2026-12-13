package com.example

import android.app.Application
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.data.local.BwrCartDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.BwrCartRepository
import com.example.notifications.NotificationHelper
import `in`.bwrcart.core.config.BackendConfig
import `in`.bwrcart.core.geo.NetworkStatusMonitor
import `in`.bwrcart.core.geo.RealLocationHelper
import `in`.bwrcart.core.network.SupabaseGateway
import `in`.bwrcart.core.security.SecureSessionStorage

class BwrCartApplication : Application() {

    lateinit var repository: BwrCartRepository
        private set

    lateinit var networkMonitor: NetworkStatusMonitor
        private set

    lateinit var locationHelper: RealLocationHelper
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannelsCreated(this)

        val database = BwrCartDatabase.getInstance(this)
        val preferences = SessionPreferences(this)
        val secureSession = SecureSessionStorage(this, keyAliasSuffix = "customer")
        val backendConfig = BackendConfig(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
            routingApiUrl = BuildConfig.ROUTING_API_URL
        )
        val gateway = SupabaseGateway(backendConfig, secureSession)

        repository = BwrCartRepository(
            appContext = applicationContext,
            cartDao = database.cartDao(),
            addressDao = database.addressDao(),
            sessionPreferences = preferences,
            gateway = gateway
        )
        networkMonitor = NetworkStatusMonitor(this)
        locationHelper = RealLocationHelper(this)

        // onNewToken only runs when Firebase rotates its token. Re-register on upgrades too.
        runCatching { FirebaseMessaging.getInstance().token }.getOrNull()?.addOnSuccessListener { token ->
            CoroutineScope(Dispatchers.IO).launch { gateway.registerPushToken(token) }
        }
    }
}
