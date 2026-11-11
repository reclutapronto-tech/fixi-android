package com.techfix.app.fixi

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Must run on Android: the device regex engine rejects patterns accepted by the host JVM. */
@RunWith(AndroidJUnit4::class)
class ParityPathAndroidTest {
    @Test
    fun routePlaceholdersAreRecognizedByTheAndroidRuntime() {
        assertEquals("{orderId}", findUnresolvedParityPathParameter("orders/{orderId}/history"))
        assertNull(findUnresolvedParityPathParameter("settings/branches"))
        assertNull(findUnresolvedParityPathParameter("orders/resolved-id/history"))
    }
}
