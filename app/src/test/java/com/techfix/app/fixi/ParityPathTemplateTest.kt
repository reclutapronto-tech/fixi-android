package com.techfix.app.fixi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParityPathTemplateTest {
    @Test
    fun `detects unresolved route parameter on Android regex engine`() {
        assertEquals("{orderId}", findUnresolvedParityPathParameter("orders/{orderId}/history"))
    }

    @Test
    fun `accepts route after parameter has been substituted`() {
        assertNull(findUnresolvedParityPathParameter("orders/ord-123/history"))
    }

    @Test
    fun `accepts routes without parameters`() {
        assertNull(findUnresolvedParityPathParameter("orders"))
    }
}
