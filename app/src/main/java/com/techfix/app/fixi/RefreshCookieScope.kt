package com.techfix.app.fixi

import okhttp3.Cookie
import okhttp3.HttpUrl

/** Rebase the backend auth cookie only within the configured reverse-proxy mount. */
internal fun scopedRefreshCookie(cookie: Cookie, response: HttpUrl, base: HttpUrl): Cookie {
    val prefix = base.encodedPath.removeSuffix("/api/v1/")
    val authPath = "$prefix/api/v1/auth"
    if (cookie.name != FixiSessionStore.COOKIE_KEY || prefix.isEmpty() ||
        !base.encodedPath.endsWith("/api/v1/") || cookie.path != "/api/v1/auth" ||
        response.host != base.host || response.port != base.port || response.scheme != base.scheme ||
        !(response.encodedPath == authPath || response.encodedPath.startsWith("$authPath/"))) return cookie
    return Cookie.Builder().name(cookie.name).value(cookie.value).path(authPath).apply {
        if (cookie.hostOnly) hostOnlyDomain(cookie.domain) else domain(cookie.domain)
        if (cookie.secure) secure()
        if (cookie.httpOnly) httpOnly()
        if (cookie.persistent) expiresAt(cookie.expiresAt)
    }.build()
}
