package com.techfix.app.fixi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class ApiExceptionTest {
    @Test
    fun validationProblemIncludesFieldErrors() {
        val message = ApiException(
            400,
            """{"type":"https://httpstatuses.com/400","title":"One or more validation errors occurred.","status":400,"errors":{"FullName":["The field is required."],"Phone":["Phone is invalid."]}}""",
        ).message.orEmpty()

        assertTrue(message.startsWith("Revisa los datos:"))
        assertTrue(message.contains("FullName: The field is required."))
        assertTrue(message.contains("Phone: Phone is invalid."))
    }

    @Test
    fun knownHttpStatusesHaveActionableFallbackMessages() {
        assertTrue(ApiException(401, null).message.orEmpty().contains("sesión"))
        assertTrue(ApiException(402, null).message.orEmpty().contains("plan"))
        assertTrue(ApiException(403, null).message.orEmpty().contains("permiso"))
        assertTrue(ApiException(404, null).message.orEmpty().contains("encontró"))
        assertTrue(ApiException(409, null).message.orEmpty().contains("conflicto"))
        assertTrue(ApiException(429, null).message.orEmpty().contains("intentos"))
    }

    @Test
    fun problemDetailsDetailIsPreservedForTemporaryServerErrors() {
        assertEquals(
            "RepairShop is updating.",
            ApiException(503, """{"title":"Unavailable","detail":"RepairShop is updating."}""").message,
        )
        assertTrue(ApiException(503, null).message.orEmpty().contains("temporalmente"))
    }

    @Test
    fun networkFailuresAreExplainedWithoutExposingRawTransportErrors() {
        assertTrue(fixiErrorMessage(SocketTimeoutException("timeout")).contains("demasiado"))
        assertTrue(fixiErrorMessage(IOException("socket reset")).contains("conectar con RepairShop"))
    }
}
