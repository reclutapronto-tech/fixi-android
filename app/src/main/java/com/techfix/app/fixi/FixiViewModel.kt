package com.techfix.app.fixi

import android.app.Application
import android.net.Uri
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
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

data class FixiUiState(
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
    val inventory: List<InventoryItem> = emptyList(),
    val selectedOrder: RepairOrder? = null,
    val history: List<OrderHistoryItem> = emptyList(),
    val orderNotes: List<RepairOrderNote> = emptyList(),
    val orderEvidence: List<OrderEvidence> = emptyList(),
    val receptionChecklist: ReceptionChecklistRequest = ReceptionChecklistRequest(),
    val newOrderNote: String = "",
    val email: String = "",
    val password: String = "",
    val query: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val loadingDetail: Boolean = false,
    val currentSection: FixiSection = FixiSection.Home,
    val receivingOrder: Boolean = false,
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
)

enum class FixiSection(val label: String) {
    Home("Inicio"), Orders("Órdenes"), Customers("Clientes"), Inventory("Inventario"), More("Más"),
}

class FixiViewModel(application: Application) : AndroidViewModel(application) {
    private val client = FixiClient(application, BuildConfig.FIXI4V_API_BASE_URL)
    private val _state = MutableStateFlow(FixiUiState())
    val state: StateFlow<FixiUiState> = _state
    private var shopEpoch = ShopRequestEpoch(0)
    private var shopRequestsJob = SupervisorJob(viewModelScope.coroutineContext[Job])
    private var shopRequests = CoroutineScope(viewModelScope.coroutineContext + shopRequestsJob)
    private var switchingShopJob: Job? = null

    init { restoreSession() }

    fun onEmail(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPassword(value: String) = _state.update { it.copy(password = value, error = null) }
    fun onQuery(value: String) = _state.update { it.copy(query = value) }
    fun onTechnicianSelected(id: String?) = _state.update { it.copy(selectedTechnicianId = id) }
    fun onNewOrderNote(value: String) = _state.update { it.copy(newOrderNote = value, error = null) }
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
    fun onReceiveCustomer(id: String) = _state.update { if (it.receiveCreatedDeviceId != null) it.copy(error = "El equipo ya se registró para otro cliente y no se puede cambiar.") else it.copy(receiveCustomerId = id, error = null) }
    fun onReceiveBrand(value: String) = _state.update { if (it.receiveCreatedDeviceId != null) it.copy(error = "El equipo ya se registró. No cambies sus datos mientras se recupera la orden.") else it.copy(receiveBrand = value, error = null) }
    fun onReceiveModel(value: String) = _state.update { if (it.receiveCreatedDeviceId != null) it.copy(error = "El equipo ya se registró. No cambies sus datos mientras se recupera la orden.") else it.copy(receiveModel = value, error = null) }
    fun onReceiveIssue(value: String) = _state.update { it.copy(receiveIssue = value, error = null) }
    fun onReceiveNotes(value: String) = _state.update { it.copy(receiveNotes = value, error = null) }
    fun onReceivePowersOn(value: Boolean?) = _state.update { it.copy(receivePowersOn = value, error = null) }
    fun startReception() = execute {
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para recibir equipos." }
        val customerList = client.api.customers(take = 50).requireData()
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
        _state.update { it.copy(
            customers = customerList,
            receivingOrder = true,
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
    fun receiveOrder() = execute {
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para recibir equipos." }
        val state = _state.value
        val user = requireNotNull(state.account?.user)
        val customerId = requireNotNull(state.receiveCustomerId) { "Selecciona un cliente." }
        var pending = requireNotNull(client.session.pendingReception()) { "La recepción local expiró. Inicia nuevamente." }
        require(pending.userId == user.id && pending.shopId == user.shopId) { "La recepción pertenece a otro usuario o taller." }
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
        val deviceId = if (decision == DeviceRetryDecision.REUSE_CONFIRMED) requireNotNull(pending.deviceId) else {
            // Persist before the request. If the process/network dies after server commit but before response,
            // do not send POST /devices again because that endpoint has no idempotency support yet.
            pending = pending.copy(deviceRequestStarted = true)
            client.session.savePendingReception(pending)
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
            _state.update { it.copy(receiveCreatedDeviceId = created.id, receiveDeviceOutcomeUncertain = false) }
            created.id
        }
        val idempotencyKey = pending.idempotencyKey
        val order = pending.orderId?.let { client.api.order(it).requireData() } ?: run {
            if (!pending.orderRequestStarted) {
                pending = pending.copy(orderRequestStarted = true, orderRequestStartedAtEpochMillis = System.currentTimeMillis())
                client.session.savePendingReception(pending)
                _state.update { it.copy(receiveOrderRequestStarted = true) }
            }
            require(canRetryOrderWithStoredKey(true, pending.orderRequestStartedAtEpochMillis, System.currentTimeMillis())) {
                "La clave de reintento de la orden superó las 24 horas del backend. Verifica la orden en Fixi Web antes de intentar otra recepción."
            }
            client.api.createOrder(idempotencyKey, RepairOrderCreateRequest(customerId, deviceId, pending.issue, pending.notes)).requireData()
                .also { savedOrder ->
                    pending = pending.copy(orderId = savedOrder.id)
                    client.session.savePendingReception(pending)
                    _state.update { it.copy(receiveOrderId = savedOrder.id) }
                }
        }
        val checklistSaved = try {
            client.api.saveReceptionChecklist(order.id, ReceptionChecklistRequest(powersOn = _state.value.receivePowersOn)).requireData()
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
    fun selectSection(section: FixiSection) {
        _state.update { it.copy(currentSection = section, error = null) }
        when (section) {
            FixiSection.Home -> loadWorkspace()
            FixiSection.Orders -> if (_state.value.showOrderBoard) loadOrderBoard() else searchOrders()
            FixiSection.Customers -> loadCustomers()
            FixiSection.Inventory -> loadInventory()
            FixiSection.More -> Unit
        }
    }

    fun loadCustomers() = execute {
        val result = client.api.customers(query = _state.value.query.ifBlank { null }).requireData()
        _state.update { it.copy(customers = result, busy = false, error = null) }
    }

    fun loadInventory() = execute {
        val result = client.api.inventory(query = _state.value.query.ifBlank { null }).requireData()
        _state.update { it.copy(inventory = result, busy = false, error = null) }
    }

    fun createCustomer() = execute {
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para registrar clientes." }
        val created = client.api.createCustomer(CustomerCreateRequest(
            fullName = _state.value.customerName.trim(),
            phone = _state.value.customerPhone.trim(),
            email = _state.value.customerEmail.trim().ifBlank { null },
        )).requireData()
        _state.update { it.copy(customers = listOf(created) + it.customers, customerName = "", customerPhone = "", customerEmail = "", busy = false) }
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
        _state.update { it.copy(summary = summary, orders = orders, busy = false, error = null) }
    }

    fun searchOrders() = execute {
        val orders = client.api.orders(query = _state.value.query.ifBlank { null }, onlyOpen = true, mine = _state.value.account?.user?.role == "Tech", take = 50).requireData()
        _state.update { it.copy(orders = orders, busy = false, error = null) }
    }

    fun openOrder(id: String) = execute {
        _state.update { it.copy(loadingDetail = true, error = null) }
        val order = client.api.order(id).requireData()
        val history = client.api.orderHistory(id).requireData()
        val notes = client.api.orderNotes(id).requireData()
        val evidence = client.api.orderEvidence(id).requireData()
        val checklist = client.api.receptionChecklist(id).requireNullableData()
        val technicians = if ("orders.work" in _state.value.account?.permissions.orEmpty()) client.api.assignableTechnicians().requireData() else emptyList()
        val checklistDraft = checklist?.let { ReceptionChecklistRequest(it.powersOn, it.chargingOk, it.screenOk, it.camerasOk, it.speakersOk, it.microphoneOk, it.buttonsOk, it.faceIdOk, it.fingerprintOk, it.cloudLock, it.batteryPercent, it.cosmeticNotes) } ?: ReceptionChecklistRequest()
        _state.update { it.copy(selectedOrder = order, history = history, orderNotes = notes, orderEvidence = evidence, receptionChecklist = checklistDraft, newOrderNote = "", technicians = technicians, selectedTechnicianId = order.assignedTechnicianId, loadingDetail = false, busy = false) }
    }

    fun onReceptionChecklist(value: ReceptionChecklistRequest) = _state.update { it.copy(receptionChecklist = value, error = null) }
    fun saveReceptionChecklist() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.manage" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para guardar la recepción." }
        val saved = client.api.saveReceptionChecklist(order.id, _state.value.receptionChecklist).requireData()
        _state.update { it.copy(receptionChecklist = ReceptionChecklistRequest(saved.powersOn, saved.chargingOk, saved.screenOk, saved.camerasOk, saved.speakersOk, saved.microphoneOk, saved.buttonsOk, saved.faceIdOk, saved.fingerprintOk, saved.cloudLock, saved.batteryPercent, saved.cosmeticNotes), busy = false) }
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

    fun saveTechnicianPlan() = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty()) { "Tu usuario no tiene permiso para asignar órdenes." }
        val updated = client.api.planOrder(order.id, PlanOrderRequest(_state.value.selectedTechnicianId, order.priority, order.promisedAtUtc)).requireData()
        _state.update { it.copy(selectedOrder = updated, busy = false) }
        refreshListAndSummary()
    }

    fun changeStatus(status: String) = execute {
        val order = requireNotNull(_state.value.selectedOrder)
        require("orders.work" in _state.value.account?.permissions.orEmpty() || "sales" in _state.value.account?.permissions.orEmpty()) {
            "Tu usuario no tiene permiso para cambiar el estado de órdenes."
        }
        client.api.changeStatus(order.id, ChangeOrderStatusRequest(status)).requireData()
        val updated = client.api.order(order.id).requireData()
        val history = client.api.orderHistory(order.id).requireData()
        _state.update { it.copy(selectedOrder = updated, history = history, busy = false) }
        refreshListAndSummary()
    }

    fun closeOrder() = _state.update { it.copy(selectedOrder = null, history = emptyList(), orderNotes = emptyList(), orderEvidence = emptyList(), newOrderNote = "") }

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

    private fun execute(action: suspend () -> Unit) = shopRequests.launch {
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
                    error = error.message ?: "No se pudo completar la solicitud",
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

