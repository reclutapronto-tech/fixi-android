package com.techfix.app.fixi

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfix.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FixiUiState(
    val busy: Boolean = true,
    val error: String? = null,
    val account: LoginResponse? = null,
    val summary: DashboardSummary? = null,
    val orders: List<RepairOrder> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val selectedOrder: RepairOrder? = null,
    val history: List<OrderHistoryItem> = emptyList(),
    val email: String = "",
    val password: String = "",
    val query: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val loadingDetail: Boolean = false,
    val currentSection: FixiSection = FixiSection.Home,
)

enum class FixiSection(val label: String) {
    Home("Inicio"), Orders("Órdenes"), Customers("Clientes"), Inventory("Inventario"), More("Más"),
}

class FixiViewModel(application: Application) : AndroidViewModel(application) {
    private val client = FixiClient(application, BuildConfig.FIXI4V_API_BASE_URL)
    private val _state = MutableStateFlow(FixiUiState())
    val state: StateFlow<FixiUiState> = _state

    init { restoreSession() }

    fun onEmail(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPassword(value: String) = _state.update { it.copy(password = value, error = null) }
    fun onQuery(value: String) = _state.update { it.copy(query = value) }
    fun onCustomerName(value: String) = _state.update { it.copy(customerName = value, error = null) }
    fun onCustomerPhone(value: String) = _state.update { it.copy(customerPhone = value, error = null) }
    fun onCustomerEmail(value: String) = _state.update { it.copy(customerEmail = value, error = null) }
    fun selectSection(section: FixiSection) {
        _state.update { it.copy(currentSection = section, error = null) }
        when (section) {
            FixiSection.Home -> loadWorkspace()
            FixiSection.Orders -> searchOrders()
            FixiSection.Customers -> loadCustomers()
            FixiSection.Inventory, FixiSection.More -> Unit
        }
    }

    fun loadCustomers() = execute {
        val result = client.api.customers(query = _state.value.query.ifBlank { null }).requireData()
        _state.update { it.copy(customers = result, busy = false, error = null) }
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

    fun switchShop(shopId: String) = execute {
        val response = client.api.switchShop(SwitchShopRequest(shopId)).requireData()
        client.session.accessToken = response.accessToken
        _state.update { it.copy(account = response, selectedOrder = null) }
        loadWorkspace()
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
        _state.update { it.copy(selectedOrder = order, history = history, loadingDetail = false, busy = false) }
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

    fun closeOrder() = _state.update { it.copy(selectedOrder = null, history = emptyList()) }

    private fun restoreSession() = viewModelScope.launch {
        try {
            // A missing in-memory access token triggers a refresh through the rotating, encrypted cookie.
            val me = client.api.me().requireData()
            if (me.user.role !in setOf("Admin", "Tech", "Reception", "Cashier")) {
                client.session.clear()
                _state.value = FixiUiState(busy = false)
                return@launch
            }
            _state.update { it.copy(account = LoginResponse("", me.user, "", me.shops, me.permissions)) }
            loadWorkspace()
        } catch (error: Throwable) {
            client.session.clear()
            _state.update { it.copy(busy = false, error = null) }
        }
    }

    private suspend fun refreshListAndSummary() {
        val summary = client.api.dashboard().requireData()
        val orders = client.api.orders(query = _state.value.query.ifBlank { null }, onlyOpen = true, mine = _state.value.account?.user?.role == "Tech", take = 50).requireData()
        _state.update { it.copy(summary = summary, orders = orders, busy = false) }
    }

    private fun execute(action: suspend () -> Unit) = viewModelScope.launch {
        _state.update { it.copy(busy = true, error = null) }
        try { action() } catch (error: Throwable) {
            val expired = error is ApiException && error.statusCode == 401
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
}

private fun <T> retrofit2.Response<ApiEnvelope<T>>.requireData(): T {
    if (!isSuccessful) throw ApiException(code(), errorBody()?.string())
    return body()?.data ?: throw ApiException(code(), errorBody()?.string())
}

