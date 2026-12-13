package `in`.bwrcart.core.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import `in`.bwrcart.core.config.BackendConfig
import `in`.bwrcart.core.model.ApiResult
import `in`.bwrcart.core.model.AuthSession
import `in`.bwrcart.core.model.UserRole
import `in`.bwrcart.core.security.SessionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Centralized, secure Supabase client shared by BwrCart Customer, Partner, and Admin apps.
 * Handles:
 * - Automatic JWT refresh on 401
 * - Strict server-side role & is_active profile verification
 * - Never fabricates fake success responses on network/server failure
 */
class SupabaseGateway(
    val config: BackendConfig,
    val sessionStorage: SessionStore,
    http: OkHttpClient = OkHttpClient()
) {
    private val refreshMutex = Mutex()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val api: SupabaseEcosystemApi? = if (config.cleanBaseUrl.startsWith("https://")) {
        val okHttp = http.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("${config.cleanBaseUrl}/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi).withNullSerialization())
            .build()
            .create(SupabaseEcosystemApi::class.java)
    } else {
        null
    }

    fun ensureConfiguredError(): ApiResult.Error? {
        if (!config.isConfigured || api == null) {
            return ApiResult.Error(
                message = "Supabase public client key (SUPABASE_ANON_KEY) is not configured yet. Configure it in Secrets and rebuild."
            )
        }
        return null
    }

    suspend fun signInWithRoleCheck(
        email: String,
        password: String,
        requiredRole: UserRole
    ): ApiResult<AuthSession> {
        ensureConfiguredError()?.let { return it }
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return ApiResult.Error("Enter a valid email address.")
        }
        if (password.isEmpty()) {
            return ApiResult.Error("Enter your password.")
        }

        val service = api ?: return ApiResult.Error("Backend client unavailable.")
        return runCatching {
            val authResp = service.signInWithPassword(
                apiKey = config.supabaseAnonKey,
                body = AuthPasswordRequest(cleanEmail, password)
            )
            if (!authResp.isSuccessful) {
                return@runCatching ApiResult.Error(
                    parseError(authResp, "Invalid email or password."),
                    code = authResp.code(),
                    isAuthError = true
                )
            }
            val tokenBody = authResp.body()
            val accessToken = tokenBody?.accessToken.orEmpty()
            val refreshToken = tokenBody?.refreshToken.orEmpty()
            val userId = tokenBody?.user?.id.orEmpty()
            if (accessToken.isBlank() || userId.isBlank()) {
                return@runCatching ApiResult.Error("Server did not return a valid session.")
            }

            // Server-side role and active status verification from public.profiles
            val profileResp = service.getProfiles(
                apiKey = config.supabaseAnonKey,
                bearer = "Bearer $accessToken",
                idFilter = "eq.$userId"
            )
            val profile = profileResp.body()?.firstOrNull()
            if (!profileResp.isSuccessful || profile == null || profile.id != userId) {
                return@runCatching ApiResult.Error(
                    "Unable to verify account role from server. Contact support.",
                    isAuthError = true
                )
            }

            val actualRole = UserRole.fromDb(profile.role)
            if (actualRole != requiredRole) {
                runCatching { service.signOut(config.supabaseAnonKey, "Bearer $accessToken") }
                return@runCatching ApiResult.Error(
                    "Access denied: this app requires a ${requiredRole.dbValue} account.",
                    code = 403,
                    isAuthError = true
                )
            }

            if (!profile.isActive) {
                runCatching { service.signOut(config.supabaseAnonKey, "Bearer $accessToken") }
                return@runCatching ApiResult.Error(
                    "Your account has been deactivated by BwrCart Admin.",
                    code = 403,
                    isAuthError = true
                )
            }

            val session = AuthSession(
                userId = userId,
                role = actualRole,
                fullName = profile.fullName,
                email = profile.email ?: cleanEmail,
                phone = profile.phone.orEmpty(),
                avatarUrl = profile.avatarUrl,
                vehicleInfo = profile.vehicleInfo.orEmpty(),
                isActive = true,
                accessToken = accessToken,
                refreshToken = refreshToken
            )
            persistLogin(session)
            ApiResult.Success(session)
        }.getOrElse {
            if (it is kotlinx.coroutines.CancellationException) throw it
            ApiResult.Error(when (it) {
                is com.squareup.moshi.JsonDataException -> "Account response format mismatch. Contact BwrCart support."
                is java.io.IOException -> "Unable to connect to BwrCart server. Check connection and retry."
                else -> "Sign-in failed during account verification or session storage (${it.javaClass.simpleName})."
            })
        }
    }

    private suspend fun persistLogin(session: AuthSession) {
        refreshMutex.withLock { sessionStorage.saveSession(session) }
        // Optional push setup must never block login or change its outcome.
        pushScope.launch { registerStoredPushTokenIfAvailable(session) }
    }

    private val pushScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    suspend fun signUpCustomer(
        fullName: String,
        phone: String,
        email: String,
        password: String
    ): ApiResult<AuthSession> {
        ensureConfiguredError()?.let { return it }
        val cleanName = fullName.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return ApiResult.Error("Enter your full name.")
        if (cleanPhone.length != 10) return ApiResult.Error("Enter a valid 10-digit mobile number.")
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) return ApiResult.Error("Enter a valid email address.")
        if (password.length < 6) return ApiResult.Error("Password must be at least 6 characters.")

        val service = api ?: return ApiResult.Error("Backend client unavailable.")
        return runCatching {
            val resp = service.signUp(
                apiKey = config.supabaseAnonKey,
                body = AuthSignUpRequest(
                    email = cleanEmail,
                    password = password,
                    data = mapOf("name" to cleanName, "full_name" to cleanName, "phone" to cleanPhone, "role" to "customer")
                )
            )
            if (!resp.isSuccessful) {
                return@runCatching ApiResult.Error(parseError(resp, "Registration failed."), resp.code())
            }
            val body = resp.body()
            val accessToken = body?.accessToken.orEmpty()
            val userId = body?.user?.id.orEmpty()
            if (accessToken.isBlank() || userId.isBlank()) {
                return@runCatching ApiResult.Error(
                    "Account created! Please verify your email address before signing in."
                )
            }
            val session = AuthSession(
                userId = userId,
                role = UserRole.CUSTOMER,
                fullName = cleanName,
                email = cleanEmail,
                phone = cleanPhone,
                isActive = true,
                accessToken = accessToken,
                refreshToken = body?.refreshToken.orEmpty()
            )
            persistLogin(session)
            ApiResult.Success(session)
        }.getOrElse {
            if (it is CancellationException) throw it
            if (it is com.squareup.moshi.JsonDataException) return ApiResult.Error("Unexpected server response. Please refresh.")
            ApiResult.Error("Network error while creating account.")
        }
    }

    suspend fun recoverPassword(email: String): ApiResult<String> {
        ensureConfiguredError()?.let { return it }
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return ApiResult.Error("Enter a valid registered email.")
        }
        val service = api ?: return ApiResult.Error("Backend client unavailable.")
        return runCatching {
            val resp = service.recoverPassword(config.supabaseAnonKey, AuthRecoverRequest(cleanEmail))
            if (resp.isSuccessful) {
                ApiResult.Success("Password reset email sent to $cleanEmail")
            } else {
                ApiResult.Error(parseError(resp, "Could not send password reset email."), resp.code())
            }
        }.getOrElse {
            if (it is CancellationException) throw it
            if (it is com.squareup.moshi.JsonDataException) return ApiResult.Error("Unexpected server response. Please refresh.")
            ApiResult.Error("Network error while requesting password reset.")
        }
    }

    suspend fun verifyActiveSessionForRole(requiredRole: UserRole): ApiResult<AuthSession> {
        ensureConfiguredError()?.let { return it }
        val current = sessionStorage.currentSession()
        if (!current.isAuthenticated) {
            return ApiResult.Error("Not signed in.", isAuthError = true)
        }
        return authorizedCall { bearer ->
            val service = api!!
            service.getProfiles(
                apiKey = config.supabaseAnonKey,
                bearer = bearer,
                idFilter = "eq.${current.userId}"
            )
        }.let { result ->
            when (result) {
                is ApiResult.Success -> {
                    val profile = result.data.firstOrNull()
                    if (profile == null || profile.id != current.userId || UserRole.fromDb(profile.role) != requiredRole || !profile.isActive) {
                        signOutAndCleanup()
                        ApiResult.Error(
                            "Your session is no longer authorized or your account was deactivated.",
                            code = 403,
                            isAuthError = true
                        )
                    } else {
                        val refreshed = updateProfile(current.userId, profile, current.email)
                            ?: return ApiResult.Error("Session changed.", isAuthError = true)
                        ApiResult.Success(refreshed)
                    }
                }
                is ApiResult.Error -> result
            }
        }
    }

    suspend fun updateProfile(userId: String, profile: `in`.bwrcart.core.model.ProfileDto, email: String): AuthSession? =
        refreshMutex.withLock {
            val latest = sessionStorage.currentSession()
            if (latest.userId != userId || !latest.isAuthenticated) return@withLock null
            latest.copy(
                fullName = profile.fullName, phone = profile.phone.orEmpty(),
                email = profile.email ?: email, avatarUrl = profile.avatarUrl, vehicleInfo = profile.vehicleInfo.orEmpty()
            ).also { sessionStorage.saveSession(it) }
        }

    suspend fun signOutAndCleanup() = refreshMutex.withLock {
        val current = sessionStorage.currentSession()
        val fcmToken = sessionStorage.fcmTokenFlow.first()
        val service = api
        if (service != null && config.isConfigured && current.accessToken.isNotBlank()) {
            if (!fcmToken.isNullOrBlank()) {
                runCatching {
                    service.rpcUnregisterPushToken(
                        apiKey = config.supabaseAnonKey,
                        bearer = "Bearer ${current.accessToken}",
                        payload = PushTokenRpcRequest(fcmToken)
                    )
                }
            }
            runCatching {
                service.signOut(config.supabaseAnonKey, "Bearer ${current.accessToken}")
            }
        }
        sessionStorage.clearSession()
    }

    suspend fun registerPushToken(token: String) {
        sessionStorage.saveFcmToken(token)
        val session = sessionStorage.currentSession()
        if (session.isAuthenticated) {
            registerStoredPushTokenIfAvailable(session, token)
        }
    }

    private suspend fun registerStoredPushTokenIfAvailable(session: AuthSession, overrideToken: String? = null) {
        val token = overrideToken ?: sessionStorage.fcmTokenFlow.first() ?: return
        if (!session.isAuthenticated) return
        val service = api ?: return
        if (!config.isConfigured || session.accessToken.isBlank()) return
        command { bearer ->
            service.rpcRegisterPushToken(
                apiKey = config.supabaseAnonKey,
                bearer = bearer,
                payload = PushTokenRpcRequest(token)
            )
        }
    }

    suspend fun uploadImageBytes(
        bucket: String,
        objectPath: String,
        bytes: ByteArray,
        mimeType: String = "image/jpeg"
    ): ApiResult<String> {
        ensureConfiguredError()?.let { return it }
        val result = authorizedCall { bearer ->
            api!!.uploadStorageObject(
                apiKey = config.supabaseAnonKey,
                bearer = bearer,
                contentType = mimeType,
                bucket = bucket,
                objectPath = objectPath,
                fileBody = bytes.toRequestBody(mimeType.toMediaType())
            )
        }
        return when (result) {
            is ApiResult.Success -> {
                val url = config.storagePublicUrl(bucket, objectPath)
                    ?: return ApiResult.Error("Unable to construct uploaded image URL.")
                ApiResult.Success(url)
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun <T> publicCall(block: suspend (SupabaseEcosystemApi, String?) -> Response<T>): ApiResult<T> {
        ensureConfiguredError()?.let { return it }
        val service = api ?: return ApiResult.Error("Backend unavailable.")
        // Public catalog and boundary requests must also work while a JWT is expired.
        val bearer: String? = null
        return runCatching {
            val resp = block(service, bearer)
            if (resp.isSuccessful) {
                val body = resp.body()
                if (body != null) ApiResult.Success(body)
                else ApiResult.Error("Empty response from server.", resp.code())
            } else {
                ApiResult.Error(parseError(resp, "Server request failed (${resp.code()})."), resp.code())
            }
        }.getOrElse {
            if (it is CancellationException) throw it
            if (it is com.squareup.moshi.JsonDataException) return ApiResult.Error("Unexpected server response. Please refresh.")
            ApiResult.Error("Network error. Please verify your internet connection.")
        }
    }

    // PostgREST returns 204 for void functions. Some deployments return a boolean.
    suspend fun command(block: suspend (String) -> Response<ResponseBody>): ApiResult<Unit> =
        authorizedCall { bearer ->
            val response = block(bearer)
            if (!response.isSuccessful) {
                Response.error<Unit>(response.code(), response.errorBody()!!)
            } else {
                val ack = response.body()?.use { it.string().trim() }
                if (ack == "false") Response.error<Unit>(409, "Rejected".toResponseBody())
                else Response.success(Unit)
            }
        }

    suspend fun <T> authorizedCall(block: suspend (String) -> Response<T>): ApiResult<T> {
        ensureConfiguredError()?.let { return it }
        val session = sessionStorage.currentSession()
        if (session.accessToken.isBlank()) {
            return ApiResult.Error("Please sign in to continue.", code = 401, isAuthError = true)
        }
        return runCatching {
            var resp = block("Bearer ${session.accessToken}")
            if (resp.code() == 401 && session.refreshToken.isNotBlank()) {
                resp.errorBody()?.close()
                val newToken = refreshAccessTokenLocked(session)
                if (newToken.isNullOrBlank()) {
                    // The original 401 only tells us the access token expired. An outage
                    // during refresh should offer retry as long as the session survives.
                    val latest = sessionStorage.currentSession()
                    return@runCatching if (latest.userId == session.userId && latest.isAuthenticated) {
                        ApiResult.Error("Couldn’t refresh your session. Check your connection and retry.")
                    } else {
                        ApiResult.Error("Please sign in again.", code = 401, isAuthError = true)
                    }
                }
                resp = block("Bearer $newToken")
            }
            if (resp.isSuccessful) {
                val body = resp.body()
                if (body != null) ApiResult.Success(body)
                else ApiResult.Error("Empty response from server.", resp.code())
            } else {
                val isAuth = resp.code() == 401 || resp.code() == 403
                ApiResult.Error(
                    message = parseError(resp, "Request rejected (${resp.code()})."),
                    code = resp.code(),
                    isAuthError = isAuth
                )
            }
        }.getOrElse {
            if (it is CancellationException) throw it
            if (it is com.squareup.moshi.JsonDataException) return ApiResult.Error("Unexpected server response. Please refresh.")
            ApiResult.Error("Network error while communicating with BwrCart backend.")
        }
    }

    private suspend fun refreshAccessTokenLocked(current: AuthSession): String? = refreshMutex.withLock {
        val latest = sessionStorage.currentSession()
        if (latest.userId != current.userId || !latest.isAuthenticated) return null
        if (latest.accessToken != current.accessToken) {
            return latest.accessToken
        }
        val service = api ?: return null
        val resp = service.refreshSession(
            apiKey = config.supabaseAnonKey,
            body = AuthRefreshRequest(latest.refreshToken)
        )
        if (!resp.isSuccessful) {
            val reason = resp.errorBody()?.string().orEmpty()
            if (resp.code() in setOf(400, 401) && listOf("refresh_token_not_found", "refresh_token_already_used",
                    "session_not_found", "session_expired", "user_banned", "invalid_grant", "Invalid Refresh Token")
                    .any { reason.contains(it, ignoreCase = true) }) {
                sessionStorage.clearSession()
            }
            return null
        }
        val body = resp.body() ?: return null
        val newAccess = body.accessToken.orEmpty()
        val newRefresh = body.refreshToken.orEmpty().ifBlank { latest.refreshToken }
        if (newAccess.isBlank()) return null
        sessionStorage.saveSession(latest.copy(accessToken = newAccess, refreshToken = newRefresh))
        newAccess
    }

    private fun <T> parseError(response: Response<T>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
        if (raw.isBlank()) return fallback
        val msgMatch = Regex("\"(?:message|error_description|error|msg)\"\\s*:\\s*\"([^\"]+)\"").find(raw)
        return msgMatch?.groupValues?.getOrNull(1)?.take(180) ?: fallback
    }
}
