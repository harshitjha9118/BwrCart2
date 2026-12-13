package `in`.bwrcart.core.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val client = OkHttpClient()

// Realtime only invalidates the current view. Always read through the RLS-protected
// API and offer RPC again, including after a reconnect or a competing claim.
@OptIn(ExperimentalCoroutinesApi::class)
fun SupabaseGateway.orderChanges(): Flow<Unit> = sessionStorage.sessionFlow
    .map { it.accessToken.takeIf { _ -> it.isAuthenticated && config.isConfigured } }
    .distinctUntilChanged()
    .flatMapLatest { token ->
        if (token == null) emptyFlow() else callbackFlow {
            val request = Request.Builder()
                .url("${config.cleanBaseUrl}/realtime/v1/websocket?apikey=${config.supabaseAnonKey}&vsn=1.0.0")
                .build()
            val socket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val changes = JSONObject().put("event", "*").put("schema", "public").put("table", "orders")
                    val options = JSONObject().put("postgres_changes", JSONArray().put(changes))
                    val payload = JSONObject().put("access_token", token).put("config", options)
                    webSocket.send(JSONObject().put("topic", "realtime:bwrcart-orders").put("event", "phx_join")
                        .put("ref", "1").put("payload", payload).toString())
                }
                override fun onMessage(webSocket: WebSocket, text: String) {
                    val message = runCatching { JSONObject(text) }.getOrNull() ?: return
                    when (message.optString("event")) {
                        "postgres_changes" -> trySend(Unit)
                        "phx_close", "phx_error" -> close(IOException("Order channel closed"))
                        "phx_reply" -> if (message.optJSONObject("payload")?.optString("status") == "error") {
                            close(IOException("Order subscription unavailable"))
                        }
                    }
                }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    close(IOException("Order connection interrupted"))
                }
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    close(IOException("Order connection closed"))
                }
            })
            val heartbeat = launch {
                var ref = 2L
                while (true) {
                    delay(25_000)
                    socket.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${ref++}"}""")
                }
            }
            awaitClose {
                heartbeat.cancel()
                socket.cancel()
            }
        }.retryWhen { _, attempt ->
            delay(2_000L shl attempt.coerceAtMost(5).toInt())
            true
        }
    }.conflate()
