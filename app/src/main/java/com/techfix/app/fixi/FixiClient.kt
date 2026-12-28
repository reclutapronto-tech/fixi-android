package com.techfix.app.fixi

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.concurrent.TimeUnit
import java.io.IOException
import java.net.SocketTimeoutException

private val API_JSON = Json { ignoreUnknownKeys = true; explicitNulls = false }

/** HTTP/session stack for the verified Fixi API. Only the rotating refresh cookie is persisted. */
class FixiSessionStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "fixi_session",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )
    @Volatile var accessToken: String? = null
    @Volatile var refreshTemporarilyUnavailable: Boolean = false
    fun clear() { accessToken = null; refreshTemporarilyUnavailable = false; prefs.edit().remove(COOKIE_KEY).apply() }
    fun refreshCookie(): String? = prefs.getString(COOKIE_KEY, null)
    fun saveRefreshCookie(cookie: String?) { prefs.edit().apply { if (cookie == null) remove(COOKIE_KEY) else putString(COOKIE_KEY, cookie) }.apply() }
    fun pendingReception(): PendingReception? = prefs.getString(PENDING_RECEPTION_KEY, null)?.let {
        runCatching { API_JSON.decodeFromString<PendingReception>(it) }.getOrNull()
    }
    fun savePendingReception(value: PendingReception) {
        prefs.edit().putString(PENDING_RECEPTION_KEY, API_JSON.encodeToString(value)).apply()
    }
    fun clearPendingReception() { prefs.edit().remove(PENDING_RECEPTION_KEY).apply() }
    fun pendingOrderPayment(): PendingOrderPayment? = prefs.getString(PENDING_PAYMENT_KEY, null)?.let {
        runCatching { API_JSON.decodeFromString<PendingOrderPayment>(it) }.getOrNull()
    }
    fun savePendingOrderPayment(value: PendingOrderPayment) {
        prefs.edit().putString(PENDING_PAYMENT_KEY, API_JSON.encodeToString(value)).apply()
    }
    fun clearPendingOrderPayment() { prefs.edit().remove(PENDING_PAYMENT_KEY).apply() }
    fun pendingPurchaseReceipt(): PendingPurchaseReceipt? = prefs.getString(PENDING_PURCHASE_RECEIPT_KEY, null)?.let {
        runCatching { API_JSON.decodeFromString<PendingPurchaseReceipt>(it) }.getOrNull()
    }
    fun savePendingPurchaseReceipt(value: PendingPurchaseReceipt) {
        prefs.edit().putString(PENDING_PURCHASE_RECEIPT_KEY, API_JSON.encodeToString(value)).apply()
    }
    fun clearPendingPurchaseReceipt() { prefs.edit().remove(PENDING_PURCHASE_RECEIPT_KEY).apply() }
    fun pendingCashOperation(): PendingCashOperation? = prefs.getString(PENDING_CASH_OPERATION_KEY, null)?.let {
        runCatching { API_JSON.decodeFromString<PendingCashOperation>(it) }.getOrNull()
    }
    fun savePendingCashOperation(value: PendingCashOperation) {
        prefs.edit().putString(PENDING_CASH_OPERATION_KEY, API_JSON.encodeToString(value)).apply()
    }
    fun clearPendingCashOperation() { prefs.edit().remove(PENDING_CASH_OPERATION_KEY).apply() }
    fun pendingInventoryAdjustment(): PendingInventoryAdjustment? = prefs.getString(PENDING_INVENTORY_ADJUSTMENT_KEY, null)?.let {
        runCatching { API_JSON.decodeFromString<PendingInventoryAdjustment>(it) }.getOrNull()
    }
    fun savePendingInventoryAdjustment(value: PendingInventoryAdjustment) {
        prefs.edit().putString(PENDING_INVENTORY_ADJUSTMENT_KEY, API_JSON.encodeToString(value)).apply()
    }
    fun clearPendingInventoryAdjustment() { prefs.edit().remove(PENDING_INVENTORY_ADJUSTMENT_KEY).apply() }
    fun pendingPosSale(): PendingPosSale? = prefs.getString(PENDING_POS_SALE_KEY, null)?.let {
        runCatching { API_JSON.decodeFromString<PendingPosSale>(it) }.getOrNull()
    }
    fun savePendingPosSale(value: PendingPosSale) {
        prefs.edit().putString(PENDING_POS_SALE_KEY, API_JSON.encodeToString(value)).apply()
    }
    fun clearPendingPosSale() { prefs.edit().remove(PENDING_POS_SALE_KEY).apply() }

    fun pendingParityOperation(): Pair<String, String>? {
        val fingerprint = prefs.getString(PENDING_PARITY_FINGERPRINT_KEY, null) ?: return null
        val key = prefs.getString(PENDING_PARITY_IDEMPOTENCY_KEY, null) ?: return null
        val startedAt = prefs.getLong(PENDING_PARITY_STARTED_AT_KEY, 0L)
        // The backend replays a key for 24 h. Older than that, a retry is a new
        // operation and must not reuse the expired key.
        if (startedAt > 0L && System.currentTimeMillis() - startedAt >= PARITY_IDEMPOTENCY_WINDOW_MILLIS) return null
        return fingerprint to key
    }

    fun savePendingParityOperation(fingerprint: String, key: String) {
        prefs.edit()
            .putString(PENDING_PARITY_FINGERPRINT_KEY, fingerprint)
            .putString(PENDING_PARITY_IDEMPOTENCY_KEY, key)
            .putLong(PENDING_PARITY_STARTED_AT_KEY, System.currentTimeMillis())
            .apply()
    }

    /** Clears only when [fingerprint] is the stored one, so a later success never erases an older uncertain operation. */
    fun clearPendingParityOperation(fingerprint: String? = null) {
        if (fingerprint != null && prefs.getString(PENDING_PARITY_FINGERPRINT_KEY, null) != fingerprint) return
        prefs.edit()
            .remove(PENDING_PARITY_FINGERPRINT_KEY)
            .remove(PENDING_PARITY_IDEMPOTENCY_KEY)
            .remove(PENDING_PARITY_STARTED_AT_KEY)
            .apply()
    }

    companion object {
        const val COOKIE_KEY = "rs_refresh"
        private const val PENDING_RECEPTION_KEY = "pending_reception"
        private const val PENDING_PAYMENT_KEY = "pending_order_payment"
        private const val PENDING_PURCHASE_RECEIPT_KEY = "pending_purchase_receipt"
        private const val PENDING_CASH_OPERATION_KEY = "pending_cash_operation"
        private const val PENDING_INVENTORY_ADJUSTMENT_KEY = "pending_inventory_adjustment"
        private const val PENDING_POS_SALE_KEY = "pending_pos_sale"
        private const val PENDING_PARITY_FINGERPRINT_KEY = "pending_parity_fingerprint"
        private const val PENDING_PARITY_IDEMPOTENCY_KEY = "pending_parity_idempotency"
        private const val PENDING_PARITY_STARTED_AT_KEY = "pending_parity_started_at"
        private const val PARITY_IDEMPOTENCY_WINDOW_MILLIS = 24L * 60L * 60L * 1000L
    }
}

private class SecureRefreshCookieJar(private val store: FixiSessionStore, private val apiBase: HttpUrl) : CookieJar {
    @Volatile private var cookie: Cookie? = null
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val accepted = cookies.map { scopedRefreshCookie(it, url, apiBase) }
            .lastOrNull { it.name == FixiSessionStore.COOKIE_KEY && it.matches(url) }
        if (accepted != null) {
            cookie = accepted
            store.saveRefreshCookie(accepted.toString())
        }
        if (cookies.any { it.name == FixiSessionStore.COOKIE_KEY && it.value.isEmpty() }) {
            cookie = null
            store.saveRefreshCookie(null)
        }
    }
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val current = cookie?.takeIf { it.matches(url) && it.expiresAt > System.currentTimeMillis() }
            ?: store.refreshCookie()?.let { Cookie.parse(url, it) }?.also { cookie = it }
        return if (current != null && current.matches(url) && current.expiresAt > System.currentTimeMillis()) listOf(current) else emptyList()
    }
}

class FixiClient(context: Context, baseUrl: String) {
    val session = FixiSessionStore(context.applicationContext)
    private val cookieJar = SecureRefreshCookieJar(session, baseUrl.toHttpUrl())
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    private fun bareClient() = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val bare = bareClient()
    private val refreshApi = Retrofit.Builder().baseUrl(baseUrl).client(bare)
        .addConverterFactory(API_JSON.asConverterFactory(mediaType)).build().create(FixiApi::class.java)

    private val authenticator = Authenticator { _, response ->
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh") || responseCount(response) > 1) return@Authenticator null
        runBlocking {
            refreshMutex.withLock {
                val oldToken = session.accessToken
                // Another concurrent request may already have renewed the token.
                if (oldToken != null && response.request.header("Authorization") != "Bearer $oldToken") {
                    return@withLock response.request.newBuilder().header("Authorization", "Bearer $oldToken").build()
                }
                val refreshed = try {
                    refreshApi.refresh() // CookieJar persists any rotated cookie encrypted.
                } catch (_: IOException) {
                    // A network interruption says nothing about whether the refresh token is valid.
                    session.refreshTemporarilyUnavailable = true
                    return@withLock null
                }
                val login = refreshed.takeIf { it.isSuccessful }?.body()?.data
                if (login == null) {
                    session.refreshTemporarilyUnavailable = !shouldClearRefreshSession(refreshed.code())
                    if (shouldClearRefreshSession(refreshed.code())) session.clear()
                    null
                } else {
                    session.refreshTemporarilyUnavailable = false
                    session.accessToken = login.accessToken
                    response.request.newBuilder().header("Authorization", "Bearer ${login.accessToken}").build()
                }
            }
        }
    }

    private val authenticated = bareClient().newBuilder()
        .addInterceptor(Interceptor { chain ->
            val request = chain.request().newBuilder().header("X-Correlation-Id", java.util.UUID.randomUUID().toString())
            session.accessToken?.let { request.header("Authorization", "Bearer $it") }
            if (chain.request().url.encodedPath.endsWith("/auth/refresh") || chain.request().url.encodedPath.endsWith("/auth/logout")) {
                request.header("X-RS-Refresh", "1")
            }
            // Safety net: a money POST never leaves without an Idempotency-Key.
            // Typed flows already send their persisted key; this only fills a gap.
            // As an application interceptor it runs once per call, so OkHttp/auth
            // retries of the same call reuse the same key.
            val built = IdempotencyKeys.ensureHeader(request.build())
            chain.proceed(built)
        })
        .authenticator(authenticator)
        .build()

    val api: FixiApi = Retrofit.Builder().baseUrl(baseUrl).client(authenticated)
        .addConverterFactory(API_JSON.asConverterFactory(mediaType)).build().create(FixiApi::class.java)

    internal val rawApi: FixiRawApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(authenticated)
        .build()
        .create(FixiRawApi::class.java)

    /** Restores directly through refresh so a 401 from a later request cannot hide a transient refresh failure. */
    suspend fun restoreSession(): LoginResponse? {
        if (session.refreshCookie() == null) return null
        val response = refreshApi.refresh()
        if (shouldClearRefreshSession(response.code())) {
            session.refreshTemporarilyUnavailable = false
            session.clear()
            return null
        }
        if (!response.isSuccessful) {
            session.refreshTemporarilyUnavailable = true
            throw ApiException(response.code(), response.errorBody()?.string())
        }
        val login = response.body()?.data ?: run {
            session.refreshTemporarilyUnavailable = true
            throw ApiException(response.code(), null)
        }
        session.refreshTemporarilyUnavailable = false
        session.accessToken = login.accessToken
        return login
    }

    suspend fun login(email: String, password: String): LoginResponse {
        val response = api.login(LoginRequest(email.trim(), password))
        val session = response.body()?.data ?: throw ApiException(response.code(), response.errorBody()?.string())
        this.session.accessToken = session.accessToken
        this.session.refreshTemporarilyUnavailable = false
        return session
    }

    suspend fun logout() {
        runCatching { api.logout() }
        session.clear()
    }

    companion object {
        private val refreshMutex = Mutex()
        private fun responseCount(response: Response): Int {
            var count = 1; var prior = response.priorResponse
            while (prior != null) { count++; prior = prior.priorResponse }
            return count
        }
    }
}

class ApiException(val statusCode: Int, payload: String?) : Exception(apiExceptionMessage(statusCode, payload))

internal fun apiExceptionMessage(statusCode: Int, payload: String?): String {
    val root = runCatching { API_JSON.parseToJsonElement(payload.orEmpty()) as? JsonObject }.getOrNull()
    val detail = (root?.get("detail") as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
    val title = (root?.get("title") as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
    val fieldErrors = (root?.get("errors") as? JsonObject)?.entries
        ?.flatMap { (field, messages) ->
            val values = when (messages) {
                is JsonArray -> messages.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                is JsonPrimitive -> listOfNotNull(messages.contentOrNull)
                else -> emptyList()
            }
            values.map { "$field: $it" }
        }
        ?.distinct()
        ?.joinToString(" · ")
        ?.takeIf(String::isNotBlank)
    val serverMessage = detail ?: title

    return when (statusCode) {
        400 -> (fieldErrors ?: serverMessage)?.let { "Revisa los datos: $it" } ?: "Los datos enviados no son válidos. Revisa los campos e inténtalo de nuevo."
        401 -> serverMessage ?: "La sesión venció o las credenciales no son válidas."
        402 -> serverMessage ?: "Esta operación requiere un plan o módulo activo del taller."
        403 -> serverMessage ?: "Tu usuario no tiene permiso para esta operación."
        404 -> serverMessage ?: "No se encontró el registro solicitado."
        409 -> serverMessage ?: "La operación entra en conflicto con el estado actual. Actualiza la información e inténtalo de nuevo."
        429 -> serverMessage ?: "Demasiados intentos. Espera un momento y vuelve a intentar."
        in 500..599 -> serverMessage ?: "RepairShop no está disponible temporalmente. Inténtalo más tarde."
        else -> serverMessage ?: "No se pudo completar la solicitud (HTTP $statusCode)."
    }
}

internal fun fixiErrorMessage(error: Throwable): String = when (error) {
    is ApiException -> error.message ?: "RepairShop rechazó la solicitud."
    is SocketTimeoutException -> "RepairShop tardó demasiado en responder. Comprueba tu conexión e inténtalo de nuevo."
    is IOException -> "No se pudo conectar con RepairShop. Comprueba tu conexión e inténtalo de nuevo."
    else -> error.message?.takeIf(String::isNotBlank) ?: "No se pudo completar la solicitud."
}

