package com.techfix.app.fixi

internal fun FixiUiState.clearWorkshopData(): FixiUiState = copy(
    summary = null,
    orders = emptyList(),
    orderBoard = null,
    technicians = emptyList(),
    selectedTechnicianId = null,
    showOrderBoard = false,
    customers = emptyList(),
    inventory = emptyList(),
    selectedOrder = null,
    history = emptyList(),
    orderNotes = emptyList(),
    orderEvidence = emptyList(),
    receptionChecklist = ReceptionChecklistRequest(),
    newOrderNote = "",
    query = "",
    customerName = "",
    customerPhone = "",
    customerEmail = "",
    loadingDetail = false,
    currentSection = FixiSection.Home,
    receivingOrder = false,
    receiveCustomerId = null,
    receiveBrand = "",
    receiveModel = "",
    receiveIssue = "",
    receiveNotes = "",
    receivePowersOn = null,
    receiveCreatedDeviceId = null,
    receiveIdempotencyKey = null,
    receiveDeviceOutcomeUncertain = false,
    receiveOrderRequestStarted = false,
    receiveOrderId = null,
)

internal enum class DeviceRetryDecision { CREATE, REUSE_CONFIRMED, BLOCK_AMBIGUOUS }

internal fun deviceRetryDecision(deviceId: String?, requestStarted: Boolean): DeviceRetryDecision = when {
    deviceId != null -> DeviceRetryDecision.REUSE_CONFIRMED
    requestStarted -> DeviceRetryDecision.BLOCK_AMBIGUOUS
    else -> DeviceRetryDecision.CREATE
}

internal const val ORDER_IDEMPOTENCY_WINDOW_MILLIS = 24L * 60 * 60 * 1000

internal fun canRetryOrderWithStoredKey(requestStarted: Boolean, startedAtMillis: Long?, nowMillis: Long): Boolean = when {
    !requestStarted -> true
    startedAtMillis == null || nowMillis < startedAtMillis -> false
    else -> nowMillis - startedAtMillis < ORDER_IDEMPOTENCY_WINDOW_MILLIS
}
