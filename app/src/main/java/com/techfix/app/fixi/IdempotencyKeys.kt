package com.techfix.app.fixi

import okhttp3.Request
import java.util.UUID

/**
 * Guarantees that a money-moving POST never leaves the app without an
 * Idempotency-Key. Typed flows (order payment, POS sale, cash) already send
 * their persisted pending key, and Parity operations send a persisted
 * fingerprint key; this is the transport safety net for any path that forgets.
 *
 * It only fills a missing header, never replaces one: replacing would break
 * the persisted-key retry contract (same key after a network cut = the API
 * replays the first response instead of charging twice; a different key is a
 * different, legitimate payment).
 *
 * Mercado Pago checkout and payment-link creation are deliberately excluded so
 * that flow stays untouched.
 */
internal object IdempotencyKeys {
    const val HEADER = "Idempotency-Key"

    // Relative to /api/v1/. {id} segments match any single path segment.
    private val moneyPostPaths = listOf(
        Regex("""sales"""),
        Regex("""sales/[^/]+/(refund|void|invoices)"""),
        Regex("""orders"""),
        Regex("""orders/[^/]+/payments"""),
        Regex("""orders/[^/]+/payments/[^/]+/refund"""),
        Regex("""orders/[^/]+/invoices"""),
        Regex("""orders/[^/]+/parts"""),
        Regex("""cash/(open|movements|close)"""),
        Regex("""inventory/[^/]+/adjustments"""),
        Regex("""purchase-orders/[^/]+/receive"""),
        Regex("""transfers"""),
        Regex("""transfers/[^/]+/receive"""),
        Regex("""commercial-documents"""),
        Regex("""commercial-documents/[^/]+/cancel"""),
        Regex("""invoices/[^/]+/credit-note"""),
    )

    fun requiresKey(method: String, encodedPath: String): Boolean {
        if (!method.equals("POST", ignoreCase = true)) return false
        val relative = encodedPath.substringAfter("/api/v1/", missingDelimiterValue = "")
            .trim('/')
        if (relative.isEmpty()) return false
        return moneyPostPaths.any { it.matches(relative) }
    }

    fun ensureHeader(request: Request): Request {
        if (!request.header(HEADER).isNullOrBlank()) return request
        if (!requiresKey(request.method, request.url.encodedPath)) return request
        return request.newBuilder()
            .header(HEADER, UUID.randomUUID().toString())
            .build()
    }
}
