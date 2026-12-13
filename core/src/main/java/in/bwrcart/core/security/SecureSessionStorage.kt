package `in`.bwrcart.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.ecosystemAuthDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bwrcart_encrypted_session_v1"
)

interface SessionStore {
    val sessionFlow: Flow<AuthSession>
    val fcmTokenFlow: Flow<String?>
    val darkModeFlow: Flow<Boolean>
    suspend fun currentSession(): AuthSession = sessionFlow.first()
    suspend fun saveSession(session: AuthSession)
    suspend fun clearSession()
    suspend fun saveFcmToken(token: String)
    suspend fun setDarkMode(enabled: Boolean)
}

/**
 * Encrypts sensitive JWT access & refresh tokens using Android Keystore AES-256-GCM
 * before persisting in Jetpack DataStore Preferences.
 */
class SecureSessionStorage(private val context: Context, keyAliasSuffix: String) : SessionStore {

    private val keyAlias = "bwrcart_aes_key_$keyAliasSuffix"

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val ROLE = stringPreferencesKey("role")
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val AVATAR_URL = stringPreferencesKey("avatar_url")
        val VEHICLE_INFO = stringPreferencesKey("vehicle_info")
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val ACCESS_TOKEN_ENC = stringPreferencesKey("access_token_enc")
        val REFRESH_TOKEN_ENC = stringPreferencesKey("refresh_token_enc")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    override val sessionFlow: Flow<AuthSession> = context.ecosystemAuthDataStore.data.map { prefs ->
        AuthSession(
            userId = prefs[Keys.USER_ID].orEmpty(),
            role = UserRole.fromDb(prefs[Keys.ROLE]),
            fullName = prefs[Keys.FULL_NAME].orEmpty(),
            email = prefs[Keys.EMAIL].orEmpty(),
            phone = prefs[Keys.PHONE].orEmpty(),
            avatarUrl = prefs[Keys.AVATAR_URL],
            vehicleInfo = prefs[Keys.VEHICLE_INFO].orEmpty(),
            isActive = prefs[Keys.IS_ACTIVE] ?: true,
            accessToken = decrypt(prefs[Keys.ACCESS_TOKEN_ENC].orEmpty()),
            refreshToken = decrypt(prefs[Keys.REFRESH_TOKEN_ENC].orEmpty())
        )
    }

    override val darkModeFlow: Flow<Boolean> = context.ecosystemAuthDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val soundEnabledFlow: Flow<Boolean> = context.ecosystemAuthDataStore.data.map { prefs ->
        prefs[Keys.SOUND_ENABLED] ?: true
    }

    override val fcmTokenFlow: Flow<String?> = context.ecosystemAuthDataStore.data.map { prefs ->
        prefs[Keys.FCM_TOKEN]
    }

    override suspend fun currentSession(): AuthSession = sessionFlow.first()

    override suspend fun saveSession(session: AuthSession) {
        context.ecosystemAuthDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.ROLE] = session.role?.dbValue.orEmpty()
            prefs[Keys.FULL_NAME] = session.fullName
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.PHONE] = session.phone
            if (session.avatarUrl != null) {
                prefs[Keys.AVATAR_URL] = session.avatarUrl
            } else {
                prefs.remove(Keys.AVATAR_URL)
            }
            prefs[Keys.VEHICLE_INFO] = session.vehicleInfo
            prefs[Keys.IS_ACTIVE] = session.isActive
            prefs[Keys.ACCESS_TOKEN_ENC] = encrypt(session.accessToken)
            prefs[Keys.REFRESH_TOKEN_ENC] = encrypt(session.refreshToken)
        }
    }

    override suspend fun clearSession() {
        context.ecosystemAuthDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.ROLE)
            prefs.remove(Keys.FULL_NAME)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.PHONE)
            prefs.remove(Keys.AVATAR_URL)
            prefs.remove(Keys.VEHICLE_INFO)
            prefs.remove(Keys.IS_ACTIVE)
            prefs.remove(Keys.ACCESS_TOKEN_ENC)
            prefs.remove(Keys.REFRESH_TOKEN_ENC)
        }
    }

    override suspend fun saveFcmToken(token: String) {
        context.ecosystemAuthDataStore.edit { it[Keys.FCM_TOKEN] = token }
    }

    suspend fun clearFcmToken() {
        context.ecosystemAuthDataStore.edit { it.remove(Keys.FCM_TOKEN) }
    }

    override suspend fun setDarkMode(enabled: Boolean) {
        context.ecosystemAuthDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.ecosystemAuthDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    @Synchronized
    private fun getOrCreateKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(keyAlias, null) as? SecretKey) ?: run {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            generator.init(spec)
            generator.generateKey()
        }
    }.getOrNull()

    private fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        val key = checkNotNull(getOrCreateKey()) { "Android Keystore unavailable" }
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrThrow()
    }

    private fun decrypt(encoded: String): String {
        if (encoded.isEmpty()) return ""
        val key = getOrCreateKey() ?: return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= 12) return ""
            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }
}
