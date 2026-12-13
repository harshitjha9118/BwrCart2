package `in`.bwrcart.core

import com.squareup.moshi.Moshi
import `in`.bwrcart.core.config.BackendConfig
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.*
import `in`.bwrcart.core.network.*
import `in`.bwrcart.core.security.SessionStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class GatewayTest {
    private class Storage : SessionStore {
        override val sessionFlow = MutableStateFlow(AuthSession())
        override val fcmTokenFlow = MutableStateFlow<String?>(null)
        override val darkModeFlow = MutableStateFlow(false)
        override suspend fun saveSession(session: AuthSession) { sessionFlow.value = session }
        override suspend fun clearSession() { sessionFlow.value = AuthSession() }
        override suspend fun saveFcmToken(token: String) { fcmTokenFlow.value = token }
        override suspend fun setDarkMode(enabled: Boolean) { darkModeFlow.value = enabled }
    }

    private val store = Storage()
    private val config = BackendConfig("https://example.invalid", "test")
    private val token = """{"access_token":"session","refresh_token":"refresh","user":{"id":"u1"}}"""

    // Exercise the production Retrofit and Moshi stack without sending credentials.
    private fun gateway(respond: (Request) -> Pair<Int, String>): SupabaseGateway {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val (code, body) = respond(request)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(code).message("test").body(body.toResponseBody("application/json".toMediaType())).build()
        }.build()
        return SupabaseGateway(config, store, client)
    }

    @Test fun allRolesCanRestoreNullNameProfiles() = runBlocking {
        for (role in UserRole.entries) {
            val gateway = gateway {
                if (it.url.encodedPath.endsWith("/token")) 200 to token
                else 200 to """[{"id":"u1","role":"${role.dbValue}","name":null,"phone":null}]"""
            }
            val result = gateway.signInWithRoleCheck("test@example.com", "password", role)
            assertTrue(result.toString(), result is ApiResult.Success)
            assertEquals(role, store.currentSession().role)
            assertTrue(gateway.verifyActiveSessionForRole(role) is ApiResult.Success)
        }
    }

    @Test fun roleAndActivationAreEnforced() = runBlocking {
        for (profile in listOf("""{"id":"u1","role":"customer"}""", """{"id":"u1","role":"admin","is_active":false}""")) {
            val gateway = gateway {
                when (it.url.encodedPath) {
                    "/auth/v1/token" -> 200 to token
                    "/rest/v1/profiles" -> 200 to "[$profile]"
                    else -> 204 to ""
                }
            }
            assertTrue(gateway.signInWithRoleCheck("test@example.com", "password", UserRole.ADMIN) is ApiResult.Error)
            assertFalse(store.currentSession().isAuthenticated)
        }
    }

    @Test fun concurrentExpiredCallsRotateTokensOnlyOnceAndKeepPublicCatalogAnonymous() = runBlocking {
        val count = AtomicInteger()
        store.saveSession(AuthSession("u1", UserRole.RIDER, accessToken = "old", refreshToken = "original"))
        val gateway = gateway {
            when {
                it.url.encodedPath == "/auth/v1/token" -> {
                    count.incrementAndGet()
                    200 to token
                }
                it.url.encodedPath == "/rest/v1/shops" && it.header("Authorization") == null ->
                    200 to """[{"id":17,"name":"Shop","pickup_lat":null,"pickup_lng":null}]"""
                it.header("Authorization") == "Bearer session" -> 200 to """[{"id":"u1","name":"Rider","role":"rider"}]"""
                else -> 401 to "{}"
            }
        }
        val catalog = gateway.publicCall { api, bearer -> api.getShops("test", bearer) }
        assertEquals("17", (catalog as ApiResult.Success).data.single().id)
        val results = List(4) { async { gateway.verifyActiveSessionForRole(UserRole.RIDER) } }.awaitAll()
        assertTrue(results.all { it is ApiResult.Success })
        assertEquals(1, count.get())
        assertEquals("refresh", store.currentSession().refreshToken)
    }

    @Test fun temporaryRefreshFailureKeepsSession() = runBlocking {
        store.saveSession(AuthSession("u1", UserRole.ADMIN, accessToken = "old", refreshToken = "original"))
        val gateway = gateway { if (it.url.encodedPath.endsWith("/token")) 503 to "{}" else 401 to "{}" }
        val result = gateway.verifyActiveSessionForRole(UserRole.ADMIN) as ApiResult.Error
        assertFalse(result.isAuthError)
        assertEquals("original", store.currentSession().refreshToken)
    }

    @Test fun revokedRefreshTokenRequiresSignIn() = runBlocking {
        store.saveSession(AuthSession("u1", UserRole.RIDER, accessToken = "old", refreshToken = "revoked"))
        val gateway = gateway {
            if (it.url.encodedPath.endsWith("/token")) 400 to """{"error_code":"refresh_token_not_found"}"""
            else 401 to "{}"
        }
        val result = gateway.verifyActiveSessionForRole(UserRole.RIDER) as ApiResult.Error
        assertTrue(result.isAuthError)
        assertFalse(store.currentSession().isAuthenticated)
    }

    @Test fun offlineSendsExplicitNullCoordinatesAndAcceptsNoContent() = runBlocking {
        store.saveSession(AuthSession("u1", UserRole.RIDER, accessToken = "token"))
        var requestBody = ""
        val gateway = gateway {
            requestBody = Buffer().apply { it.body!!.writeTo(this) }.readUtf8()
            204 to ""
        }
        val result = gateway.command { gateway.api!!.rpcReportRider("test", it, ReportRiderRpcRequest(false, null, null)) }
        assertTrue(result is ApiResult.Success)
        assertEquals("""{"p_online":false,"p_lat":null,"p_lng":null}""", requestBody)
    }

    @Test fun decodeOfferAndAssignedOrders() {
        val adapter = Moshi.Builder().build().adapter(OrderDto::class.java)
        val offer = adapter.fromJson("""{"id":44,"total":180.00,"rider_fee":25.00,"shops":["Shop"]}""")!!
        assertEquals("Shop", offer.shopName)
        assertFalse(offer.inProgress)
        assertFalse(offer.hasPickup)
        val assigned = adapter.fromJson("""{"id":44,"status":"assigned","rider_id":"u1","rider_accepted_at":null,"items":[{"id":12,"qty":2,"shop":"Shop","pickup":"Market"}]}""")!!
        assertTrue(assigned.needsResponse)
        assertFalse(assigned.inProgress)
        assertTrue(assigned.copy(riderAcceptedAt = "2026-01-01T00:00:00.000Z").inProgress)
        assertEquals("Market", assigned.shopAddress)
    }

    @Test fun postgresMicrosecondsDoNotExtendCancellationOrLocationFreshness() {
        assertEquals(123L, GeoUtils.parseIsoMillis("1970-01-01T00:00:00.123987+00:00"))
    }
}
