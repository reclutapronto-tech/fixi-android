package com.techfix.app.fixi

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit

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
    fun clear() { accessToken = null; prefs.edit().remove(COOKIE_KEY).apply() }
    fun refreshCookie(): String? = prefs.getString(COOKIE_KEY, null)
    fun saveRefreshCookie(cookie: String?) { prefs.edit().apply { if (cookie == null) remove(COOKIE_KEY) else putString(COOKIE_KEY, cookie) }.apply() }
    companion object { const val COOKIE_KEY = "rs_refresh" }
}

private class SecureRefreshCookieJar(private val store: FixiSessionStore) : CookieJar {
    @Volatile private var cookie: Cookie? = null
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val accepted = cookies.lastOrNull { it.name == FixiSessionStore.COOKIE_KEY && it.matches(url) }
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
    private val cookieJar = SecureRefreshCookieJar(session)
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
                val refreshed = runCatching {
                    refreshApi.refresh().also { /* CookieJar persists Set-Cookie encrypted. */ }
                }.getOrNull()
                val login = refreshed?.takeIf { it.isSuccessful }?.body()?.data
                if (login == null) {
                    session.clear()
                    null
                } else {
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
            chain.proceed(request.build())
        })
        .authenticator(authenticator)
        .build()

    val api: FixiApi = Retrofit.Builder().baseUrl(baseUrl).client(authenticated)
        .addConverterFactory(API_JSON.asConverterFactory(mediaType)).build().create(FixiApi::class.java)

    suspend fun login(email: String, password: String): LoginResponse {
        val response = api.login(LoginRequest(email.trim(), password))
        val session = response.body()?.data ?: throw ApiException(response.code(), response.errorBody()?.string())
        this.session.accessToken = session.accessToken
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

class ApiException(val statusCode: Int, payload: String?) : Exception(
    runCatching {
        API_JSON.decodeFromString<ProblemDetails>(payload.orEmpty()).detail
    }.getOrNull() ?: when (statusCode) {
        401 -> "La sesión venció o las credenciales no son válidas."
        403 -> "Tu usuario no tiene permiso para esta operación."
        404 -> "No se encontró el registro solicitado."
        429 -> "Demasiados intentos. Espera un momento y vuelve a intentar."
        else -> "No se pudo completar la solicitud (HTTP $statusCode)."
    },
)

