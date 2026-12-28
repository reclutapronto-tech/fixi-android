package com.techfix.app.fixi

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdempotencyKeysTest {
    private fun post(path: String, key: String? = null): Request {
        val builder = Request.Builder()
            .url("https://fixi.serviciosdigitalesmx.online/api/v1/$path")
            .post("{}".toRequestBody("application/json".toMediaType()))
        if (key != null) builder.header(IdempotencyKeys.HEADER, key)
        return builder.build()
    }

    @Test
    fun `payments and sales always require a key`() {
        assertTrue(IdempotencyKeys.requiresKey("POST", "/api/v1/orders/abc/payments"))
        assertTrue(IdempotencyKeys.requiresKey("POST", "/api/v1/orders/abc/payments/def/refund"))
        assertTrue(IdempotencyKeys.requiresKey("POST", "/api/v1/sales"))
        assertTrue(IdempotencyKeys.requiresKey("POST", "/api/v1/sales/abc/refund"))
        assertTrue(IdempotencyKeys.requiresKey("POST", "/api/v1/sales/abc/void"))
        assertTrue(IdempotencyKeys.requiresKey("POST", "/api/v1/cash/movements"))
    }

    @Test
    fun `reads and mercado pago flows are untouched`() {
        assertFalse(IdempotencyKeys.requiresKey("GET", "/api/v1/sales"))
        assertFalse(IdempotencyKeys.requiresKey("POST", "/api/v1/billing/checkout"))
        assertFalse(IdempotencyKeys.requiresKey("POST", "/api/v1/orders/abc/payment-links"))
        assertFalse(IdempotencyKeys.requiresKey("POST", "/api/v1/auth/login"))
    }

    @Test
    fun `missing key is filled and an existing persisted key is never replaced`() {
        val filled = IdempotencyKeys.ensureHeader(post("sales"))
        assertNotNull(filled.header(IdempotencyKeys.HEADER))

        val persisted = "11111111-1111-1111-1111-111111111111"
        val kept = IdempotencyKeys.ensureHeader(post("orders/abc/payments", persisted))
        assertEquals(persisted, kept.header(IdempotencyKeys.HEADER))
    }
}
