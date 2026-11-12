package com.techfix.app.fixi

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Test

class RefreshCookieScopeTest {
    private val base = "https://api.example.test/fixi4/api/v1/".toHttpUrl()
    private fun cookie(domain: String = base.host) = Cookie.Builder().name("rs_refresh")
        .value("test-only").hostOnlyDomain(domain).path("/api/v1/auth").secure().httpOnly().build()

    @Test fun proxyPrefixScopesTheCookieToAuthOnly() {
        val scoped = scopedRefreshCookie(cookie(), base.resolve("auth/login")!!, base)
        assertEquals("/fixi4/api/v1/auth", scoped.path)
        assertTrue(scoped.matches(base.resolve("auth/refresh")!!))
        assertFalse(scoped.matches(base.resolve("orders")!!))
        assertTrue(scoped.secure)
        assertTrue(scoped.httpOnly)
    }
    @Test fun unrelatedOriginAndPathAreNotRebased() {
        val original = cookie()
        assertSame(original, scopedRefreshCookie(original, "https://other.example.test/fixi4/api/v1/auth/login".toHttpUrl(), base))
        assertSame(original, scopedRefreshCookie(original, base.resolve("orders")!!, base))
        val wrongDomain = scopedRefreshCookie(cookie("other.example.test"), base.resolve("auth/login")!!, base)
        assertFalse(wrongDomain.matches(base.resolve("auth/refresh")!!))
    }
    @Test fun unmountedApiKeepsItsOriginalCookiePath() {
        val local = "https://api.example.test/api/v1/".toHttpUrl()
        val original = cookie()
        assertSame(original, scopedRefreshCookie(original, local.resolve("auth/login")!!, local))
    }
}
