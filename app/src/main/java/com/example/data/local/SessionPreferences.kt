package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.NotificationPrefs
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bwrCartDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bwrcart_secure_prefs"
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_PREVIEW_SESSION = booleanPreferencesKey("is_preview_session")
        val ACTIVE_ADDRESS_ID = stringPreferencesKey("active_address_id")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val NOTIF_ORDERS = booleanPreferencesKey("notif_orders")
        val NOTIF_RIDER = booleanPreferencesKey("notif_rider")
        val NOTIF_STORE = booleanPreferencesKey("notif_store")
        val FAVORITE_STORE_IDS = stringPreferencesKey("favorite_store_ids")
    }

    val userSession: Flow<UserSession> = context.bwrCartDataStore.data.map { prefs ->
        UserSession(
            userId = prefs[Keys.USER_ID].orEmpty(),
            fullName = prefs[Keys.FULL_NAME].orEmpty(),
            email = prefs[Keys.EMAIL].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            isPreviewSession = prefs[Keys.IS_PREVIEW_SESSION] ?: true
        )
    }

    val activeAddressId: Flow<String?> = context.bwrCartDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_ADDRESS_ID]
    }

    val notificationPrefs: Flow<NotificationPrefs> = context.bwrCartDataStore.data.map { prefs ->
        NotificationPrefs(
            orderUpdatesEnabled = prefs[Keys.NOTIF_ORDERS] ?: true,
            riderArrivalAlertsEnabled = prefs[Keys.NOTIF_RIDER] ?: true,
            storeAnnouncementsEnabled = prefs[Keys.NOTIF_STORE] ?: false
        )
    }

    val favoriteStoreIds: Flow<Set<String>> = context.bwrCartDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_STORE_IDS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    val fcmToken: Flow<String?> = context.bwrCartDataStore.data.map { prefs ->
        prefs[Keys.FCM_TOKEN]
    }

    suspend fun saveSession(session: UserSession) {
        context.bwrCartDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.FULL_NAME] = session.fullName
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.PHONE] = session.phone
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.IS_LOGGED_IN] = session.isLoggedIn
            prefs[Keys.IS_PREVIEW_SESSION] = session.isPreviewSession
        }
    }

    suspend fun updateProfile(fullName: String, phone: String) {
        context.bwrCartDataStore.edit { prefs ->
            prefs[Keys.FULL_NAME] = fullName.trim()
            prefs[Keys.PHONE] = phone.trim()
        }
    }

    suspend fun clearSession() {
        context.bwrCartDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs[Keys.IS_LOGGED_IN] = false
        }
    }

    suspend fun setActiveAddressId(addressId: String) {
        context.bwrCartDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ADDRESS_ID] = addressId
        }
    }

    suspend fun saveNotificationPrefs(newPrefs: NotificationPrefs) {
        context.bwrCartDataStore.edit { prefs ->
            prefs[Keys.NOTIF_ORDERS] = newPrefs.orderUpdatesEnabled
            prefs[Keys.NOTIF_RIDER] = newPrefs.riderArrivalAlertsEnabled
            prefs[Keys.NOTIF_STORE] = newPrefs.storeAnnouncementsEnabled
        }
    }

    suspend fun saveFcmToken(token: String) {
        context.bwrCartDataStore.edit { prefs ->
            prefs[Keys.FCM_TOKEN] = token
        }
    }

    suspend fun toggleFavoriteStore(storeId: String) {
        context.bwrCartDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_STORE_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (!current.add(storeId)) {
                current.remove(storeId)
            }
            prefs[Keys.FAVORITE_STORE_IDS] = current.joinToString(",")
        }
    }
}
