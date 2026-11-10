package com.techfix.app.fixi

import android.app.Application
import android.util.Log
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfix.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

data class FixiUiState internal constructor(
    val busy: Boolean = true,
    val error: String? = null,
    val account: LoginResponse? = null,
    val summary: DashboardSummary? = null,
    val orders: List<RepairOrder> = emptyList(),
    val orderBoard: OrderBoard? = null,
    val technicians: List<AssignableTechnician> = emptyList(),
    val selectedTechnicianId: String? = null,
    val showOrderBoard: Boolean = false,
    val customers: List<Customer> = emptyList(),
    val customersHasMore: Boolean = false,
    val customerSummary: CustomerSummary? = null,
    val editingCustomer: Boolean = false,
    val editingDevice: Device? = null,
    val deviceBrandDraft: String = "",
    val deviceModelDraft: String = "",
    val deviceLabelDraft: String = "",
    val deviceSerialDraft: String = "",
    val deviceImeiDraft: String = "",
    val deviceNotesDraft: String = "",
    val inventory: List<InventoryItem> = emptyList(),
    val inventoryHasMore: Boolean = false,
    val inventoryAdjustmentItem: InventoryItem? = null,
    val inventoryAdjustments: List<InventoryAdjustment> = emptyList(),
    val inventoryAdjustmentType: String = "Manual",
    val inventoryAdjustmentDelta: String = "",
    val inventoryAdjustmentReason: String = "",
    val ordersHasMore: Boolean = false,
    val selectedOrder: RepairOrder? = null,
    val statusWhatsAppUrl: String? = null,
    val editingOrder: Boolean = false,
    val orderIssueDraft: String = "",
    val orderNotesDraft: String = "",
    val orderWarrantyDaysDraft: String = "",
    val warrantyClaimDescription: String = "",
    val warrantyClaimNotes: String = "",
    val warrantyClaimEditorVisible: Boolean = false,
    val history: List<OrderHistoryItem> = emptyList(),
    val orderNotes: List<RepairOrderNote> = emptyList(),
    val orderEvidence: List<OrderEvidence> = emptyList(),
    val orderQuotes: List<RepairQuote> = emptyList(),
    val orderFinancials: OrderFinancials? = null,
    val orderPayments: List<OrderPayment> = emptyList(),
    val sharePdfUri: String? = null,
    val quoteDescription: String = "Mano de obra",
    val quotePrice: String = "",
    val quoteKind: String = "Labor",
    val quoteEditorVisible: Boolean = false,
    val paymentAmount: String = "",
    val paymentMethod: String = "Cash",
    val paymentReference: String = "",
    val paymentEditorVisible: Boolean = false,
    val receptionChecklist: ReceptionChecklistRequest = ReceptionChecklistRequest(),
    val qaChecklist: QaChecklistRequest = QaChecklistRequest(),
    val newOrderNote: String = "",
    val email: String = "",
    val password: String = "",
    val query: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val customerNotes: String = "",
    val loadingDetail: Boolean = false,
    val currentSection: FixiSection = FixiSection.Home,
    val notifications: List<ShopNotification> = emptyList(),
    val notificationsLoaded: Boolean = false,
    val shopSettings: ShopSettings? = null,
    val reportsVisible: Boolean = false,
    val purchasingVisible: Boolean = false,
    val suppliers: List<Supplier> = emptyList(),
    val purchaseOrders: List<PurchaseOrder> = emptyList(),
    val purchaseReceiptQuantities: Map<String, String> = emptyMap(),
    val cashVisible: Boolean = false,
    val cashSession: CashSession? = null,
    val cashOpeningAmount: String = "",
    val cashCurrency: String = "",
    val cashNotes: String = "",
    val cashMovementAmount: String = "",
    val cashMovementType: String = "Income",
    val cashMovementMethod: String = "Cash",
    val cashMovementDescription: String = "",
    val cashMovementCategory: String = "",
    val cashClosingCount: String = "",
    val cashClosingNotes: String = "",
    val posVisible: Boolean = false,
    val posSearch: String = "",
    val posCatalog: List<PosCatalogItem> = emptyList(),
    val posCustomers: List<Customer> = emptyList(),
    val posCustomerId: String? = null,
    val posCurrency: String = "",
    val posCart: List<PosCartLine> = emptyList(),
    val posPaymentMethod: String = "Cash",
    val posPaymentReference: String = "",
    val posPendingSale: PendingPosSale? = null,
    val posLastSale: CreatedSale? = null,
    val revenueReport: RevenueReport? = null,
    val repairTimesReport: RepairTimesReport? = null,
    val quoteStatsReport: QuoteStatsReport? = null,
    val receivingOrder: Boolean = false,
    val receptionStep: Int = 0,
    val receptionCustomerQuery: String = "",
    val receptionCustomerEditor: Boolean = false,
    val receptionDevices: List<Device> = emptyList(),
    val receiveExistingDeviceId: String? = null,
    val reportDays: Int = 30,
    val receiveCustomerId: String? = null,
    val receiveBrand: String = "",
    val receiveModel: String = "",
    val receiveIssue: String = "",
    val receiveNotes: String = "",
    val receivePowersOn: Boolean? = null,
    val receiveCreatedDeviceId: String? = null,
    val receiveIdempotencyKey: String? = null,
    val receiveDeviceOutcomeUncertain: Boolean = false,
    val receiveOrderRequestStarted: Boolean = false,
    val receiveOrderId: String? = null,
    internal val parity: ParityUiState = ParityUiState(),
)

enum class FixiSection(val label: String) {
    Home("Inicio"), Reports("Reportes"), Orders("Órdenes"), Catalogs("Catálogos"),
    Notifications("Notificaciones"), Settings("Configuración"),
    Customers("Clientes"), Inventory("Inventario"), More("Más"),
}

class FixiViewModel(application: Application) : AndroidViewModel(application) {
    internal val client = FixiClient(application, BuildConfig.FIXI4V_API_BASE_URL)
    internal val _state = MutableStateFlow(FixiUiState())
    val state: StateFlow<FixiUiState> = _state

    /** Same-shop authenticated download; no public URL, external host or disk image cache. */
    suspend fun evidencePreview(fileId: String): android.graphics.Bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val response = client.api.storedFile(fileId)
        if (!response.isSuccessful) throw ApiException(response.code(), null)
        val body = requireNotNull(response.body())
        val bytes = body.use {
            require(it.contentLength() <= 16L * 1024 * 1024) { "El archivo supera el límite de vista previa." }
            it.byteStream().use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 16 * 1024 * 1024) { "El archivo supera el límite de vista previa." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        }
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "El archivo no es una imagen compatible." }
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        requireNotNull(android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }))
    }
    private var shopEpoch = ShopRequestEpoch(0)
    private var shopRequestsJob = SupervisorJob(viewModelScope.coroutineContext[Job])
    private var shopRequests = CoroutineScope(viewModelScope.coroutineContext + shopRequestsJob)
    private var switchingShopJob: Job? = null
    private val paymentMutex = Mutex()
    private val stockReceiptMutex = Mutex()
    private val inventoryAdjustmentMutex = Mutex()
    private val posMutex = Mutex()
    private var searchDebounceJob: Job? = null
    private var receptionSearchJob: Job? = null

    fun openOrderBoard() {
        _state.update { it.copy(showOrderBoard = true) }
        selectSection(FixiSection.Orders)
    }

    fun loadReceptionDevices() = execute {
        val customerId = requireNotNull(_state.value.receiveCustomerId)
        val devices = client.api.devices(customerId).requireData()
        if (_state.value.receiveCustomerId == customerId) _state.update { it.copy(receptionDevices = devices, busy = false) }
    }

    fun selectReceptionDevice(device: Device?) {
        if (_state.value.busy || _state.value.receiveCreatedDeviceId != null) return
        if (device != null && (device.customerId != _state.value.receiveCustomerId || _state.value.receptionDevices.none { it.id == device.id })) return
        _state.update { it.copy(receiveExistingDeviceId = device?.id, receiveBrand = device?.brand.orEmpty(), receiveModel = device?.model.orEmpty(), error = null) }
    }

    fun toggleReceptionCustomerEditor() = _state.update { it.copy(receptionCustomerEditor = !it.receptionCustomerEditor, error = null) }

    fun searchReceptionCustomers(query: String) {
        _state.update { it.copy(receptionCustomerQuery = query) }
        receptionSearchJob?.cancel()
        receptionSearchJob = shopRequests.launch {
            delay(350)
            try {
                val result = client.api.customers(query = query.ifBlank { null }, take = 50).requireData()
                if (_state.value.receptionCustomerQuery == query) _state.update { it.copy(customers = result) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                if (_state.value.receptionCustomerQuery == query) _state.update { it.copy(error = error.message ?: "No se pudieron buscar clientes.") }
            }
        }
    }

    fun receptionNext() {
        _state.update { state ->
        when {
            state.busy -> state
            state.receptionStep == 0 && state.receiveCustomerId != null -> state.copy(receptionStep = 1, error = null)
            state.receptionStep == 1 && state.receiveBrand.trim().length >= 2 && state.receiveModel.trim().length >= 2 && state.receiveIssue.trim().length >= 5 -> state.copy(receptionStep = 2, error = null)
            else -> state
        }
        }
        saveReceptionDraft()
    }

    private fun saveReceptionDraft() {
        val state = _state.value
        val user = state.account?.user ?: return
        val draft = client.session.pendingReception() ?: return
        if (draft.userId != user.id || draft.shopId != user.shopId || draft.deviceRequestStarted || draft.orderRequestStarted) return
        client.session.savePendingReception(draft.copy(customerId = state.receiveCustomerId.orEmpty(), brand = state.receiveBrand.trim(), model = state.receiveModel.trim(), issue = state.receiveIssue.trim(), notes = state.receiveNotes.trim().ifBlank { null }, powersOn = state.receivePowersOn, selectedExistingDeviceId = state.receiveExistingDeviceId))
    }

    fun receptionBack() {
        if (_state.value.busy) return
        saveReceptionDraft()
        _state.update { if (it.receptionStep > 0) it.copy(receptionStep = it.receptionStep - 1) else it.copy(receivingOrder = false, error = null) }
    }

    fun selectReportPeriod(days: Int) {
        require(days in setOf(1, 7, 30))
        _state.update { it.copy(reportDays = days, revenueReport = null, repairTimesReport = null, quoteStatsReport = null) }
        loadReports()
    }

    init { restoreSession() }

    fun onEmail(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPassword(value: String) = _state.update { it.copy(password = value, error = null) }
    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(400)
            when (_state.value.currentSection) {
                FixiSection.Orders -> if (_state.value.showOrderBoard) loadOrderBoard() else searchOrders()
                FixiSection.Customers -> loadCustomers()
                FixiSection.Inventory -> loadInventory()
                else -> Unit
            }
        }
    }
    fun onTechnicianSelected(id: String?) = _state.update { it.copy(selectedTechnicianId = id) }
    fun onNewOrderNote(value: String) = _state.update { it.copy(newOrderNote = value, error = null) }
    fun onQuoteDescription(value: String) = _state.update { it.copy(quoteDescription = value, error = null) }
    fun onQuotePrice(value: String) = _state.update { it.copy(quotePrice = value, error = null) }
    fun onQuoteKind(value: String) = _state.update { it.copy(quoteKind = value, error = null) }
    fun onPaymentAmount(value: String) = _state.update { it.copy(paymentAmount = value, error = null) }
    fun onPaymentMethod(value: String) = _state.update { it.copy(paymentMethod = value, error = null) }
    fun onPaymentReference(value: String) = _state.update { it.copy(paymentReference = value, error = null) }
    fun onOrderIssueDraft(value: String) = _state.update { it.copy(orderIssueDraft = value, error = null) }
    fun onOrderNotesDraft(value: String) = _state.update { it.copy(orderNotesDraft = value, error = null) }
    fun onOrderWarrantyDaysDraft(value: String) = _state.update { it.copy(orderWarrantyDaysDraft = value, error = null) }
    fun onWarrantyClaimDescription(value: String) = _state.update { it.copy(warrantyClaimDescription = value, error = null) }
    fun onWarrantyClaimNotes(value: String) = _state.update { it.copy(warrantyClaimNotes = value, error = null) }
    fun beginOrderEdit() {
        val order = _state.value.selectedOrder ?: return
        _state.update { it.copy(editingOrder = true, orderIssueDraft = order.issueDescription, orderNotesDraft = order.notes.orEmpty(), orderWarrantyDaysDraft = order.warrantyDays?.toString().orEmpty()) }
    }
    fun cancelOrderEdit() = _state.update { it.copy(editingOrder = false, error = null) }
    fun toggleWarrantyClaimEditor() = _state.update { it.copy(warrantyClaimEditorVisible = !it.warrantyClaimEditorVisible, error = null) }
    fun toggleQuoteEditor() = _state.update { it.copy(quoteEditorVisible = !it.quoteEditorVisible, error = null) }
    fun togglePaymentEditor() = _state.update { it.copy(paymentEditorVisible = !it.paymentEditorVisible, error = null) }
    fun toggleOrderBoard() {
        val show = !_state.value.showOrderBoard
        _state.update { it.copy(showOrderBoard = show) }
        if (show) loadOrderBoard()
    }
    fun loadOrderBoard() = execute {
        val isTech = _state.value.account?.user?.role == "Tech"
        val board = client.api.orderBoard(_state.value.query.ifBlank { null }, mine = if (isTech) true else null).requireData()
        _state.update { it.copy(orderBoard = board, busy = false, error = null) }
    }
    fun onCustomerName(value: String) = _state.update { it.copy(customerName = value, error = null) }
    fun onCustomerPhone(value: String) = _state.update { it.copy(customerPhone = value, error = null) }
    fun onCustomerEmail(value: String) = _state.update { it.copy(customerEmail = value, error = null) }
    fun onCustomerAddress(value: String) = _state.update { it.copy(customerAddress = value, error = null) }
    fun onCustomerNotes(value: String) = _state.update { it.copy(customerNotes = value, error = null) }
    fun onReceiveCustomer(id: String) = _state.update { if (it.receiveCreatedDeviceId != null) it.copy(error = "El equipo ya se registró para otro cliente y no se puede cambiar.") else it.copy(receiveCustomerId = id, receiveExistingDeviceId = null, receptionDevices = emptyList(), error = null) }
    fun onReceiveBrand(value: String) = _state.update { if (it.receiveCreatedDeviceId != null) it.copy(error = "El equipo ya se registró. No cambies sus datos mientras se recupera la orden.") else it.copy(receiveBrand = value, error = null) }
    fun onReceiveModel(value: String) = _state.update { if (it.receiveCreatedDeviceId != null) it.copy(error = "El equipo ya se registró. No cambies sus datos mientras se recupera la orden.") else it.copy(receiveModel = value, error = null) }
    fun onReceiveIssue(value: String) = _state.update { it.copy(receiveIssue = value, error = null) }
    fun onReceiveNotes(value: String) = _state.update { it.copy(receiveNotes = value, error = null) }
    fun onReceivePowersOn(value: Boolean?) = _state.update { it.copy(receivePowersOn = value, error = null) }
    fun startReception() = execute {
        searchDebounceJob?.cancel()
        receptionSearchJob?.cancel()
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para recibir equipos." }
        var customerList = client.api.customers(take = 50).requireData()
        val user = requireNotNull(_state.value.account?.user) { "No hay una sesión de taller activa." }
        val saved = client.session.pendingReception()
        require(saved == null || (saved.userId == user.id && saved.shopId == user.shopId)) {
            "Hay una recepción pendiente de otro usuario o taller. Regresa a ese taller para recuperarla antes de iniciar otra."
        }
        val pending = saved ?: PendingReception(
            userId = user.id,
            shopId = user.shopId,
            customerId = "",
            brand = "",
            model = "",
            issue = "",
            idempotencyKey = java.util.UUID.randomUUID().toString(),
        ).also(client.session::savePendingReception)
        if (pending.customerId.isNotBlank() && customerList.none { it.id == pending.customerId }) {
            customerList = listOf(client.api.customer(pending.customerId).requireData()) + customerList
        }
        _state.update { it.copy(
            customers = customerList,
            receivingOrder = true,
            receptionStep = if (pending.deviceRequestStarted || pending.orderRequestStarted) 2 else 0,
            receptionCustomerQuery = "",
            receptionCustomerEditor = false,
            receptionDevices = emptyList(),
            receiveExistingDeviceId = pending.selectedExistingDeviceId,
            receiveCustomerId = pending.customerId.ifBlank { null },
            receiveBrand = pending.brand,
            receiveModel = pending.model,
            receiveIssue = pending.issue,
            receiveNotes = pending.notes.orEmpty(),
            receivePowersOn = pending.powersOn,
            receiveCreatedDeviceId = pending.deviceId,
            receiveIdempotencyKey = pending.idempotencyKey,
            receiveDeviceOutcomeUncertain = deviceRetryDecision(pending.deviceId, pending.deviceRequestStarted) == DeviceRetryDecision.BLOCK_AMBIGUOUS,
            receiveOrderRequestStarted = pending.orderRequestStarted,
            receiveOrderId = pending.orderId,
            busy = false,
        ) }
    }
    fun cancelReception() = _state.update { it.copy(receivingOrder = false, error = null) }
    fun submitReception() {
        Log.i("FixiReception", "submit callback received scopeActive=${shopRequestsJob.isActive}")
        receiveOrder()
    }

    fun receiveOrder(): Job {
        receptionTrace("scheduled scopeActive=${shopRequestsJob.isActive}")
        return execute {
        receptionTrace("started")
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para recibir equipos." }
        val state = _state.value
        val user = requireNotNull(state.account?.user)
        val customerId = requireNotNull(state.receiveCustomerId) { "Selecciona un cliente." }
        var pending = requireNotNull(client.session.pendingReception()) { "La recepción local expiró. Inicia nuevamente." }
        receptionTrace("pending-loaded")
        require(pending.userId == user.id && pending.shopId == user.shopId) { "La recepción pertenece a otro usuario o taller." }
        if (pending.deviceId == null && !pending.deviceRequestStarted && state.receiveExistingDeviceId != null) {
            require(state.receptionDevices.any { it.id == state.receiveExistingDeviceId && it.customerId == customerId }) { "El equipo no pertenece al cliente seleccionado." }
            pending = pending.copy(deviceId = state.receiveExistingDeviceId)
            _state.update { it.copy(receiveCreatedDeviceId = state.receiveExistingDeviceId) }
        }
        val decision = deviceRetryDecision(pending.deviceId, pending.deviceRequestStarted)
        require(decision != DeviceRetryDecision.BLOCK_AMBIGUOUS) {
            "No se puede reenviar la creación del equipo: el servidor pudo haberlo guardado. Verifica el equipo en Fixi Web y solicita recuperación antes de continuar."
        }
        val editedIssue = state.receiveIssue.trim()
        val editedNotes = state.receiveNotes.trim().ifBlank { null }
        if (pending.orderRequestStarted && pending.orderId == null) {
            require(pending.issue == editedIssue && pending.notes == editedNotes) {
                "La orden tiene un envío de resultado incierto; conserva los mismos datos para reintentar con la clave original."
            }
            require(canRetryOrderWithStoredKey(true, pending.orderRequestStartedAtEpochMillis, System.currentTimeMillis())) {
                "La clave de reintento de la orden superó las 24 horas del backend. Verifica la orden en Fixi Web antes de intentar otra recepción."
            }
        }
        pending = pending.copy(
            customerId = customerId,
            brand = state.receiveBrand.trim(),
            model = state.receiveModel.trim(),
            issue = editedIssue,
            notes = editedNotes,
            powersOn = state.receivePowersOn,
        )
        client.session.savePendingReception(pending)
        receptionTrace("pending-saved")
        val deviceId = if (decision == DeviceRetryDecision.REUSE_CONFIRMED) requireNotNull(pending.deviceId) else {
            // Persist before the request. If the process/network dies after server commit but before response,
            // do not send POST /devices again because that endpoint has no idempotency support yet.
            pending = pending.copy(deviceRequestStarted = true)
            client.session.savePendingReception(pending)
            receptionTrace("device-request-started")
            val created = try {
                client.api.createDevice(DeviceCreateRequest(customerId, pending.brand, pending.model)).requireData()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update { it.copy(receiveDeviceOutcomeUncertain = true) }
                throw error
            }
            pending = pending.copy(deviceId = created.id)
            client.session.savePendingReception(pending)
            receptionTrace("device-response-received")
            _state.update { it.copy(receiveCreatedDeviceId = created.id, receiveDeviceOutcomeUncertain = false) }
            created.id
        }
        val idempotencyKey = pending.idempotencyKey
        val order = pending.orderId?.let { client.api.order(it).requireData() } ?: run {
            if (!pending.orderRequestStarted) {
                pending = pending.copy(orderRequestStarted = true, orderRequestStartedAtEpochMillis = System.currentTimeMillis())
                client.session.savePendingReception(pending)
                _state.update { it.copy(receiveOrderRequestStarted = true) }
            receptionTrace("order-request-started")
            }
            require(canRetryOrderWithStoredKey(true, pending.orderRequestStartedAtEpochMillis, System.currentTimeMillis())) {
                "La clave de reintento de la orden superó las 24 horas del backend. Verifica la orden en Fixi Web antes de intentar otra recepción."
            }
            client.api.createOrder(idempotencyKey, RepairOrderCreateRequest(customerId, deviceId, pending.issue, pending.notes)).requireData()
                .also { savedOrder ->
                    receptionTrace("order-response-received")
                    pending = pending.copy(orderId = savedOrder.id)
                    client.session.savePendingReception(pending)
                    _state.update { it.copy(receiveOrderId = savedOrder.id) }
                }
        }
        val checklistSaved = try {
            client.api.saveReceptionChecklist(order.id, ReceptionChecklistRequest(powersOn = _state.value.receivePowersOn)).requireData()
            receptionTrace("checklist-saved")
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            false
        }
        if (checklistSaved) client.session.clearPendingReception()
        _state.update { it.copy(receivingOrder = false, receiveIdempotencyKey = null, receiveOrderRequestStarted = if (checklistSaved) false else true, receiveOrderId = if (checklistSaved) null else order.id, selectedOrder = order, busy = false, error = if (checklistSaved) null else "La orden ${order.code} se creó, pero no se pudo guardar el estado físico del equipo.", orders = listOf(order) + it.orders) }
        runCatching { refreshListAndSummary() }
        }
    }

    private fun receptionTrace(stage: String) {
        if (BuildConfig.DEBUG) Log.d("FixiReception", stage)
    }
    fun selectSection(section: FixiSection) {
        _state.update {
            it.copy(
                currentSection = section,
                error = null,
                reportsVisible = section == FixiSection.Reports,
                purchasingVisible = false,
                cashVisible = false,
                posVisible = false,
            )
        }
        when (section) {
            FixiSection.Home -> loadWorkspace()
            FixiSection.Reports -> loadReports()
            FixiSection.Orders -> if (_state.value.showOrderBoard) loadOrderBoard() else searchOrders()
            FixiSection.Catalogs -> Unit
            FixiSection.Notifications -> loadNotifications()
            FixiSection.Settings -> loadShopSettings()
            FixiSection.Customers -> loadCustomers()
            FixiSection.Inventory -> loadInventory()
            FixiSection.More -> Unit
        }
    }

    fun openReports() {
        _state.update { it.copy(currentSection = FixiSection.Reports, reportsVisible = true, error = null) }
        loadReports()
    }

    fun closeReports() {
        _state.update { it.copy(currentSection = FixiSection.Home, reportsVisible = false, error = null) }
        loadWorkspace()
    }

    fun loadNotifications() = execute {
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para consultar mensajes." }
        val items = client.api.notifications().requireData()
        _state.update { it.copy(notifications = items, notificationsLoaded = true, busy = false, error = null) }
    }

    fun retryNotification(id: String) = execute {
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para gestionar mensajes." }
        client.api.retryNotification(id).requireData()
        val items = client.api.notifications().requireData()
        _state.update { it.copy(notifications = items, notificationsLoaded = true, busy = false, error = null) }
    }

    fun cancelNotification(id: String) = execute {
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para gestionar mensajes." }
        client.api.cancelNotification(id).requireData()
        val items = client.api.notifications().requireData()
        _state.update { it.copy(notifications = items, notificationsLoaded = true, busy = false, error = null) }
    }

    fun loadShopSettings() = execute {
        val settings = client.api.shopSettings().requireData()
        _state.update { it.copy(shopSettings = settings, busy = false, error = null) }
    }

    fun openPurchasing() {
        _state.update { it.copy(purchasingVisible = true, error = null) }
        loadPurchasing()
    }

    fun closePurchasing() = _state.update { it.copy(purchasingVisible = false, error = null) }

    fun openCashRegister() {
        _state.update { it.copy(cashVisible = true, posVisible = false, error = null) }
        loadCashRegister()
    }

    fun closeCashRegisterScreen() = _state.update { it.copy(cashVisible = false, error = null) }
    fun onCashOpeningAmount(value: String) = _state.update { it.copy(cashOpeningAmount = value, error = null) }
    fun onCashCurrency(value: String) = _state.update { it.copy(cashCurrency = value.uppercase().take(3), error = null) }
    fun onCashNotes(value: String) = _state.update { it.copy(cashNotes = value, error = null) }
    fun onCashMovementAmount(value: String) = _state.update { it.copy(cashMovementAmount = value, error = null) }
    fun onCashMovementType(value: String) = _state.update { it.copy(cashMovementType = value, error = null) }
    fun onCashMovementMethod(value: String) = _state.update { it.copy(cashMovementMethod = value, error = null) }
    fun onCashMovementDescription(value: String) = _state.update { it.copy(cashMovementDescription = value, error = null) }
    fun onCashMovementCategory(value: String) = _state.update { it.copy(cashMovementCategory = value, error = null) }
    fun onCashClosingCount(value: String) = _state.update { it.copy(cashClosingCount = value, error = null) }
    fun onCashClosingNotes(value: String) = _state.update { it.copy(cashClosingNotes = value, error = null) }

    fun openPos() {
        _state.update { it.copy(posVisible = true, error = null, posLastSale = null) }
        loadPos()
    }
    fun closePos() = _state.update { it.copy(posVisible = false, error = null) }
    fun onPosSearch(value: String) {
        _state.update { it.copy(posSearch = value, error = null) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(350)
            if (_state.value.posVisible && _state.value.posPendingSale == null) searchPosCatalog()
        }
    }
    fun onPosCurrency(value: String) = _state.update { it.copy(posCurrency = value.uppercase().take(3), error = null) }
    fun onPosCustomer(value: String?) = _state.update { it.copy(posCustomerId = value, error = null) }
    fun onPosPaymentMethod(value: String) = _state.update { it.copy(posPaymentMethod = value, error = null) }
    fun onPosPaymentReference(value: String) = _state.update { it.copy(posPaymentReference = value, error = null) }

    fun loadPos() = execute {
        val account = requireNotNull(_state.value.account)
        require("sales" in account.permissions) { "Tu usuario no tiene permiso para usar el punto de venta." }
        val catalog = client.api.salesCatalog(take = 60).requireData()
        val customers = client.api.customers(take = 100).requireData()
        val cashSession = client.api.currentCashSession().requireNullableData()
        val pending = client.session.pendingPosSale()?.takeIf { it.userId == account.user.id && it.shopId == account.user.shopId }
        val cart = pending?.body?.lines.orEmpty().mapNotNull { line ->
            val itemId = line.inventoryItemId ?: return@mapNotNull null
            val item = catalog.firstOrNull { it.id == itemId } ?: PosCatalogItem(itemId, "", name = line.description ?: "Artículo", salePrice = line.unitPrice, currency = pending?.body?.currency ?: _state.value.posCurrency, trackStock = false, available = 0)
            PosCartLine(item, line.quantity)
        }
        _state.update { it.copy(posVisible = true, posCatalog = catalog, posCustomers = customers, cashSession = cashSession, posPendingSale = pending, posCart = cart, posCurrency = pending?.body?.currency ?: it.posCurrency, posCustomerId = pending?.body?.customerId ?: it.posCustomerId, posPaymentMethod = pending?.body?.payments?.firstOrNull()?.method ?: it.posPaymentMethod, posPaymentReference = pending?.body?.payments?.firstOrNull()?.reference.orEmpty(), busy = false, error = null) }
    }

    fun searchPosCatalog() = execute {
        val result = client.api.salesCatalog(query = _state.value.posSearch.ifBlank { null }, take = 60).requireData()
        _state.update { it.copy(posCatalog = result, busy = false, error = null) }
    }

    fun addPosItem(item: PosCatalogItem) = _state.update { current ->
        if (current.posPendingSale != null) return@update current.copy(error = "Primero recupera el cobro pendiente.")
        if (item.salePrice == null) return@update current.copy(error = "El artículo no tiene precio de venta configurado en RepairShop.")
        val currency = current.posCurrency.ifBlank { item.currency.orEmpty() }
        if (item.currency != null && currency.isNotBlank() && item.currency != currency) return@update current.copy(error = "El carrito debe usar una sola moneda.")
        val existing = current.posCart.firstOrNull { it.item.id == item.id }
        val nextQuantity = (existing?.quantity ?: 0) + 1
        if (item.trackStock && nextQuantity > item.available) return@update current.copy(error = "Existencia insuficiente. Disponible: ${item.available}.")
        val next = if (existing == null) current.posCart + PosCartLine(item, 1) else current.posCart.map { if (it.item.id == item.id) it.copy(quantity = nextQuantity) else it }
        current.copy(posCurrency = currency, posCart = next, error = null)
    }

    fun changePosQuantity(itemId: String, quantity: Int) = _state.update { current ->
        if (current.posPendingSale != null) return@update current
        val line = current.posCart.firstOrNull { it.item.id == itemId } ?: return@update current
        if (quantity <= 0) current.copy(posCart = current.posCart.filterNot { it.item.id == itemId })
        else if (line.item.trackStock && quantity > line.item.available) current.copy(error = "Existencia insuficiente. Disponible: ${line.item.available}.")
        else current.copy(posCart = current.posCart.map { if (it.item.id == itemId) it.copy(quantity = quantity) else it }, error = null)
    }

    fun checkoutPos() = execute { posMutex.withLock {
        val account = requireNotNull(_state.value.account)
        require("sales" in account.permissions) { "Tu usuario no tiene permiso para cobrar ventas." }
        val existing = client.session.pendingPosSale()
        val pending = when {
            existing == null -> {
                val current = _state.value
                require(current.posCart.isNotEmpty()) { "Agrega al menos un producto al carrito." }
                val currency = current.posCurrency.ifBlank { current.posCart.first().item.currency.orEmpty() }
                require(currency.length == 3) { "Los productos deben tener una moneda de venta configurada." }
                require(current.posCart.all { it.item.salePrice != null && (it.item.currency == null || it.item.currency == currency) }) { "El carrito contiene artículos sin precio o en otra moneda." }
                val total = current.posCart.sumOf { it.quantity * requireNotNull(it.item.salePrice) }
                require(total > 0) { "El total de la venta debe ser mayor que cero." }
                val method = current.posPaymentMethod
                require(method in setOf("Cash", "Transfer", "Card", "MercadoPago", "Other")) { "Selecciona un medio de pago válido." }
                val body = CreateSaleRequest(
                    lines = current.posCart.map { SaleLineRequest(it.item.id, quantity = it.quantity, unitPrice = it.item.salePrice) },
                    payments = listOf(SalePaymentRequest(method, total, current.posPaymentReference.trim().ifBlank { null })),
                    customerId = current.posCustomerId,
                    currency = currency,
                )
                PendingPosSale(account.user.id, account.user.shopId, body, java.util.UUID.randomUUID().toString(), System.currentTimeMillis())
            }
            existing.userId != account.user.id || existing.shopId != account.user.shopId -> error("Hay un cobro pendiente de otra cuenta o sucursal. Recupera esa operación antes de cobrar otra venta.")
            System.currentTimeMillis() - existing.startedAtEpochMillis >= ORDER_IDEMPOTENCY_WINDOW_MILLIS -> error("La clave de cobro superó 24 horas. Verifica las ventas en Fixi Web antes de volver a enviar.")
            else -> existing
        }
        client.session.savePendingPosSale(pending)
        val sale = try {
            client.api.createSale(pending.idempotencyKey, pending.body).requireData()
        } catch (error: ApiException) {
            if (error.statusCode in setOf(400, 403, 404, 422)) client.session.clearPendingPosSale()
            throw error
        }
        client.session.clearPendingPosSale()
        val catalog = client.api.salesCatalog(take = 60).requireData()
        _state.update { it.copy(posPendingSale = null, posLastSale = sale, posCart = emptyList(), posPaymentReference = "", posCatalog = catalog, busy = false, error = null) }
    } }

    fun loadCashRegister() = execute {
        require("sales" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para consultar caja." }
        val session = client.api.currentCashSession().requireNullableData()
        val account = requireNotNull(_state.value.account)
        val pending = client.session.pendingCashOperation()?.takeIf { it.userId == account.user.id && it.shopId == account.user.shopId }
        _state.update { it.copy(
            cashVisible = true,
            cashSession = session,
            cashCurrency = session?.currency ?: pending?.currency ?: it.cashCurrency,
            cashClosingCount = if (pending?.action == "close") pending.amount.toString() else session?.countedCash?.toString().orEmpty(),
            cashOpeningAmount = if (pending?.action == "open") pending.amount.toString() else it.cashOpeningAmount,
            cashNotes = if (pending?.action == "open") pending.notes.orEmpty() else it.cashNotes,
            cashMovementAmount = if (pending?.action == "movement") pending.amount.toString() else it.cashMovementAmount,
            cashMovementType = pending?.type ?: it.cashMovementType,
            cashMovementMethod = pending?.method ?: it.cashMovementMethod,
            cashMovementDescription = pending?.description ?: it.cashMovementDescription,
            cashMovementCategory = pending?.category.orEmpty().ifBlank { it.cashMovementCategory },
            cashClosingNotes = if (pending?.action == "close") pending.notes.orEmpty() else it.cashClosingNotes,
            busy = false,
            error = null,
        ) }
    }

    fun openCashSession() = execute {
        val account = requireNotNull(_state.value.account)
        require("sales" in account.permissions) { "Tu usuario no tiene permiso para abrir caja." }
        val amount = _state.value.cashOpeningAmount.trim().replace(',', '.').toDoubleOrNull()
        val currency = _state.value.cashCurrency.trim()
        require(amount != null && amount >= 0.0) { "Captura un fondo inicial válido." }
        require(currency.length == 3) { "Captura la moneda de tres letras usada por la sucursal." }
        val notes = _state.value.cashNotes.trim().ifBlank { null }
        val pending = prepareCashOperation(account, "open", null, amount, currency, null, null, null, null, notes)
        val session = client.api.openCashSession(pending.idempotencyKey, OpenCashSessionRequest(amount, currency, notes)).requireData()
        client.session.clearPendingCashOperation()
        _state.update { it.copy(cashSession = session, cashOpeningAmount = "", cashNotes = "", busy = false, error = null) }
    }

    fun addCashMovement() = execute {
        val account = requireNotNull(_state.value.account)
        val session = requireNotNull(_state.value.cashSession) { "No hay una caja abierta." }
        require("sales" in account.permissions) { "Tu usuario no tiene permiso para registrar movimientos de caja." }
        val amount = _state.value.cashMovementAmount.trim().replace(',', '.').toDoubleOrNull()
        val type = _state.value.cashMovementType
        val method = _state.value.cashMovementMethod
        val description = _state.value.cashMovementDescription.trim()
        val category = _state.value.cashMovementCategory.trim().ifBlank { null }
        require(amount != null && amount > 0.0) { "Captura un monto mayor que cero." }
        require(type in setOf("Income", "Expense", "Withdrawal")) { "Selecciona ingreso, egreso o retiro." }
        require(method in setOf("Cash", "Transfer", "Card", "MercadoPago", "Other")) { "Selecciona un medio de pago válido." }
        require(description.length >= 2) { "Describe el movimiento." }
        val pending = prepareCashOperation(account, "movement", session.id, amount, session.currency, type, method, description, category, null)
        client.api.addCashMovement(pending.idempotencyKey, AddCashMovementRequest(type, amount, method, session.currency, description, category)).requireData()
        client.session.clearPendingCashOperation()
        val updated = client.api.currentCashSession().requireNullableData()
        _state.update { it.copy(cashSession = updated, cashMovementAmount = "", cashMovementDescription = "", cashMovementCategory = "", busy = false, error = null) }
    }

    fun closeCashSession() = execute {
        val account = requireNotNull(_state.value.account)
        val session = requireNotNull(_state.value.cashSession) { "No hay una caja abierta." }
        require("sales" in account.permissions) { "Tu usuario no tiene permiso para cerrar caja." }
        val amount = _state.value.cashClosingCount.trim().replace(',', '.').toDoubleOrNull()
        require(amount != null && amount >= 0.0) { "Captura el efectivo contado." }
        val notes = _state.value.cashClosingNotes.trim().ifBlank { null }
        val pending = prepareCashOperation(account, "close", session.id, amount, session.currency, null, null, null, null, notes)
        val closed = client.api.closeCashSession(pending.idempotencyKey, CloseCashSessionRequest(amount, notes = notes)).requireData()
        client.session.clearPendingCashOperation()
        _state.update { it.copy(cashSession = closed, cashClosingNotes = "", busy = false, error = null) }
    }

    @Synchronized
    private fun prepareCashOperation(account: LoginResponse, action: String, sessionId: String?, amount: Double, currency: String?, type: String?, method: String?, description: String?, category: String?, notes: String?): PendingCashOperation {
        val existing = client.session.pendingCashOperation()
        val pending = when {
            existing == null -> PendingCashOperation(action, account.user.id, account.user.shopId, sessionId, amount, currency, type, method, description, category, notes, java.util.UUID.randomUUID().toString(), System.currentTimeMillis())
            existing.userId != account.user.id || existing.shopId != account.user.shopId || existing.action != action || existing.sessionId != sessionId -> error("Hay una operación de caja de resultado incierto. Verifica la caja en Fixi Web antes de empezar otra.")
            existing.amount != amount || existing.currency != currency || existing.type != type || existing.method != method || existing.description != description || existing.category != category || existing.notes != notes -> error("La operación de caja tiene resultado incierto. Conserva los mismos datos y reintenta con la clave original.")
            System.currentTimeMillis() - existing.startedAtEpochMillis >= ORDER_IDEMPOTENCY_WINDOW_MILLIS -> error("La clave de caja superó 24 horas. Verifica los movimientos en Fixi Web antes de volver a enviar.")
            else -> existing
        }
        client.session.savePendingCashOperation(pending)
        return pending
    }

    fun loadPurchasing() = execute {
        require("inventory.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para consultar compras y proveedores." }
        val suppliers = client.api.suppliers(take = 100).requireData()
        val purchaseOrders = client.api.purchaseOrders(take = 50).requireData()
        val user = requireNotNull(_state.value.account?.user)
        val pending = client.session.pendingPurchaseReceipt()?.takeIf { it.userId == user.id && it.shopId == user.shopId }
        val quantities = pending?.lines?.associate { it.lineId to it.quantity.toString() }.orEmpty()
        _state.update { it.copy(purchasingVisible = true, suppliers = suppliers, purchaseOrders = purchaseOrders, purchaseReceiptQuantities = quantities, busy = false, error = null) }
    }

    fun onPurchaseReceiptQuantity(lineId: String, quantity: String) = _state.update {
        it.copy(purchaseReceiptQuantities = it.purchaseReceiptQuantities + (lineId to quantity), error = null)
    }

    fun markPurchaseOrdered(orderId: String) = execute {
        require("inventory.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para gestionar compras." }
        client.api.markPurchaseOrderOrdered(orderId).requireData()
        val orders = client.api.purchaseOrders(take = 50).requireData()
        _state.update { it.copy(purchaseOrders = orders, busy = false, error = null) }
    }

    fun receivePurchaseGoods(order: PurchaseOrder) = execute { stockReceiptMutex.withLock {
        val account = requireNotNull(_state.value.account)
        require("inventory.manage" in account.permissions) { "Tu usuario no tiene permiso para recibir mercancía." }
        val lines = order.lines.mapNotNull { line ->
            val input = _state.value.purchaseReceiptQuantities[line.id]?.trim()?.toIntOrNull() ?: 0
            if (input == 0) null else {
                require(input > 0 && input <= line.quantity - line.receivedQuantity) { "La cantidad recibida excede lo pendiente para ${line.description}." }
                ReceivePurchaseOrderLine(line.id, input)
            }
        }
        require(lines.isNotEmpty()) { "Captura la cantidad recibida en al menos una línea." }
        val existing = client.session.pendingPurchaseReceipt()
        val pending = when {
            existing == null -> PendingPurchaseReceipt(account.user.id, account.user.shopId, order.id, lines, java.util.UUID.randomUUID().toString(), System.currentTimeMillis())
            existing.userId != account.user.id || existing.shopId != account.user.shopId || existing.orderId != order.id -> error("Hay una recepción de compra pendiente de otra sucursal o compra. Recupera esa operación antes de continuar.")
            existing.lines != lines -> error("La respuesta de una recepción es incierta. Conserva las mismas cantidades para reintentar con la clave original.")
            System.currentTimeMillis() - existing.startedAtEpochMillis >= ORDER_IDEMPOTENCY_WINDOW_MILLIS -> error("La clave de recepción superó 24 horas. Verifica la compra en Fixi Web antes de volver a enviar.")
            else -> existing
        }
        client.session.savePendingPurchaseReceipt(pending)
        client.api.receivePurchaseOrder(order.id, pending.idempotencyKey, ReceivePurchaseOrderRequest(pending.lines)).requireData()
        client.session.clearPendingPurchaseReceipt()
        val orders = client.api.purchaseOrders(take = 50).requireData()
        _state.update { it.copy(purchaseOrders = orders, purchaseReceiptQuantities = emptyMap(), busy = false, error = null) }
    } }

    fun loadReports() = execute {
        require("reports" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para consultar reportes." }
        val to = java.time.Instant.now().toString()
        val from = java.time.Instant.now().minus(java.time.Duration.ofDays(_state.value.reportDays.toLong())).toString()
        val revenue = client.api.revenueReport(from, to).requireData()
        val repairs = client.api.repairTimesReport(from, to).requireData()
        val quotes = client.api.quoteStatsReport(from, to).requireData()
        _state.update { it.copy(reportsVisible = true, revenueReport = revenue, repairTimesReport = repairs, quoteStatsReport = quotes, busy = false, error = null) }
    }

    fun loadCustomers() = execute {
        val result = client.api.customers(query = _state.value.query.ifBlank { null }).requireData()
        _state.update { it.copy(customers = result, customersHasMore = result.size >= 50, busy = false, error = null) }
    }

    fun loadMoreCustomers() = execute {
        val current = _state.value.customers
        val result = client.api.customers(query = _state.value.query.ifBlank { null }, skip = current.size).requireData()
        _state.update { it.copy(customers = (current + result).distinctBy(Customer::id), customersHasMore = result.size >= 50, busy = false, error = null) }
    }

    fun loadInventory() = execute {
        val result = client.api.inventory(query = _state.value.query.ifBlank { null }).requireData()
        val account = requireNotNull(_state.value.account)
        val pending = client.session.pendingInventoryAdjustment()?.takeIf { it.userId == account.user.id && it.shopId == account.user.shopId }
        val recoveryItem = pending?.let { client.api.inventoryItem(it.itemId).requireData() }
        val history = recoveryItem?.let { client.api.inventoryAdjustments(it.id).requireData() }.orEmpty()
        _state.update { it.copy(inventory = result, inventoryHasMore = result.size >= 50, inventoryAdjustmentItem = recoveryItem, inventoryAdjustments = history, inventoryAdjustmentType = pending?.type ?: it.inventoryAdjustmentType, inventoryAdjustmentDelta = pending?.deltaQuantity?.toString().orEmpty().ifBlank { it.inventoryAdjustmentDelta }, inventoryAdjustmentReason = pending?.reason.orEmpty().ifBlank { it.inventoryAdjustmentReason }, busy = false, error = null) }
    }

    fun loadMoreInventory() = execute {
        val current = _state.value.inventory
        val result = client.api.inventory(query = _state.value.query.ifBlank { null }, skip = current.size).requireData()
        _state.update { it.copy(inventory = (current + result).distinctBy(InventoryItem::id), inventoryHasMore = result.size >= 50, busy = false, error = null) }
    }

    fun openInventoryItem(item: InventoryItem) = execute {
        val history = client.api.inventoryAdjustments(item.id).requireData()
        _state.update { it.copy(inventoryAdjustmentItem = item, inventoryAdjustments = history, inventoryAdjustmentDelta = "", inventoryAdjustmentReason = "", busy = false, error = null) }
    }
    fun closeInventoryItem() = _state.update { it.copy(inventoryAdjustmentItem = null, inventoryAdjustments = emptyList(), error = null) }
    fun onInventoryAdjustmentType(value: String) = _state.update { it.copy(inventoryAdjustmentType = value, error = null) }
    fun onInventoryAdjustmentDelta(value: String) = _state.update { it.copy(inventoryAdjustmentDelta = value, error = null) }
    fun onInventoryAdjustmentReason(value: String) = _state.update { it.copy(inventoryAdjustmentReason = value, error = null) }
    fun submitInventoryAdjustment() = execute { inventoryAdjustmentMutex.withLock {
        val account = requireNotNull(_state.value.account)
        val item = requireNotNull(_state.value.inventoryAdjustmentItem)
        require("inventory.manage" in account.permissions) { "Tu usuario no tiene permiso para ajustar inventario." }
        require(item.trackStock) { "Este artículo no controla existencias." }
        val delta = _state.value.inventoryAdjustmentDelta.trim().toIntOrNull()
        val type = _state.value.inventoryAdjustmentType
        val reason = _state.value.inventoryAdjustmentReason.trim().ifBlank { null }
        require(delta != null && delta != 0) { "El ajuste debe ser un entero distinto de cero." }
        require(type in setOf("Manual", "Purchase", "Correction", "Return")) { "Ese tipo de movimiento se genera desde otro flujo." }
        val existing = client.session.pendingInventoryAdjustment()
        val pending = when {
            existing == null -> PendingInventoryAdjustment(account.user.id, account.user.shopId, item.id, type, delta, reason, java.util.UUID.randomUUID().toString(), System.currentTimeMillis())
            existing.userId != account.user.id || existing.shopId != account.user.shopId || existing.itemId != item.id -> error("Hay un ajuste de resultado incierto para otro artículo o sucursal. Verifica el historial antes de iniciar otro.")
            existing.type != type || existing.deltaQuantity != delta || existing.reason != reason -> error("El ajuste tiene respuesta incierta. Conserva el mismo tipo, cantidad y motivo para reintentar con la clave original.")
            System.currentTimeMillis() - existing.startedAtEpochMillis >= ORDER_IDEMPOTENCY_WINDOW_MILLIS -> error("La clave del ajuste superó 24 horas. Verifica el historial del artículo en Fixi Web antes de volver a enviar.")
            else -> existing
        }
        client.session.savePendingInventoryAdjustment(pending)
        val updated = client.api.adjustInventory(item.id, pending.idempotencyKey, CreateInventoryAdjustmentRequest(type, delta, reason)).requireData()
        client.session.clearPendingInventoryAdjustment()
        val history = client.api.inventoryAdjustments(item.id).requireData()
        _state.update { it.copy(inventoryAdjustmentItem = updated, inventory = it.inventory.map { current -> if (current.id == updated.id) updated else current }, inventoryAdjustments = history, inventoryAdjustmentDelta = "", inventoryAdjustmentReason = "", busy = false, error = null) }
    } }

    fun createCustomer() = execute {
        if (_state.value.receivingOrder) receptionSearchJob?.cancel()
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para registrar clientes." }
        val created = client.api.createCustomer(CustomerCreateRequest(
            fullName = _state.value.customerName.trim(),
            phone = _state.value.customerPhone.trim(),
            email = _state.value.customerEmail.trim().ifBlank { null },
            address = _state.value.customerAddress.trim().ifBlank { null },
            notes = _state.value.customerNotes.trim().ifBlank { null },
        )).requireData()
        _state.update { it.copy(customers = listOf(created) + it.customers, customerName = "", customerPhone = "", customerEmail = "", customerAddress = "", customerNotes = "", busy = false,
            receiveCustomerId = if (it.receivingOrder) created.id else it.receiveCustomerId,
            receptionCustomerEditor = if (it.receivingOrder) false else it.receptionCustomerEditor) }
    }

    fun openCustomer(id: String) = execute {
        val summary = client.api.customerSummary(id).requireData()
        _state.update { it.copy(customerSummary = summary, editingCustomer = false, busy = false, error = null) }
    }

    fun beginCustomerEdit() {
        val customer = _state.value.customerSummary?.customer ?: return
        _state.update { it.copy(editingCustomer = true, customerName = customer.fullName, customerPhone = customer.phone, customerEmail = customer.email.orEmpty(), customerAddress = customer.address.orEmpty(), customerNotes = customer.notes.orEmpty()) }
    }

    fun cancelCustomerEdit() = _state.update { it.copy(editingCustomer = false, error = null) }

    fun updateCustomer() = execute {
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para editar clientes." }
        val current = requireNotNull(_state.value.customerSummary)
        val updated = client.api.updateCustomer(current.customer.id, CustomerUpdateRequest(
            fullName = _state.value.customerName.trim(),
            phone = _state.value.customerPhone.trim(),
            email = _state.value.customerEmail.trim().ifBlank { null },
            notes = _state.value.customerNotes.trim().ifBlank { null },
            address = _state.value.customerAddress.trim().ifBlank { null },
            tags = current.customer.tags,
            notificationsOptIn = current.customer.notificationsOptIn,
            marketingOptIn = current.customer.marketingOptIn,
            documentType = current.customer.documentType,
            documentNumber = current.customer.documentNumber,
            taxCondition = current.customer.taxCondition,
        )).requireData()
        val refreshed = client.api.customerSummary(updated.id).requireData()
        _state.update { it.copy(customerSummary = refreshed, editingCustomer = false, customers = it.customers.map { c -> if (c.id == updated.id) updated else c }, busy = false, error = null) }
    }

    fun closeCustomer() = _state.update { it.copy(customerSummary = null, editingCustomer = false, error = null) }

    fun beginDeviceEdit(device: Device) = _state.update { it.copy(editingDevice = device, deviceBrandDraft = device.brand, deviceModelDraft = device.model, deviceLabelDraft = device.label.orEmpty(), deviceSerialDraft = device.serialNumber.orEmpty(), deviceImeiDraft = device.imei.orEmpty(), deviceNotesDraft = device.notes.orEmpty(), error = null) }
    fun cancelDeviceEdit() = _state.update { it.copy(editingDevice = null, error = null) }
    fun onDeviceBrandDraft(value: String) = _state.update { it.copy(deviceBrandDraft = value, error = null) }
    fun onDeviceModelDraft(value: String) = _state.update { it.copy(deviceModelDraft = value, error = null) }
    fun onDeviceLabelDraft(value: String) = _state.update { it.copy(deviceLabelDraft = value, error = null) }
    fun onDeviceSerialDraft(value: String) = _state.update { it.copy(deviceSerialDraft = value, error = null) }
    fun onDeviceImeiDraft(value: String) = _state.update { it.copy(deviceImeiDraft = value, error = null) }
    fun onDeviceNotesDraft(value: String) = _state.update { it.copy(deviceNotesDraft = value, error = null) }
    fun saveDeviceEdit() = execute {
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para editar equipos." }
        val device = requireNotNull(_state.value.editingDevice)
        val brand = _state.value.deviceBrandDraft.trim()
        val model = _state.value.deviceModelDraft.trim()
        require(brand.length >= 2 && model.length >= 2) { "Marca y modelo deben tener al menos 2 caracteres." }
        client.api.updateDevice(device.id, DeviceUpdateRequest(brand, model, _state.value.deviceLabelDraft.trim().ifBlank { null }, _state.value.deviceSerialDraft.trim().ifBlank { null }, _state.value.deviceNotesDraft.trim().ifBlank { null }, _state.value.deviceImeiDraft.trim().ifBlank { null })).requireData()
        val refreshed = client.api.customerSummary(device.customerId).requireData()
        _state.update { it.copy(customerSummary = refreshed, editingDevice = null, busy = false, error = null) }
    }

    fun login() = execute {
        val session = client.login(_state.value.email, _state.value.password)
        require(session.user.role in setOf("Admin", "Tech", "Reception", "Cashier")) {
            "Este acceso está reservado a usuarios del taller Fixi 4V."
        }
        _state.update { it.copy(account = session, password = "") }
        loadWorkspace()
    }

    fun logout() = execute {
        client.logout()
        _state.value = FixiUiState(busy = false)
    }

    fun switchShop(shopId: String) {
        if (_state.value.account?.user?.shopId == shopId) return
        val epoch = invalidateShopRequests()
        _state.update { it.clearWorkshopData().copy(busy = true, error = null) }
        switchingShopJob?.cancel()
        switchingShopJob = viewModelScope.launch {
            try {
                val response = client.api.switchShop(SwitchShopRequest(shopId)).requireData()
                if (!epoch.isCurrent(shopEpoch)) return@launch
                client.session.accessToken = response.accessToken
                _state.update { it.copy(account = response, busy = true, error = null) }
                loadWorkspace()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (epoch.isCurrent(shopEpoch)) _state.update { it.copy(busy = false, error = error.message ?: "No se pudo cambiar de taller.") }
            }
        }
    }

    fun loadWorkspace() = execute {
        val me = client.api.me().requireData()
        val current = _state.value.account
        val session = current?.copy(user = me.user, shops = me.shops, permissions = me.permissions)
            ?: LoginResponse("", me.user, "", me.shops, me.permissions)
        _state.update { it.copy(account = session) }
        val summary = client.api.dashboard().requireData()
        val orders = client.api.orders(onlyOpen = true, mine = session.user.role == "Tech", take = 50).requireData()
        _state.update { it.copy(summary = summary, orders = orders, ordersHasMore = orders.size >= 50, busy = false, error = null) }
    }

    fun searchOrders() = execute {
        val orders = client.api.orders(query = _state.value.query.ifBlank { null }, onlyOpen = true, mine = _state.value.account?.user?.role == "Tech", take = 50).requireData()
        _state.update { it.copy(orders = orders, ordersHasMore = orders.size >= 50, busy = false, error = null) }
    }

    fun loadMoreOrders() = execute {
        val current = _state.value.orders
        val orders = client.api.orders(query = _state.value.query.ifBlank { null }, onlyOpen = true, mine = _state.value.account?.user?.role == "Tech", skip = current.size, take = 50).requireData()
        _state.update { it.copy(orders = (current + orders).distinctBy(RepairOrder::id), ordersHasMore = orders.size >= 50, busy = false, error = null) }
    }

    fun openOrder(id: String) = execute {
        _state.update { it.copy(loadingDetail = true, customerSummary = null, error = null) }
        val order = client.api.order(id).requireData()
        val history = client.api.orderHistory(id).requireData()
        val notes = client.api.orderNotes(id).requireData()
        val evidence = client.api.orderEvidence(id).requireData()
        val checklist = client.api.receptionChecklist(id).requireNullableData()
        val qa = client.api.qaChecklist(id).requireNullableData()
        val quotes = client.api.quotes(id).requireData()
        val financials = client.api.orderFinancials(id).requireData()
        val payments = client.api.orderPayments(id).requireData()
        val technicians = if ("orders.work" in _state.value.account?.permissions.orEmpty()) client.api.assignableTechnicians().requireData() else emptyList()
        val checklistDraft = checklist?.let { ReceptionChecklistRequest(it.powersOn, it.chargingOk, it.screenOk, it.camerasOk, it.speakersOk, it.microphoneOk, it.buttonsOk, it.faceIdOk, it.fingerprintOk, it.cloudLock, it.batteryPercent, it.cosmeticNotes) } ?: ReceptionChecklistRequest()
        val activeUserId = _state.value.account?.user?.id
        val pendingPayment = client.session.pendingOrderPayment()?.takeIf { it.orderId == id && it.userId == activeUserId && it.shopId == order.shopId }
        val qaDraft = qa?.let { QaChecklistRequest(it.powersOn, it.screenOk, it.touchOk, it.camerasOk, it.audioOk, it.microphoneOk, it.buttonsOk, it.chargingOk, it.connectivityOk, it.biometricsOk, it.batteryHealthPercent, it.notes) } ?: QaChecklistRequest()
        _state.update { it.copy(selectedOrder = order, statusWhatsAppUrl = null, editingOrder = false, orderIssueDraft = order.issueDescription, orderNotesDraft = order.notes.orEmpty(), orderWarrantyDaysDraft = order.warrantyDays?.toString().orEmpty(), history = history, orderNotes = notes, orderEvidence = evidence, orderQuotes = quotes, orderFinancials = financials, orderPayments = payments, paymentAmount = pendingPayment?.amount?.toString().orEmpty(), paymentMethod = pendingPayment?.method ?: "Cash", paymentReference = pendingPayment?.reference.orEmpty(), paymentEditorVisible = false, quoteEditorVisible = false, warrantyClaimEditorVisible = false, receptionChecklist = checklistDraft, qaChecklist = qaDraft, newOrderNote = "", technicians = technicians, selectedTechnicianId = order.assignedTechnicianId, loadingDetail = false, busy = false) }
    }

    fun saveOrderEdit() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para editar órdenes." }
        val issue = _state.value.orderIssueDraft.trim()
        require(issue.length >= 5) { "La descripción debe tener al menos 5 caracteres." }
        val warranty = _state.value.orderWarrantyDaysDraft.trim().toIntOrNull() ?: order.warrantyDays
        val updated = client.api.updateOrder(order.id, RepairOrderUpdateRequest(issue, _state.value.orderNotesDraft.trim().ifBlank { null }, warrantyDays = warranty)).requireData()
        _state.update { it.copy(selectedOrder = updated, editingOrder = false, busy = false) }
        refreshListAndSummary()
    }

    fun createWarrantyClaim() = execute {
        val original = requireNotNull(_state.value.selectedOrder)
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para abrir una garantía." }
        require(original.underWarranty) { "Esta orden no aparece con garantía vigente en RepairShop." }
        val issue = _state.value.warrantyClaimDescription.trim()
        require(issue.length >= 5) { "Describe la falla de garantía (mínimo 5 caracteres)." }
        val claim = client.api.createWarrantyClaim(original.id, WarrantyClaimRequest(issue, _state.value.warrantyClaimNotes.trim().ifBlank { null })).requireData()
        _state.update { it.copy(selectedOrder = claim, warrantyClaimEditorVisible = false, warrantyClaimDescription = "", warrantyClaimNotes = "", busy = false, orders = listOf(claim) + it.orders) }
        openOrder(claim.id)
    }

    fun onReceptionChecklist(value: ReceptionChecklistRequest) = _state.update { it.copy(receptionChecklist = value, error = null) }
    fun saveReceptionChecklist() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para guardar la recepción." }
        val saved = client.api.saveReceptionChecklist(order.id, _state.value.receptionChecklist).requireData()
        _state.update { it.copy(receptionChecklist = ReceptionChecklistRequest(saved.powersOn, saved.chargingOk, saved.screenOk, saved.camerasOk, saved.speakersOk, saved.microphoneOk, saved.buttonsOk, saved.faceIdOk, saved.fingerprintOk, saved.cloudLock, saved.batteryPercent, saved.cosmeticNotes), busy = false) }
    }

    fun onQaChecklist(value: QaChecklistRequest) = _state.update { it.copy(qaChecklist = value, error = null) }
    fun saveQaChecklist(approve: Boolean) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para registrar control de calidad." }
        val saved = client.api.saveQaChecklist(order.id, _state.value.qaChecklist.copy(approve = approve)).requireData()
        val updatedOrder = client.api.order(order.id).requireData()
        val history = client.api.orderHistory(order.id).requireData()
        val draft = QaChecklistRequest(saved.powersOn, saved.screenOk, saved.touchOk, saved.camerasOk, saved.audioOk, saved.microphoneOk, saved.buttonsOk, saved.chargingOk, saved.connectivityOk, saved.biometricsOk, saved.batteryHealthPercent, saved.notes)
        _state.update { it.copy(selectedOrder = updatedOrder, history = history, qaChecklist = draft, busy = false, error = null) }
        refreshListAndSummary()
    }

    fun addOrderNote() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para agregar notas." }
        client.api.addOrderNote(order.id, AddOrderNoteRequest(_state.value.newOrderNote.trim())).requireData()
        val notes = client.api.orderNotes(order.id).requireData()
        _state.update { it.copy(orderNotes = notes, newOrderNote = "", busy = false) }
    }

    fun uploadOrderEvidence(uri: Uri) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para subir evidencia." }
        val resolver = getApplication<Application>().contentResolver
        val metadata = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) to cursor.getLong(1).takeIf { it >= 0 } else null
        }
        val fileName = metadata?.first ?: "evidencia.jpg"
        require(metadata?.second?.let { it <= 16 * 1024 * 1024 } != false) { "El archivo supera el límite permitido de 16 MB." }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: error("No se pudo leer la imagen seleccionada.")
        require(bytes.size <= 16 * 1024 * 1024) { "El archivo supera el límite permitido de 16 MB." }
        val mediaType = resolver.getType(uri)?.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
        val part = okhttp3.MultipartBody.Part.createFormData("file", fileName, bytes.toRequestBody(mediaType))
        client.api.uploadOrderEvidence(order.id, part).requireData()
        val evidence = client.api.orderEvidence(order.id).requireData()
        _state.update { it.copy(orderEvidence = evidence, busy = false) }
    }

    fun consumeSharedPdf() = _state.update { it.copy(sharePdfUri = null) }

    fun shareOrderDocument(kind: String, quoteId: String? = null, paymentId: String? = null) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        val response = when (kind) {
            "intake" -> client.api.intakeReceiptPdf(order.id)
            "quote" -> client.api.quotePdf(order.id, quoteId)
            "warranty" -> client.api.warrantyPdf(order.id)
            "payment" -> client.api.paymentReceiptPdf(order.id, requireNotNull(paymentId))
            else -> error("Tipo de documento no reconocido.")
        }
        if (!response.isSuccessful) throw ApiException(response.code(), response.errorBody()?.string())
        val body = requireNotNull(response.body()) { "El servidor no devolvió el documento." }
        val uri = persistPdf(order.code, kind, body)
        _state.update { it.copy(sharePdfUri = uri.toString(), busy = false) }
    }

    fun shareSaleTicket(sale: CreatedSale) = execute {
        val response = client.api.saleTicketPdf(sale.id)
        if (!response.isSuccessful) throw ApiException(response.code(), response.errorBody()?.string())
        val body = requireNotNull(response.body()) { "El servidor no devolvió el ticket." }
        val uri = persistPdf(sale.code, "ticket", body)
        _state.update { it.copy(sharePdfUri = uri.toString(), busy = false) }
    }

    private fun persistPdf(code: String, kind: String, body: okhttp3.ResponseBody): Uri {
        val directory = File(getApplication<Application>().cacheDir, "fixi-documents").apply { mkdirs() }
        val safeCode = code.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(directory, "$safeCode-$kind-${java.util.UUID.randomUUID()}.pdf")
        body.use { responseBody ->
            responseBody.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        require(total <= 16L * 1024 * 1024) { "El PDF supera el límite de descarga de 16 MB." }
                        output.write(buffer, 0, read)
                    }
                }
            }
        }
        return FileProvider.getUriForFile(getApplication(), "${getApplication<Application>().packageName}.files", file)
    }

    fun saveTechnicianPlan() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para asignar órdenes." }
        val updated = client.api.planOrder(order.id, PlanOrderRequest(_state.value.selectedTechnicianId, order.priority, order.promisedAtUtc)).requireData()
        _state.update { it.copy(selectedOrder = updated, busy = false) }
        refreshListAndSummary()
    }

    fun createQuote() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para cotizar órdenes." }
        val description = _state.value.quoteDescription.trim()
        val price = _state.value.quotePrice.trim().replace(',', '.').toDoubleOrNull()
        require(description.length >= 2) { "Describe el concepto de la cotización." }
        require(price != null && price >= 0.0) { "Captura un precio válido." }
        val saved = client.api.createQuote(order.id, SaveQuoteRequest(
            currency = order.currency,
            items = listOf(QuoteItemRequest(_state.value.quoteKind, description, 1.0, price)),
        )).requireData()
        val list = client.api.quotes(order.id).requireData()
        _state.update { it.copy(orderQuotes = list, quoteEditorVisible = false, quotePrice = "", busy = false) }
    }

    fun sendQuote(quoteId: String) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para enviar cotizaciones." }
        client.api.sendQuote(order.id, quoteId, SendQuoteRequest()).requireData()
        val list = client.api.quotes(order.id).requireData()
        _state.update { it.copy(orderQuotes = list, busy = false) }
    }

    fun decideQuote(quoteId: String, approve: Boolean) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para decidir cotizaciones." }
        if (approve) client.api.approveQuote(order.id, quoteId, DecideQuoteRequest()).requireData()
        else client.api.rejectQuote(order.id, quoteId, DecideQuoteRequest()).requireData()
        val list = client.api.quotes(order.id).requireData()
        val updatedOrder = client.api.order(order.id).requireData()
        val financials = client.api.orderFinancials(order.id).requireData()
        _state.update { it.copy(orderQuotes = list, selectedOrder = updatedOrder, orderFinancials = financials, busy = false) }
    }

    fun addOrderPayment() = execute { paymentMutex.withLock {
        val order = requireNotNull(_state.value.selectedOrder)
        val account = requireNotNull(_state.value.account)
        require("sales" in account.permissions) { "Tu usuario no tiene permiso para registrar pagos." }
        val amount = _state.value.paymentAmount.trim().replace(',', '.').toDoubleOrNull()
        require(amount != null && amount > 0.0) { "Captura un monto mayor que cero." }
        val method = _state.value.paymentMethod
        require(method in setOf("Cash", "Transfer", "Card", "MercadoPago", "Other")) { "Selecciona un medio de pago válido." }
        val reference = _state.value.paymentReference.trim().ifBlank { null }
        val existing = client.session.pendingOrderPayment()
        val pending = when {
            existing == null -> PendingOrderPayment(account.user.id, account.user.shopId, order.id, amount, order.currency, method, reference, java.util.UUID.randomUUID().toString(), System.currentTimeMillis())
            existing.userId != account.user.id || existing.shopId != account.user.shopId || existing.orderId != order.id -> error("Hay un pago pendiente de otra orden, usuario o sucursal. Recupera esa operación antes de continuar.")
            existing.amount != amount || existing.currency != order.currency || existing.method != method || existing.reference != reference -> error("Hay un pago de resultado incierto. Conserva los mismos datos para reintentar con la clave original.")
            System.currentTimeMillis() - existing.startedAtEpochMillis >= ORDER_IDEMPOTENCY_WINDOW_MILLIS -> error("La clave de pago superó las 24 horas del backend. Verifica los movimientos en Fixi Web antes de registrar otro pago.")
            else -> existing
        }
        client.session.savePendingOrderPayment(pending)
        client.api.addOrderPayment(order.id, pending.idempotencyKey, AddOrderPaymentRequest(amount, order.currency, method, reference)).requireData()
        client.session.clearPendingOrderPayment()
        val payments = client.api.orderPayments(order.id).requireData()
        val financials = client.api.orderFinancials(order.id).requireData()
        val updatedOrder = client.api.order(order.id).requireData()
        _state.update { it.copy(orderPayments = payments, orderFinancials = financials, selectedOrder = updatedOrder, paymentAmount = "", paymentReference = "", paymentEditorVisible = false, busy = false) }
    } }

    fun changeStatus(status: String) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty() || "sales" in _state.value.account?.permissions.orEmpty()) {
            "Tu usuario no tiene permiso para cambiar el estado de órdenes."
        }
        val transition = client.api.changeStatus(order.id, ChangeOrderStatusRequest(status)).requireData()
        val updated = client.api.order(order.id).requireData()
        val history = client.api.orderHistory(order.id).requireData()
        _state.update { it.copy(selectedOrder = updated, history = history, statusWhatsAppUrl = transition.whatsAppUrl, busy = false) }
        refreshListAndSummary()
    }

    fun closeOrder() = _state.update { it.copy(selectedOrder = null, statusWhatsAppUrl = null, editingOrder = false, orderIssueDraft = "", orderNotesDraft = "", orderWarrantyDaysDraft = "", warrantyClaimEditorVisible = false, history = emptyList(), orderNotes = emptyList(), orderEvidence = emptyList(), orderQuotes = emptyList(), orderFinancials = null, orderPayments = emptyList(), newOrderNote = "", quoteEditorVisible = false, paymentEditorVisible = false) }

    private fun restoreSession() = viewModelScope.launch {
        try {
            val login = client.restoreSession() ?: run {
                _state.value = FixiUiState(busy = false)
                return@launch
            }
            if (login.user.role !in setOf("Admin", "Tech", "Reception", "Cashier")) {
                client.session.clear()
                _state.value = FixiUiState(busy = false)
                return@launch
            }
            _state.update { it.copy(account = login) }
            loadWorkspace()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            val invalid = error is ApiException && shouldClearRefreshSession(error.statusCode)
            if (invalid) client.session.clear()
            _state.update { it.copy(busy = false, account = null, error = if (invalid) null else error.message ?: "No se pudo restaurar la sesión. Comprueba tu conexión.") }
        }
    }

    private suspend fun refreshListAndSummary() {
        val summary = client.api.dashboard().requireData()
        val orders = client.api.orders(query = _state.value.query.ifBlank { null }, onlyOpen = true, mine = _state.value.account?.user?.role == "Tech", take = 50).requireData()
        _state.update { it.copy(summary = summary, orders = orders, busy = false) }
    }

    internal fun execute(action: suspend () -> Unit) = shopRequests.launch {
        _state.update { it.copy(busy = true, error = null) }
        try { action() } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            val expired = error is ApiException && shouldClearRefreshSession(error.statusCode) && !client.session.refreshTemporarilyUnavailable
            if (expired) client.session.clear()
            _state.update {
                it.copy(
                    busy = false,
                    loadingDetail = false,
                    account = if (expired) null else it.account,
                    selectedOrder = if (expired) null else it.selectedOrder,
                    error = fixiErrorMessage(error),
                )
            }
        }
    }

    private fun invalidateShopRequests(): ShopRequestEpoch {
        shopEpoch = ShopRequestEpoch(shopEpoch.value + 1)
        shopRequestsJob.cancel()
        shopRequestsJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        shopRequests = CoroutineScope(viewModelScope.coroutineContext + shopRequestsJob)
        return shopEpoch
    }
}

private fun <T> retrofit2.Response<ApiEnvelope<T>>.requireData(): T {
    if (!isSuccessful) throw ApiException(code(), errorBody()?.string())
    return body()?.data ?: throw ApiException(code(), errorBody()?.string())
}

private fun <T> retrofit2.Response<ApiEnvelope<T>>.requireNullableData(): T? {
    if (!isSuccessful) throw ApiException(code(), errorBody()?.string())
    return body()?.data
}

