package com.example

import android.app.Application
import com.example.data.local.BwrCartDatabase
import com.example.data.local.SessionPreferences
import com.example.data.remote.SupabaseClientFactory
import com.example.data.repository.BwrCartRepository
import com.example.notifications.NotificationHelper
import com.example.util.LocationHelper
import com.example.util.NetworkMonitor

class BwrCartApplication : Application() {

    lateinit var repository: BwrCartRepository
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    lateinit var locationHelper: LocationHelper
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannelsCreated(this)

        val database = BwrCartDatabase.getInstance(this)
        val preferences = SessionPreferences(this)
        val supabaseApi = SupabaseClientFactory.createIfConfigured()

        repository = BwrCartRepository(
            appContext = applicationContext,
            cartDao = database.cartDao(),
            addressDao = database.addressDao(),
            orderDao = database.orderDao(),
            sessionPreferences = preferences,
            supabaseApi = supabaseApi
        )
        networkMonitor = NetworkMonitor(this)
        locationHelper = LocationHelper(this)
    }
}
