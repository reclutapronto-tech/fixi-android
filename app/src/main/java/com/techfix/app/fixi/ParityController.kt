package com.techfix.app.fixi

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.update
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.math.BigDecimal
import java.security.MessageDigest
import java.util.UUID

private val PARITY_JSON = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    prettyPrint = false
}

private val PARITY_PRETTY_JSON = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    prettyPrint = true
}

internal fun FixiViewModel.openParityHub() {
    _state.update { current ->
        current.copy(
            parity = ParityUiState(
                visible = true,
                context = emptyMap(),
            ),
            error = null,
        )
    }
}

internal fun FixiViewModel.openSelectedOrderParity() {
    val order = _state.value.selectedOrder ?: return
    _state.update { current ->
        current.copy(
            parity = ParityUiState(
                visible = true,
                module = ParityModule.Orders,
                context = mapOf("id" to order.id),
            ),
            error = null,
        )
    }
}

internal fun FixiViewModel.closeParityHub() {
    _state.update { it.copy(parity = ParityUiState()) }
}

internal fun FixiViewModel.parityBack() {
    _state.update { current ->
        val parity = current.parity
        current.copy(
            parity = when {
                parity.operationId != null -> parity.copy(
                    operationId = null,
                    form = emptyMap(),
                    records = emptyList(),
                    resultText = null,
                    error = null,
                    message = null,
                    fileFieldKey = null,
                    fileUri = null,
                    fileMime = null,
                    fileName = null,
                    externalUrl = null,
                )
                parity.module != null -> ParityUiState(visible = true)
                else -> ParityUiState()
            },
        )
    }
}

internal fun FixiViewModel.openParityModule(module: ParityModule) {
    val old = _state.value.parity
    val keepOrderContext = module == ParityModule.Orders && old.context["id"] != null
    _state.update { current ->
        current.copy(
            parity = current.parity.copy(
                visible = true,
                module = module,
                operationId = null,
                form = emptyMap(),
                context = if (keepOrderContext) old.context else emptyMap(),
                records = emptyList(),
                selectedRecord = if (keepOrderContext) old.selectedRecord else null,
                resultText = null,
                error = null,
                message = null,
                fileFieldKey = null,
                fileUri = null,
                fileMime = null,
                fileName = null,
                externalUrl = null,
            ),
        )
    }
}

internal fun FixiViewModel.openParityOperation(operation: ParityOperation) {
    val parity = _state.value.parity
    val form = operation.fields.associate { field ->
        field.key to parityInitialValue(field, parity)
    }
    _state.update { current ->
        current.copy(
            parity = current.parity.copy(
                operationId = operation.id,
                form = form,
                records = emptyList(),
                resultText = null,
                error = null,
                message = null,
                fileFieldKey = null,
                fileUri = null,
                fileMime = null,
                fileName = null,
                externalUrl = null,
            ),
        )
    }
}

internal fun FixiViewModel.setParityField(key: String, value: String) {
    _state.update { current ->
        current.copy(
            parity = current.parity.copy(
                form = current.parity.form + (key to value),
                error = null,
                message = null,
            ),
        )
    }
}


internal fun FixiViewModel.setParityFile(fieldKey: String, uri: Uri?) {
    if (uri == null) return
    val resolver = getApplication<android.app.Application>().contentResolver
    val name = resolver.displayName(uri) ?: "archivo"
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    _state.update { current ->
        current.copy(
            parity = current.parity.copy(
                fileFieldKey = fieldKey,
                fileUri = uri.toString(),
                fileMime = mime,
                fileName = name,
                error = null,
            ),
        )
    }
}

internal fun FixiViewModel.selectParityRecord(record: JsonObject) {
    val primitiveContext = buildMap {
        record.forEach { (key, value) ->
            paritySimpleValue(value)?.let { put(key, it) }
        }
    }
    _state.update { current ->
        current.copy(
            parity = current.parity.copy(
                operationId = null,
                form = emptyMap(),
                selectedRecord = record,
                context = primitiveContext + current.parity.context,
                records = emptyList(),
                resultText = PARITY_PRETTY_JSON.encodeToString(JsonElement.serializer(), record),
                error = null,
                message = "Registro seleccionado. Elige la siguiente acción.",
                fileFieldKey = null,
                fileUri = null,
                fileMime = null,
                fileName = null,
                externalUrl = null,
            ),
        )
    }
}

internal fun FixiViewModel.clearParitySelection() {
    _state.update { current ->
        current.copy(
            parity = current.parity.copy(
                selectedRecord = null,
                context = emptyMap(),
                resultText = null,
                message = null,
            ),
        )
    }
}

internal fun FixiViewModel.consumeParityFile() {
    _state.update { current ->
        current.copy(parity = current.parity.copy(fileUri = null, fileMime = null, fileName = null))
    }
}

internal fun FixiViewModel.consumeParityExternalUrl() {
    _state.update { current -> current.copy(parity = current.parity.copy(externalUrl = null)) }
}

internal fun FixiViewModel.executeParityOperation() {
    val snapshot = _state.value
    val operation = ParityCatalog.byId(snapshot.parity.operationId) ?: return
    val permissions = snapshot.account?.permissions.orEmpty()
    if (!ParityCatalog.allowed(operation, permissions)) {
        _state.update {
            it.copy(parity = it.parity.copy(error = "Tu sesión no tiene permiso para esta operación."))
        }
        return
    }

    execute {
        _state.update { current ->
            current.copy(
                busy = true,
                error = null,
                parity = current.parity.copy(
                    busy = true,
                    error = null,
                    message = null,
                    records = emptyList(),
                    resultText = null,
                    externalUrl = null,
                ),
            )
        }

        try {
            val current = _state.value.parity
            validateParityFields(operation, current)
            val url = buildParityUrl(operation, current.form)
            val result = when (operation.method) {
                ParityHttpMethod.GET -> parityReadResponse(client.rawApi.get(url))
                ParityHttpMethod.POST -> {
                    val body = buildParityBody(operation, current)
                    val key = parityIdempotencyKey(operation, url, body)
                    val response = client.rawApi.post(
                        url = url,
                        idempotencyKey = key,
                        body = body.toRequestBody("application/json; charset=utf-8".toMediaType()),
                    )
                    val parsed = parityReadResponse(response)
                    // Success confirmed: the next identical operation is a new,
                    // legitimate one and gets a fresh key.
                    if (key != null) {
                        client.session.clearPendingParityOperation(
                            parityFingerprint(operation, url, body),
                        )
                    }
                    parsed
                }
                ParityHttpMethod.PUT -> {
                    val body = buildParityBody(operation, current)
                    parityReadResponse(
                        client.rawApi.put(
                            url = url,
                            body = body.toRequestBody("application/json; charset=utf-8".toMediaType()),
                        ),
                    )
                }
                ParityHttpMethod.DELETE -> parityReadResponse(client.rawApi.delete(url))
                ParityHttpMethod.DOWNLOAD -> {
                    val response = client.rawApi.download(url)
                    val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        saveParityDownload(operation, response)
                    }
                    _state.update { state ->
                        state.copy(
                            busy = false,
                            parity = state.parity.copy(
                                busy = false,
                                fileUri = uri.first.toString(),
                                fileMime = uri.second,
                                fileName = uri.third,
                                message = "Archivo descargado. Puedes abrirlo o compartirlo.",
                            ),
                        )
                    }
                    return@execute
                }
                ParityHttpMethod.UPLOAD -> {
                    val response = uploadParityFile(operation, current, url)
                    parityReadResponse(response)
                }
            }

            if (operation.id == "security_logout_all") {
                client.session.clear()
                _state.update { FixiUiState(busy = false) }
                return@execute
            }

            if (operation.id == "security_change_password") {
                val login = result.data?.let { data ->
                    runCatching { PARITY_JSON.decodeFromJsonElement<LoginResponse>(data) }.getOrNull()
                }
                if (login != null) {
                    client.session.accessToken = login.accessToken
                    _state.update { state -> state.copy(account = login) }
                }
            }

            val records = parityRecords(result.data)
            val pretty = result.root?.let { PARITY_PRETTY_JSON.encodeToString(JsonElement.serializer(), it) }
                ?: "Operación completada (HTTP ${result.statusCode})."
            val externalUrl = parityFindUrl(result.data)

            _state.update { state ->
                state.copy(
                    busy = false,
                    parity = state.parity.copy(
                        busy = false,
                        records = records,
                        resultText = pretty,
                        selectedRecord = null,
                        error = null,
                        message = when {
                            records.isNotEmpty() -> "${records.size} registro(s) recibidos."
                            else -> "Operación completada."
                        },
                        externalUrl = externalUrl,
                    ),
                )
            }
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            val sessionExpired = error is ApiException &&
                shouldClearRefreshSession(error.statusCode) &&
                !client.session.refreshTemporarilyUnavailable
            if (sessionExpired) {
                client.session.clear()
                _state.value = FixiUiState(error = error.message ?: "La sesión venció. Inicia sesión de nuevo.")
            } else {
                _state.update { state ->
                    state.copy(
                        busy = false,
                        parity = state.parity.copy(
                            busy = false,
                            error = fixiErrorMessage(error),
                        ),
                    )
                }
            }
        }
    }
}

private data class ParityResponse(
    val statusCode: Int,
    val root: JsonElement?,
    val data: JsonElement?,
)

private fun parityReadResponse(response: retrofit2.Response<okhttp3.ResponseBody>): ParityResponse {
    val payload = if (response.isSuccessful) response.body()?.string().orEmpty() else response.errorBody()?.string().orEmpty()
    if (!response.isSuccessful) throw ApiException(response.code(), payload)
    if (payload.isBlank()) return ParityResponse(response.code(), null, null)
    val root = runCatching { PARITY_JSON.parseToJsonElement(payload) }.getOrElse {
        return ParityResponse(response.code(), JsonPrimitive(payload), JsonPrimitive(payload))
    }
    val data = (root as? JsonObject)?.get("data") ?: root
    return ParityResponse(response.code(), root, data)
}

private fun parityFingerprint(operation: ParityOperation, url: String, body: String): String =
    sha256("${operation.id}|$url|$body")

/**
 * Every Parity POST carries an Idempotency-Key, not only the operations flagged
 * idempotent: a retry after a network cut reuses the persisted key for the exact
 * same operation+url+body, so the API replays instead of duplicating a payment,
 * refund or void. Endpoints without backend support ignore the header.
 * Mercado Pago checkout/link creation are excluded so that flow stays untouched.
 */
private fun FixiViewModel.parityIdempotencyKey(
    operation: ParityOperation,
    url: String,
    body: String,
): String? {
    if (operation.id == "billing_checkout" || operation.id == "order_payment_link_create") return null
    val fingerprint = parityFingerprint(operation, url, body)
    val pending = client.session.pendingParityOperation()
    if (pending?.first == fingerprint) return pending.second
    val key = UUID.randomUUID().toString()
    client.session.savePendingParityOperation(fingerprint, key)
    return key
}

private fun sha256(value: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun validateParityFields(operation: ParityOperation, parity: ParityUiState) {
    operation.fields.filter { it.required }.forEach { field ->
        val missing = when (field.target) {
            ParityFieldTarget.FILE -> parity.fileFieldKey != field.key || parity.fileUri.isNullOrBlank()
            else -> parity.form[field.key].isNullOrBlank()
        }
        require(!missing) { "Falta ${field.label}." }
    }
}

private fun buildParityUrl(operation: ParityOperation, form: Map<String, String>): String {
    var path = operation.path
    operation.fields.filter { it.target == ParityFieldTarget.PATH }.forEach { field ->
        val value = form[field.key].orEmpty().trim()
        require(value.isNotBlank()) { "Falta ${field.label}." }
        path = path.replace("{${field.key}}", Uri.encode(value))
    }
    val unresolved = findUnresolvedParityPathParameter(path)
    require(unresolved == null) { "Falta completar ${unresolved ?: "un parámetro de ruta"}." }

    val query = operation.fields
        .filter { it.target == ParityFieldTarget.QUERY }
        .mapNotNull { field ->
            val value = form[field.key].orEmpty().trim()
            if (value.isBlank()) null else "${Uri.encode(field.key)}=${Uri.encode(value)}"
        }
    return if (query.isEmpty()) path else "$path?${query.joinToString("&")}"
}

private fun FixiViewModel.buildParityBody(operation: ParityOperation, parity: ParityUiState): String {
    val body = buildJsonObject {
        operation.fields.filter { it.target == ParityFieldTarget.BODY }.forEach { field ->
            val raw = parity.form[field.key].orEmpty().trim()
            if (raw.isBlank() && !field.required) return@forEach
            put(field.key, parityJsonValue(field, raw))
        }
        operation.fields.filter { it.target == ParityFieldTarget.FILE && it.kind == ParityFieldKind.IMAGE_DATA_URL }.forEach { field ->
            val uri = parity.fileUri?.let(Uri::parse) ?: error("Selecciona ${field.label}.")
            put(field.key, JsonPrimitive(this@buildParityBody.parityImageDataUrl(uri)))
        }
    }
    return PARITY_JSON.encodeToString(JsonElement.serializer(), body)
}

private fun parityJsonValue(field: ParityFieldSpec, raw: String): JsonElement = when (field.kind) {
    ParityFieldKind.BOOLEAN -> JsonPrimitive(
        raw.equals("true", ignoreCase = true) || raw == "1",
    )
    ParityFieldKind.NUMBER -> {
        val number = raw.toBigDecimalOrNull() ?: error("${field.label} debe ser numérico.")
        JsonPrimitive(number)
    }
    ParityFieldKind.JSON -> runCatching { PARITY_JSON.parseToJsonElement(raw) }
        .getOrElse { throw IllegalArgumentException("${field.label} no contiene JSON válido.") }
    else -> JsonPrimitive(raw)
}

private fun parityInitialValue(field: ParityFieldSpec, parity: ParityUiState): String {
    parity.context[field.key]?.let { return it }
    val record = parity.selectedRecord
    val key = field.sourceKey ?: field.key
    val value = record?.get(key)
    val fromRecord = when (value) {
        null, JsonNull -> null
        is JsonPrimitive -> value.contentOrNull
        else -> PARITY_PRETTY_JSON.encodeToString(JsonElement.serializer(), value)
    }
    return fromRecord ?: field.defaultValue
}

private fun paritySimpleValue(element: JsonElement): String? = when (element) {
    JsonNull -> null
    is JsonPrimitive -> element.contentOrNull
    else -> null
}

private fun parityRecords(data: JsonElement?): List<JsonObject> = when (data) {
    is JsonArray -> data.mapNotNull { it as? JsonObject }
    is JsonObject -> {
        val items = data["items"] as? JsonArray
        if (items != null) items.mapNotNull { it as? JsonObject } else listOf(data)
    }
    else -> emptyList()
}

private fun parityFindUrl(data: JsonElement?): String? {
    fun walk(element: JsonElement?): String? = when (element) {
        is JsonObject -> {
            (element["url"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.startsWith("https://") }
                ?: element.values.firstNotNullOfOrNull { walk(it) }
        }
        is JsonArray -> element.firstNotNullOfOrNull { walk(it) }
        else -> null
    }
    return walk(data)
}

private fun ContentResolver.displayName(uri: Uri): String? {
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
    }
    return uri.lastPathSegment
}

private fun FixiViewModel.parityImageDataUrl(uri: Uri): String {
    val resolver = getApplication<android.app.Application>().contentResolver
    val mime = resolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/png"
    val bytes = resolver.openInputStream(uri)?.use { stream ->
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 6 * 1024 * 1024) { "La imagen supera el límite de 6 MB." }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("No se pudo leer la imagen.")
    return "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
}

private suspend fun FixiViewModel.uploadParityFile(
    operation: ParityOperation,
    parity: ParityUiState,
    url: String,
): retrofit2.Response<okhttp3.ResponseBody> {
    val fileField = operation.fields.firstOrNull { it.target == ParityFieldTarget.FILE && it.kind == ParityFieldKind.FILE }
        ?: error("La operación no declara archivo.")
    require(parity.fileFieldKey == fileField.key) { "Selecciona ${fileField.label}." }
    val uri = parity.fileUri?.let(Uri::parse) ?: error("Selecciona ${fileField.label}.")
    val resolver = getApplication<android.app.Application>().contentResolver
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    val name = resolver.displayName(uri) ?: "archivo"
    val bytes = resolver.openInputStream(uri)?.use { stream ->
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 25 * 1024 * 1024) { "El archivo supera el límite de 25 MB." }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("No se pudo leer el archivo.")
    val requestBody = bytes.toRequestBody(mime.toMediaType())
    val part = MultipartBody.Part.createFormData("file", name, requestBody)
    return client.rawApi.upload(url, part)
}

private fun FixiViewModel.saveParityDownload(
    operation: ParityOperation,
    response: retrofit2.Response<okhttp3.ResponseBody>,
): Triple<Uri, String, String> {
    val errorPayload = if (!response.isSuccessful) response.errorBody()?.string().orEmpty() else ""
    if (!response.isSuccessful) throw ApiException(response.code(), errorPayload)
    val body = response.body() ?: throw ApiException(response.code(), null)
    val mime = body.contentType()?.toString() ?: operation.mimeType ?: "application/octet-stream"
    val requestedName = operation.fileName ?: "fixi-download"
    val extension = requestedName.substringAfterLast('.', "").takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
    val baseName = requestedName.removeSuffix(extension).ifBlank { "fixi-download" }
    val fileName = "$baseName-${System.currentTimeMillis()}$extension"
    val directory = File(getApplication<android.app.Application>().cacheDir, "fixi-documents").apply { mkdirs() }
    val target = File(directory, fileName.replace(Regex("""[^A-Za-z0-9._-]"""), "_"))
    body.byteStream().use { input ->
        target.outputStream().use { output ->
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 32L * 1024 * 1024) { "La descarga supera el límite de 32 MB." }
                output.write(buffer, 0, count)
            }
        }
    }
    val uri = FileProvider.getUriForFile(
        getApplication(),
        "${getApplication<android.app.Application>().packageName}.files",
        target,
    )
    return Triple(uri, mime, target.name)
}
