package com.techfix.app.fixi

import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun Fixi4VApp(model: FixiViewModel = viewModel()) {
    val state by model.state.collectAsState()
    when {
        state.account == null -> FixiLogin(state, model)
        state.receivingOrder -> ReceiveOrderScreen(state, model)
        state.customerSummary != null -> CustomerDetailScreen(state, model)
        state.selectedOrder != null -> OrderDetail(state, model)
        state.reportsVisible || state.purchasingVisible || state.cashVisible || state.posVisible -> MoreScreen(state, model)
        state.currentSection == FixiSection.Home -> WorkshopHome(state, model)
        state.currentSection == FixiSection.Reports -> MoreScreen(state, model)
        state.currentSection == FixiSection.Orders -> OrdersScreen(state, model)
        state.currentSection == FixiSection.Catalogs -> CatalogsScreen(state, model)
        state.currentSection == FixiSection.Notifications -> NotificationsScreen(state, model)
        state.currentSection == FixiSection.Settings -> WorkshopSettingsScreen(state, model)
        state.currentSection == FixiSection.Customers -> CustomersScreen(state, model)
        state.currentSection == FixiSection.Inventory -> InventoryScreen(state, model)
        else -> MoreScreen(state, model)
    }
}

@Composable
private fun FixiLogin(state: FixiUiState, model: FixiViewModel) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Fixi 4V", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            Text("Operación del taller", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(state.email, model::onEmail, label = { Text("Correo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(state.password, model::onPassword, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            if (state.error != null) { Spacer(Modifier.height(12.dp)); Text(state.error, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(16.dp))
            Button(onClick = model::login, enabled = !state.busy && state.email.isNotBlank() && state.password.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                if (state.busy) CircularProgressIndicator(strokeWidth = 2.dp) else Text("Iniciar sesión")
            }
            Spacer(Modifier.height(12.dp))
            Text("Acceso con tu cuenta existente de Fixi 4V. Los permisos se validan en el servidor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkshopHome(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    var branchPicker by remember { mutableStateOf(false) }
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = {
            TopAppBar(
                title = { Column { Text("Fixi 4V"); Text(account.user.shopName ?: account.user.role, style = MaterialTheme.typography.labelSmall) } },
                actions = {
                    if (account.shops.size > 1) Text(account.user.shopName ?: "Sucursal", modifier = Modifier.clickable { branchPicker = !branchPicker }.testTag("branch_picker").padding(8.dp), style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = model::loadWorkspace) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") }
                    IconButton(onClick = model::logout) { Icon(Icons.Rounded.Logout, contentDescription = "Cerrar sesión") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            if (branchPicker) account.shops.forEach { shop ->
                Text(shop.shopName, Modifier.fillMaxWidth().clickable { branchPicker = false; if (shop.shopId != account.user.shopId) model.switchShop(shop.shopId) }.padding(12.dp))
            }
            Text("Hola, ${account.user.displayName.substringBefore(' ')}", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 12.dp))
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp)) }
            if (state.busy && state.summary == null) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(18.dp))
            }
            if (state.summary != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard(if (account.user.role == "Tech") "Mis órdenes" else "Órdenes abiertas", (if (account.user.role == "Tech") state.summary.myOpenOrders else state.summary.openOrders).toString(), Modifier.weight(1f))
                    MetricCard("Atrasadas", state.summary.overdueOrders.toString(), Modifier.weight(1f))
                    MetricCard("Listas", state.summary.readyOrders.toString(), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard("Cotizaciones", state.summary.quotesPendingDecision.toString(), Modifier.weight(1f))
                    MetricCard("Stock bajo", state.summary.lowStockItems.toString(), Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Trabajo activo", style = MaterialTheme.typography.titleLarge)
                    Text("Órdenes abiertas de esta sucursal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Ver todas", Modifier.clickable { model.selectSection(FixiSection.Orders) }.padding(8.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
            if (state.busy && state.orders.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(16.dp))
            else if (state.orders.isEmpty()) Text("No hay órdenes abiertas para esta sucursal.", modifier = Modifier.padding(20.dp))
            else {
                OutlinedTextField(value = state.query, onValueChange = model::onQuery, label = { Text("Buscar folio, cliente o equipo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = model::searchOrders, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Buscar") }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.orders.take(5), key = { it.id }) { order -> OrderCard(order) { model.openOrder(order.id) } }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun OrdersScreen(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Column { Text("Órdenes"); Text(account.user.shopName ?: account.user.role, style = MaterialTheme.typography.labelSmall) } }, actions = { Text(if (state.showOrderBoard) "Lista" else "Tablero", Modifier.clickable(onClick = model::toggleOrderBoard).padding(8.dp), color = MaterialTheme.colorScheme.primary); if ("orders.manage" in account.permissions) IconButton(onClick = model::startReception) { Icon(Icons.Rounded.Build, contentDescription = "Recibir equipo") }; IconButton(onClick = { if (state.showOrderBoard) model.loadOrderBoard() else model.searchOrders() }) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            OutlinedTextField(value = state.query, onValueChange = model::onQuery, label = { Text("Buscar folio, cliente o equipo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = model::searchOrders, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Buscar órdenes abiertas") }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
            when {
                state.busy && state.orders.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(20.dp))
                state.showOrderBoard && state.orderBoard != null -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.orderBoard.columns, key = { it.status }) { column ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(column.label, style = MaterialTheme.typography.titleMedium); Text(column.count.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            column.items.forEach { card ->
                                Card(Modifier.fillMaxWidth().clickable { model.openOrder(card.id) }) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(card.code, style = MaterialTheme.typography.titleSmall); Text(if (card.isOverdue) "Atrasada" else card.priority, color = if (card.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall) }
                                        Text("${card.customerName} · ${card.deviceLabel}", style = MaterialTheme.typography.bodySmall)
                                        card.assignedTechnicianName?.let { Text("Técnico: $it", style = MaterialTheme.typography.labelSmall) }
                                        Text(card.issueDescription, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            if (column.items.isEmpty()) Text("Sin órdenes", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                state.showOrderBoard && state.orderBoard == null -> if (state.busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(20.dp)) else Text("No hay columnas para mostrar.", modifier = Modifier.padding(20.dp))
                state.orders.isEmpty() -> Text("No hay órdenes abiertas para esta sucursal.", modifier = Modifier.padding(20.dp))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.orders, key = { it.id }) { order -> OrderCard(order) { model.openOrder(order.id) } }
                    if (state.ordersHasMore) item { OutlinedButton(onClick = model::loadMoreOrders, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(if (state.busy) "Cargando…" else "Cargar más órdenes") } }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiveOrderScreen(state: FixiUiState, model: FixiViewModel) {
    Scaffold(topBar = { TopAppBar(title = { Text("Recibir equipo") }, navigationIcon = { IconButton(onClick = model::cancelReception) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cancelar") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Cliente", style = MaterialTheme.typography.titleLarge) }
            items(state.customers, key = { it.id }) { customer ->
                Card(Modifier.fillMaxWidth().clickable { model.onReceiveCustomer(customer.id) }, colors = CardDefaults.cardColors(containerColor = if (customer.id == state.receiveCustomerId) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(12.dp)) { Text(customer.fullName, style = MaterialTheme.typography.titleSmall); Text(customer.phone, style = MaterialTheme.typography.bodySmall) }
                }
            }
            if (state.customers.isEmpty() && !state.busy) item { Text("No hay clientes en este taller. Registra uno desde Clientes y vuelve a recepción.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { Text("Equipo", style = MaterialTheme.typography.titleLarge) }
            item { OutlinedTextField(state.receiveBrand, model::onReceiveBrand, enabled = state.receiveCreatedDeviceId == null, label = { Text("Marca") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(state.receiveModel, model::onReceiveModel, enabled = state.receiveCreatedDeviceId == null, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { Text("Motivo y recepción", style = MaterialTheme.typography.titleLarge) }
            item { OutlinedTextField(state.receiveIssue, model::onReceiveIssue, enabled = !state.receiveOrderRequestStarted, label = { Text("Falla reportada (mínimo 5 caracteres)") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(state.receiveNotes, model::onReceiveNotes, enabled = !state.receiveOrderRequestStarted, label = { Text("Notas de recepción (opcional)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("¿El equipo enciende?", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Sin revisar", true to "Sí", false to "No").forEach { (value, label) ->
                            OutlinedButton(onClick = { model.onReceivePowersOn(value) }, enabled = !state.busy) { Text(if (state.receivePowersOn == value) "✓ $label" else label) }
                        }
                    }
                }
            }
            state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (state.receiveDeviceOutcomeUncertain) item {
                Text(
                    "La respuesta al registrar el equipo se interrumpió. No vuelvas a enviarlo: verifica si quedó creado en Fixi Web. RepairShop aún no admite idempotencia en el registro de dispositivos.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            item { Button(onClick = { android.util.Log.i("FixiReceptionUI", "CTA lambda entered"); model.submitReception() }, enabled = !state.busy && !state.receiveDeviceOutcomeUncertain && state.receiveCustomerId != null && state.receiveBrand.trim().length >= 2 && state.receiveModel.trim().length >= 2 && state.receiveIssue.trim().length >= 5, modifier = Modifier.fillMaxWidth().testTag("receive_order_submit")) { Text(if (state.busy) "Guardando…" else "Crear orden y registrar recepción") } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreScreen(state: FixiUiState, model: FixiViewModel) {
    var posCustomerMenu by remember { mutableStateOf(false) }
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Text(when { state.posVisible -> "Punto de venta"; state.cashVisible -> "Caja"; state.purchasingVisible -> "Proveedores y compras"; state.reportsVisible -> "Reportes · últimos 30 días"; else -> "Más" }) }, navigationIcon = { if (state.reportsVisible || state.purchasingVisible || state.cashVisible || state.posVisible) IconButton(onClick = { when { state.posVisible -> model.closePos(); state.cashVisible -> model.closeCashRegisterScreen(); state.purchasingVisible -> model.closePurchasing(); else -> model.closeReports() } }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") } }, actions = { if (state.reportsVisible) IconButton(onClick = model::loadReports) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar reportes") }; if (state.purchasingVisible) IconButton(onClick = model::loadPurchasing) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar compras") }; if (state.cashVisible) IconButton(onClick = model::loadCashRegister) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar caja") }; if (state.posVisible) IconButton(onClick = model::loadPos) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar catálogo") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.posVisible) {
                state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
                if (state.posPendingSale == null && state.cashSession == null) item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("No hay una caja abierta para esta sucursal.", style = MaterialTheme.typography.titleSmall)
                            Text("El servidor aplicará la regla del taller al cobrar.", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = model::openCashRegister) { Text("Abrir caja") }
                        }
                    }
                }
                state.posLastSale?.let { sale ->
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Venta guardada: ${sale.code}", style = MaterialTheme.typography.titleMedium)
                                Text("${sale.currency} ${sale.total}")
                                OutlinedButton(onClick = { model.shareSaleTicket(sale) }, enabled = !state.busy) { Text("Compartir ticket") }
                            }
                        }
                    }
                }
                state.posPendingSale?.let { pending ->
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Cobro con respuesta incierta", style = MaterialTheme.typography.titleMedium)
                                Text("Reintenta exactamente el mismo cobro con su clave original. No cambies productos, cliente ni método.", style = MaterialTheme.typography.bodySmall)
                                Text(pending.body.lines.joinToString { line -> "${line.quantity} × ${line.description ?: line.inventoryItemId}" }, style = MaterialTheme.typography.bodySmall)
                                Button(onClick = model::checkoutPos, enabled = !state.busy) { Text(if (state.busy) "Verificando…" else "Reintentar cobro seguro") }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(state.posSearch, model::onPosSearch, label = { Text("Buscar SKU, código o producto") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = state.posPendingSale == null)
                    if (state.posPendingSale == null) {
                        OutlinedTextField(state.posCurrency, model::onPosCurrency, label = { Text("Moneda") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = state.posCart.isEmpty())
                    }
                }
                if (state.posPendingSale == null) {
                    if (state.posCatalog.isEmpty() && !state.busy) item { Text("No hay artículos habilitados para venta en este taller.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(state.posCatalog, key = { "pos-${it.id}" }) { item ->
                        Card(Modifier.fillMaxWidth().clickable(enabled = !state.busy) { model.addPosItem(item) }) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${item.sku}${item.category?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                                    Text(if (item.trackStock) "Disponible: ${item.available}" else "Sin control de existencias", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(item.salePrice?.let { "${item.currency ?: state.posCurrency} $it" } ?: "Sin precio", color = if (item.salePrice == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    item { Text("Carrito", style = MaterialTheme.typography.titleLarge) }
                    item {
                        Box {
                            OutlinedButton(onClick = { posCustomerMenu = true }, enabled = !state.busy) {
                                Text(state.posCustomers.firstOrNull { it.id == state.posCustomerId }?.fullName ?: "Consumidor final")
                            }
                            DropdownMenu(expanded = posCustomerMenu, onDismissRequest = { posCustomerMenu = false }) {
                                DropdownMenuItem(text = { Text("Consumidor final") }, onClick = { model.onPosCustomer(null); posCustomerMenu = false })
                                state.posCustomers.forEach { customer ->
                                    DropdownMenuItem(text = { Text(customer.fullName) }, onClick = { model.onPosCustomer(customer.id); posCustomerMenu = false })
                                }
                            }
                        }
                    }
                    state.posCart.forEach { line -> item(key = "cart-${line.item.id}") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(line.item.name); Text("${state.posCurrency} ${line.item.salePrice} c/u", style = MaterialTheme.typography.bodySmall) }
                            OutlinedButton(onClick = { model.changePosQuantity(line.item.id, line.quantity - 1) }, enabled = !state.busy) { Text("−") }
                            Text(line.quantity.toString(), Modifier.padding(horizontal = 8.dp))
                            OutlinedButton(onClick = { model.changePosQuantity(line.item.id, line.quantity + 1) }, enabled = !state.busy) { Text("+") }
                        }
                    } }
                    val total = state.posCart.sumOf { line -> line.quantity * (line.item.salePrice ?: 0.0) }
                    item { Text("Total: ${state.posCurrency} $total", style = MaterialTheme.typography.titleLarge) }
                    if (state.posCart.isNotEmpty()) item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Método de pago")
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Cash", "Transfer", "Card", "MercadoPago", "Other").forEach { method ->
                                    OutlinedButton(onClick = { model.onPosPaymentMethod(method) }, enabled = !state.busy) { Text(if (state.posPaymentMethod == method) "✓ $method" else method) }
                                }
                            }
                            OutlinedTextField(state.posPaymentReference, model::onPosPaymentReference, label = { Text("Referencia (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(onClick = model::checkoutPos, enabled = !state.busy && total > 0 && state.posCurrency.length == 3, modifier = Modifier.fillMaxWidth()) { Text(if (state.busy) "Procesando…" else "Cobrar ${state.posCurrency} $total") }
                        }
                    }
                }
            } else if (state.cashVisible) {
                state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
                val session = state.cashSession
                if (state.busy && session == null) item { CircularProgressIndicator(Modifier.padding(12.dp)) }
                if (session?.status == "Open") {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Caja #${session.number} abierta", style = MaterialTheme.typography.titleLarge)
                                Text("Fondo: ${session.currency} ${session.openingCash}")
                                Text("Abierta ${session.openedAtUtc}${session.openedByName?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                                session.summary.forEach { line -> Text("${line.method} · ${line.currency} · Entradas ${line.inflows} · Salidas ${line.outflows} · Esperado ${line.expected}", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Movimiento manual", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("Income" to "Ingreso", "Expense" to "Egreso", "Withdrawal" to "Retiro").forEach { (value, label) ->
                                        OutlinedButton(onClick = { model.onCashMovementType(value) }, enabled = !state.busy) { Text(if (state.cashMovementType == value) "✓ $label" else label) }
                                    }
                                }
                                OutlinedTextField(state.cashMovementAmount, model::onCashMovementAmount, label = { Text("Monto · ${session.currency}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("Cash", "Transfer", "Card", "MercadoPago", "Other").forEach { method ->
                                        OutlinedButton(onClick = { model.onCashMovementMethod(method) }, enabled = !state.busy) { Text(if (state.cashMovementMethod == method) "✓ $method" else method) }
                                    }
                                }
                                OutlinedTextField(state.cashMovementDescription, model::onCashMovementDescription, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.cashMovementCategory, model::onCashMovementCategory, label = { Text("Categoría (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = model::addCashMovement, enabled = !state.busy && (state.cashMovementAmount.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0 && state.cashMovementDescription.trim().length >= 2) { Text("Registrar movimiento") }
                            }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Cierre de caja", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(state.cashClosingCount, model::onCashClosingCount, label = { Text("Efectivo contado · ${session.currency}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.cashClosingNotes, model::onCashClosingNotes, label = { Text("Notas de cierre") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Text("El servidor calcula el esperado y registra la diferencia.", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = model::closeCashSession, enabled = !state.busy && (state.cashClosingCount.replace(',', '.').toDoubleOrNull() ?: -1.0) >= 0.0) { Text("Cerrar caja") }
                            }
                        }
                    }
                    session.movements.orEmpty().forEach { movement -> item { Text("${movement.createdAtUtc} · ${movement.description} · ${movement.currency} ${movement.signedAmount}", style = MaterialTheme.typography.bodySmall) } }
                } else {
                    session?.let { closed -> item { Text("Última caja #${closed.number} cerrada · Diferencia ${closed.currency} ${closed.difference ?: 0.0}") } }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Abrir caja", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(state.cashOpeningAmount, model::onCashOpeningAmount, label = { Text("Fondo inicial") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.cashCurrency, model::onCashCurrency, label = { Text("Moneda (3 letras, por ejemplo MXN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.cashNotes, model::onCashNotes, label = { Text("Notas de apertura") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Button(onClick = model::openCashSession, enabled = !state.busy && (state.cashOpeningAmount.replace(',', '.').toDoubleOrNull() ?: -1.0) >= 0.0 && state.cashCurrency.trim().length == 3) { Text("Abrir caja") }
                            }
                        }
                    }
                }
            } else if (state.purchasingVisible) {
                state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
                item { Text("Proveedores", style = MaterialTheme.typography.titleLarge) }
                if (state.busy && state.suppliers.isEmpty()) item { CircularProgressIndicator(Modifier.padding(12.dp)) }
                else if (state.suppliers.isEmpty()) item { Text("No hay proveedores activos en esta sucursal.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(state.suppliers, key = { "supplier-${it.id}" }) { supplier ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(supplier.name, style = MaterialTheme.typography.titleSmall)
                            supplier.contactName?.let { Text(it) }
                            supplier.phone?.let { Text(it) }
                            supplier.email?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
                item { Text("Órdenes de compra", style = MaterialTheme.typography.titleLarge) }
                if (state.purchaseOrders.isEmpty() && !state.busy) item { Text("No hay órdenes de compra para esta sucursal.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(state.purchaseOrders, key = { "purchase-${it.id}" }) { order ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${order.code} · ${order.status}", style = MaterialTheme.typography.titleSmall)
                            Text("${order.supplierName ?: "Proveedor"} · ${order.currency} ${order.total}")
                            order.lines.forEach { line ->
                                Text("${line.description} · ${line.receivedQuantity}/${line.quantity} recibidas", style = MaterialTheme.typography.bodySmall)
                                if (order.status == "Ordered" || order.status == "PartiallyReceived") {
                                    OutlinedTextField(
                                        value = state.purchaseReceiptQuantities[line.id].orEmpty(),
                                        onValueChange = { model.onPurchaseReceiptQuantity(line.id, it) },
                                        label = { Text("Cantidad recibida ahora") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            if (order.status == "Draft") OutlinedButton(onClick = { model.markPurchaseOrdered(order.id) }, enabled = !state.busy) { Text("Marcar como enviada") }
                            if (order.status == "Ordered" || order.status == "PartiallyReceived") Button(onClick = { model.receivePurchaseGoods(order) }, enabled = !state.busy && order.lines.any { (state.purchaseReceiptQuantities[it.id]?.toIntOrNull() ?: 0) > 0 }) { Text("Registrar recepción") }
                        }
                    }
                }
                item { Text("Android permite consultar y recibir mercancía. La creación de proveedores y compras queda pendiente porque esos POST del backend no tienen clave idempotente para reintentos seguros.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else if (!state.reportsVisible) {
                item { Text("Operación del taller", style = MaterialTheme.typography.headlineSmall) }
                item { Text("Consulta módulos que ya están conectados a RepairShop.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if ("reports" in state.account?.permissions.orEmpty()) item {
                    Card(Modifier.fillMaxWidth().clickable(onClick = model::openReports)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Reportes", style = MaterialTheme.typography.titleMedium)
                            Text("Ingresos, tiempos de reparación y cotizaciones · datos de los últimos 30 días", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if ("inventory.manage" in state.account?.permissions.orEmpty()) item {
                    Card(Modifier.fillMaxWidth().clickable(onClick = model::openPurchasing)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Proveedores y compras", style = MaterialTheme.typography.titleMedium)
                            Text("Consulta proveedores, da seguimiento a órdenes y registra recepción de mercancía", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if ("sales" in state.account?.permissions.orEmpty()) item {
                    Card(Modifier.fillMaxWidth().clickable(onClick = model::openCashRegister)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Caja", style = MaterialTheme.typography.titleMedium)
                            Text("Consultar, abrir, registrar movimientos y cerrar la caja de la sucursal", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if ("sales" in state.account?.permissions.orEmpty()) item {
                    Card(Modifier.fillMaxWidth().clickable(onClick = model::openPos)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Punto de venta", style = MaterialTheme.typography.titleMedium)
                            Text("Catálogo real, control de stock, cobro idempotente y ticket", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { Text("Reembolsos, devoluciones, facturación y administración todavía no están conectados en Android.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
                if (state.busy && state.revenueReport == null) item { CircularProgressIndicator(Modifier.padding(20.dp)) }
                state.revenueReport?.let { report ->
                    item { Text("Ingresos · ${report.period.reportingCurrency}", style = MaterialTheme.typography.titleLarge) }
                    report.totalsByCurrency.forEach { total -> item { MetricCard("Total · ${total.currency}", total.amount.toString(), Modifier.fillMaxWidth()) } }
                    item { Text("Movimientos por período", style = MaterialTheme.typography.titleMedium) }
                    items(report.rows) { row -> Text("${row.period} · ${row.currency} · ${row.method} · $${row.net}") }
                }
                state.repairTimesReport?.let { report ->
                    item { Text("Reparaciones analizadas: ${report.ordersAnalyzed}", style = MaterialTheme.typography.titleMedium) }
                    report.averageHoursToReady?.let { item { Text("Promedio hasta lista: ${"%.1f".format(it)} h") } }
                    report.averageHoursToDelivery?.let { item { Text("Promedio hasta entrega: ${"%.1f".format(it)} h") } }
                    report.bottleneck?.let { item { Text("Cuello de botella: $it") } }
                }
                state.quoteStatsReport?.let { report ->
                    item { Text("Cotizaciones · ${report.total} total", style = MaterialTheme.typography.titleMedium) }
                    item { Text("Aprobadas: ${report.approved} · Rechazadas: ${report.rejected} · Pendientes: ${report.pending} · Vencidas: ${report.expired}") }
                    report.approvalRate?.let { item { Text("Tasa de aprobación: ${"%.1f".format(it * 100)}%") } }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomersScreen(state: FixiUiState, model: FixiViewModel) {
    val canManage = "orders.manage" in state.account?.permissions.orEmpty()
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Text("Clientes") }, actions = { IconButton(onClick = model::loadCustomers) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(value = state.query, onValueChange = model::onQuery, label = { Text("Buscar clientes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = model::loadCustomers, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Buscar") }
            }
            if (canManage) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Registrar cliente", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(state.customerName, model::onCustomerName, label = { Text("Nombre completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.customerPhone, model::onCustomerPhone, label = { Text("Teléfono (mínimo 6 caracteres)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.customerEmail, model::onCustomerEmail, label = { Text("Correo (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.customerAddress, model::onCustomerAddress, label = { Text("Domicilio (opcional)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.customerNotes, model::onCustomerNotes, label = { Text("Notas internas") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Button(onClick = model::createCustomer, enabled = !state.busy && state.customerName.trim().length >= 3 && state.customerPhone.trim().length >= 6, modifier = Modifier.fillMaxWidth()) {
                            Text(if (state.busy) "Guardando…" else "Guardar cliente")
                        }
                    }
                }
            }
            state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (state.busy && state.customers.isEmpty()) item { CircularProgressIndicator(Modifier.padding(20.dp)) }
            else if (state.customers.isEmpty()) item { Text("No se encontraron clientes en esta sucursal.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else items(state.customers, key = { it.id }) { customer ->
                Card(Modifier.fillMaxWidth().clickable { model.openCustomer(customer.id) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(customer.fullName, style = MaterialTheme.typography.titleMedium)
                        Text(customer.phone, style = MaterialTheme.typography.bodyMedium)
                        customer.email?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        customer.address?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            if (state.customersHasMore) item { OutlinedButton(onClick = model::loadMoreCustomers, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(if (state.busy) "Cargando…" else "Cargar más clientes") } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerDetailScreen(state: FixiUiState, model: FixiViewModel) {
    val context = LocalContext.current
    val summary = state.customerSummary ?: return
    val customer = summary.customer
    Scaffold(
        topBar = { TopAppBar(title = { Text(customer.fullName) }, navigationIcon = { IconButton(onClick = model::closeCustomer) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver a clientes") } }, actions = { if ("orders.manage" in state.account?.permissions.orEmpty()) IconButton(onClick = model::beginCustomerEdit) { Text("Editar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.editingCustomer) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Editar datos del cliente", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(state.customerName, model::onCustomerName, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.customerPhone, model::onCustomerPhone, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.customerEmail, model::onCustomerEmail, label = { Text("Correo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.customerAddress, model::onCustomerAddress, label = { Text("Domicilio") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.customerNotes, model::onCustomerNotes, label = { Text("Notas internas") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = model::cancelCustomerEdit, enabled = !state.busy) { Text("Cancelar") }
                                Button(onClick = model::updateCustomer, enabled = !state.busy && state.customerName.trim().length >= 3 && state.customerPhone.trim().length >= 6) { Text(if (state.busy) "Guardando…" else "Guardar cambios") }
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(customer.phone, style = MaterialTheme.typography.bodyLarge)
                            customer.email?.let { Text(it) }
                            customer.address?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            customer.notes?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${android.net.Uri.encode(customer.phone)}"))) }) { Text("Llamar") }
                                val whatsapp = (customer.whatsAppNumber?.takeIf(String::isNotBlank) ?: customer.phone).filter(Char::isDigit)
                                OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$whatsapp"))) }, enabled = whatsapp.isNotBlank()) { Text("WhatsApp") }
                            }
                        }
                    }
                }
                item { Text("Resumen", style = MaterialTheme.typography.titleMedium) }
                item { Text("Órdenes abiertas: ${summary.openOrders} · Equipos: ${summary.devices.size} · Compras: ${summary.sales.size}", style = MaterialTheme.typography.bodyMedium) }
                item { Text("Equipos", style = MaterialTheme.typography.titleMedium) }
                if (summary.devices.isEmpty()) item { Text("Sin equipos registrados", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(summary.devices, key = { it.id }) { device ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(device.label ?: "${device.brand} ${device.model}", style = MaterialTheme.typography.titleSmall)
                            Text(listOfNotNull(device.serialNumber, device.imei).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            if ("orders.manage" in state.account?.permissions.orEmpty() && state.editingDevice?.id != device.id) OutlinedButton(onClick = { model.beginDeviceEdit(device) }, enabled = !state.busy) { Text("Editar equipo") }
                            if (state.editingDevice?.id == device.id) {
                                OutlinedTextField(state.deviceBrandDraft, model::onDeviceBrandDraft, label = { Text("Marca") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.deviceModelDraft, model::onDeviceModelDraft, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.deviceLabelDraft, model::onDeviceLabelDraft, label = { Text("Nombre visible") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.deviceSerialDraft, model::onDeviceSerialDraft, label = { Text("Número de serie") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.deviceImeiDraft, model::onDeviceImeiDraft, label = { Text("IMEI") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.deviceNotesDraft, model::onDeviceNotesDraft, label = { Text("Notas") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = model::cancelDeviceEdit, enabled = !state.busy) { Text("Cancelar") }
                                    Button(onClick = model::saveDeviceEdit, enabled = !state.busy && state.deviceBrandDraft.trim().length >= 2 && state.deviceModelDraft.trim().length >= 2) { Text("Guardar equipo") }
                                }
                            }
                        }
                    }
                }
                item { Text("Historial de órdenes", style = MaterialTheme.typography.titleMedium) }
                if (summary.orders.isEmpty()) item { Text("Sin órdenes registradas", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(summary.orders, key = { it.id }) { order ->
                    Card(Modifier.fillMaxWidth().clickable { model.openOrder(order.id) }) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${order.code} · ${order.status}", style = MaterialTheme.typography.titleSmall)
                            Text(order.deviceLabel)
                            Text(order.issueDescription, style = MaterialTheme.typography.bodySmall)
                            Text("Saldo: ${order.currency} ${order.balance}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                item { Text("Ventas", style = MaterialTheme.typography.titleMedium) }
                if (summary.sales.isEmpty()) item { Text("Sin ventas registradas", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(summary.sales, key = { it.id }) { sale -> Text("${sale.code} · ${sale.status} · ${sale.currency} ${sale.total}") }
            }
            state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryScreen(state: FixiUiState, model: FixiViewModel) {
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Text("Inventario") }, actions = { IconButton(onClick = model::loadInventory) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                OutlinedTextField(value = state.query, onValueChange = model::onQuery, label = { Text("Buscar por nombre o SKU") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = model::loadInventory, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Buscar inventario") }
            }
            state.inventoryAdjustmentItem?.let { selected -> item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Ajustar ${selected.name}", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = model::closeInventoryItem) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cerrar ajuste") }
                        }
                        Text("Disponible: ${selected.availableQuantity} · En mano: ${selected.quantityOnHand}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Manual", "Purchase", "Correction", "Return").forEach { type ->
                                OutlinedButton(onClick = { model.onInventoryAdjustmentType(type) }, enabled = !state.busy) { Text(if (state.inventoryAdjustmentType == type) "✓ $type" else type) }
                            }
                        }
                        OutlinedTextField(state.inventoryAdjustmentDelta, model::onInventoryAdjustmentDelta, label = { Text("Cambio de cantidad · + agrega / − resta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.inventoryAdjustmentReason, model::onInventoryAdjustmentReason, label = { Text("Motivo (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = model::submitInventoryAdjustment, enabled = !state.busy && "inventory.manage" in state.account?.permissions.orEmpty() && selected.trackStock && (state.inventoryAdjustmentDelta.toIntOrNull() ?: 0) != 0) { Text(if (state.busy) "Guardando…" else "Guardar ajuste") }
                        Text("Movimientos recientes", style = MaterialTheme.typography.titleSmall)
                        state.inventoryAdjustments.forEach { movement -> Text("${movement.createdAtUtc} · ${movement.type} · ${movement.deltaQuantity}${movement.reason?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            } }
            state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (state.busy && state.inventory.isEmpty()) item { CircularProgressIndicator(Modifier.padding(20.dp)) }
            else if (state.inventory.isEmpty()) item { Text("No hay artículos que coincidan en esta sucursal.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else items(state.inventory, key = { it.id }) { item ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            Text("SKU ${item.sku}${item.category?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            item.location?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(item.availableQuantity.toString(), style = MaterialTheme.typography.headlineSmall, color = if (item.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            Text(if (item.isLowStock) "Stock bajo" else "Disponible", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (item.reservedQuantity > 0) Text("${item.reservedQuantity} reservadas", style = MaterialTheme.typography.labelSmall)
                            if ("inventory.manage" in state.account?.permissions.orEmpty()) OutlinedButton(onClick = { model.openInventoryItem(item) }, enabled = !state.busy) { Text("Movimientos / ajuste") }
                        }
                    }
                }
            }
            if (state.inventoryHasMore) item { OutlinedButton(onClick = model::loadMoreInventory, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(if (state.busy) "Cargando…" else "Cargar más artículos") } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogsScreen(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Text("Catálogos") }, actions = { IconButton(onClick = model::loadWorkspace) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Consulta la información de tu taller", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                Card(Modifier.fillMaxWidth().clickable { model.selectSection(FixiSection.Customers) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Clientes", style = MaterialTheme.typography.titleMedium)
                        Text("Busca clientes y abre su historial real de equipos, órdenes y ventas.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth().clickable { model.selectSection(FixiSection.Inventory) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Inventario", style = MaterialTheme.typography.titleMedium)
                        Text("Consulta existencias, SKU, stock bajo y movimientos del taller.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (account.permissions.any { it in setOf("sales", "inventory.manage") }) item {
                Card(Modifier.fillMaxWidth().clickable { model.selectSection(FixiSection.More) }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Ventas, caja y compras", style = MaterialTheme.typography.titleMedium)
                        Text("Abre las operaciones disponibles para tu usuario y esta sucursal.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsScreen(state: FixiUiState, model: FixiViewModel) {
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Text("Notificaciones") }, actions = { IconButton(onClick = model::loadNotifications) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (state.busy && state.notifications.isEmpty()) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.padding(20.dp)) } }
            if (!state.busy && state.notifications.isEmpty() && state.error == null) item { Text("No hay mensajes en la cola de este taller.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.notifications, key = { it.id }) { notification ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(notification.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(notification.status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${notification.channel} · ${notification.recipient}", style = MaterialTheme.typography.bodySmall)
                        Text(notification.body, style = MaterialTheme.typography.bodyMedium)
                        Text("Intentos: ${notification.attemptCount} · ${notification.createdAtUtc}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        notification.lastError?.let { Text("Último error: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        if (notification.status != "Sent") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { model.retryNotification(notification.id) }, enabled = !state.busy) { Text("Reintentar") }
                                OutlinedButton(onClick = { model.cancelNotification(notification.id) }, enabled = !state.busy && notification.status != "Cancelled") { Text("Cancelar") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkshopSettingsScreen(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    val settings = state.shopSettings
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        topBar = { TopAppBar(title = { Text("Configuración") }, actions = { IconButton(onClick = model::loadShopSettings) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (state.busy && settings == null) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.padding(20.dp)) } }
            settings?.let { shop ->
                item { Text(shop.name, style = MaterialTheme.typography.headlineSmall) }
                item { Text(listOfNotNull(shop.phone, shop.email, shop.addressLine, shop.city, shop.country).joinToString(" · ").ifBlank { "Datos de contacto no configurados" }, style = MaterialTheme.typography.bodyMedium) }
                item { MetricCard("Moneda predeterminada", shop.defaultCurrency, Modifier.fillMaxWidth()) }
                item { MetricCard("Moneda de reportes", shop.reportingCurrency, Modifier.fillMaxWidth()) }
                item { MetricCard("Zona horaria", shop.timeZone, Modifier.fillMaxWidth()) }
                item { MetricCard("Garantía predeterminada", "${shop.defaultWarrantyDays} días", Modifier.fillMaxWidth()) }
                item { MetricCard("Vigencia de cotización", "${shop.quoteValidityDays} días", Modifier.fillMaxWidth()) }
                item { MetricCard("Mensajería del taller", if (shop.notificationsEnabled) "Activada · ${shop.defaultNotificationChannel}" else "Desactivada", Modifier.fillMaxWidth()) }
                item { Text("Estos valores vienen de RepairShop. La edición administrativa completa no está disponible en Android.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            if (account.shops.size > 1) {
                item { Text("Talleres y sucursales autorizados", style = MaterialTheme.typography.titleLarge) }
                items(account.shops, key = { it.shopId }) { shop ->
                    Card(Modifier.fillMaxWidth().clickable(enabled = !state.busy && shop.shopId != account.user.shopId) { model.switchShop(shop.shopId) }) {
                        Column(Modifier.padding(14.dp)) {
                            Text(shop.shopName, style = MaterialTheme.typography.titleSmall)
                            Text("${shop.role}${if (shop.shopId == account.user.shopId) " · Activo" else ""}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item { OutlinedButton(onClick = model::logout, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") } }
        }
    }
}

@Composable
private fun FixiBottomBar(current: FixiSection, onSelect: (FixiSection) -> Unit) {
    val items = listOf(
        FixiSection.Home to Icons.Rounded.Home,
        FixiSection.Reports to Icons.Rounded.Assessment,
        FixiSection.Orders to Icons.Rounded.ListAlt,
        FixiSection.Catalogs to Icons.Rounded.Category,
        FixiSection.Notifications to Icons.Rounded.Notifications,
        FixiSection.Settings to Icons.Rounded.Settings,
    )
    val selectedSection = when (current) {
        FixiSection.Customers, FixiSection.Inventory, FixiSection.More -> FixiSection.Catalogs
        else -> current
    }
    NavigationBar {
        items.forEach { (section, icon) ->
            NavigationBarItem(selected = selectedSection == section, onClick = { onSelect(section) }, icon = { Icon(icon, contentDescription = section.label) }, label = { Text(section.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.testTag("nav_${section.name.lowercase()}"))
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier.padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp)) { Text(value, style = MaterialTheme.typography.headlineSmall); Text(title, style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
private fun OrderCard(order: RepairOrder, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(order.code, style = MaterialTheme.typography.titleMedium); Text(order.statusLabel, color = if (order.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
            Text(order.customerName, style = MaterialTheme.typography.bodyLarge)
            Text(order.deviceLabel, style = MaterialTheme.typography.bodyMedium)
            Text(order.issueDescription, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            order.assignedTechnicianName?.let { Text("Técnico: $it", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetail(state: FixiUiState, model: FixiViewModel) {
    val order = state.selectedOrder ?: return
    val context = LocalContext.current
    var technicianMenu by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val evidencePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let(model::uploadOrderEvidence) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { accepted ->
        cameraUri?.takeIf { accepted }?.let(model::uploadOrderEvidence)
        cameraUri = null
    }
    LaunchedEffect(state.sharePdfUri) {
        val uri = state.sharePdfUri?.let(android.net.Uri::parse) ?: return@LaunchedEffect
        val share = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(share, "Compartir documento Fixi"))
        model.consumeSharedPdf()
    }
    Scaffold(topBar = { TopAppBar(title = { Text(order.code) }, navigationIcon = { IconButton(onClick = model::closeOrder) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp).testTag("order_detail_list"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(order.statusLabel, style = MaterialTheme.typography.headlineSmall)
                Text(order.customerName)
                Text(order.customerPhone)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${android.net.Uri.encode(order.customerPhone)}"))) }) { Text("Llamar cliente") }
                    val phone = order.customerPhone.filter(Char::isDigit)
                    OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$phone"))) }, enabled = phone.isNotBlank()) { Text("WhatsApp") }
                }
                Text(order.deviceLabel)
                Text(order.issueDescription)
                Text("Prioridad: ${order.priority}")
                order.assignedTechnicianName?.let { Text("Técnico: $it") }
                if ("orders.manage" in state.account?.permissions.orEmpty()) {
                    OutlinedButton(onClick = model::beginOrderEdit, enabled = !state.busy) { Text("Editar orden") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { model.shareOrderDocument("intake") }, enabled = !state.busy) { Text("Comprobante recepción") }
                    if (order.warrantyDays != null) OutlinedButton(onClick = { model.shareOrderDocument("warranty") }, enabled = !state.busy) { Text("Certificado garantía") }
                }
            }
            if (state.editingOrder) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Editar datos de la orden", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(state.orderIssueDraft, model::onOrderIssueDraft, label = { Text("Falla reportada") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.orderNotesDraft, model::onOrderNotesDraft, label = { Text("Notas") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(state.orderWarrantyDaysDraft, model::onOrderWarrantyDaysDraft, label = { Text("Días de garantía (vacío para conservar sin cambio)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = model::cancelOrderEdit, enabled = !state.busy) { Text("Cancelar") }
                            Button(onClick = model::saveOrderEdit, enabled = !state.busy && state.orderIssueDraft.trim().length >= 5 && (state.orderWarrantyDaysDraft.isBlank() || state.orderWarrantyDaysDraft.toIntOrNull() != null)) { Text("Guardar") }
                        }
                    }
                }
            }
            if (order.underWarranty && "orders.manage" in state.account?.permissions.orEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Garantía vigente", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = model::toggleWarrantyClaimEditor, enabled = !state.busy) { Text(if (state.warrantyClaimEditorVisible) "Cerrar reingreso" else "Registrar reingreso por garantía") }
                        if (state.warrantyClaimEditorVisible) {
                            OutlinedTextField(state.warrantyClaimDescription, model::onWarrantyClaimDescription, label = { Text("Falla del reingreso") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.warrantyClaimNotes, model::onWarrantyClaimNotes, label = { Text("Notas (opcional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            Button(onClick = model::createWarrantyClaim, enabled = !state.busy && state.warrantyClaimDescription.trim().length >= 5) { Text("Crear orden de garantía") }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Cotizaciones", style = MaterialTheme.typography.titleMedium)
                        state.orderQuotes.forEach { quote ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Versión ${quote.version} · ${quote.statusLabel} · ${quote.currency} ${quote.total}", style = MaterialTheme.typography.titleSmall)
                                quote.items.forEach { line -> Text("${line.description} · ${line.quantity} × ${line.unitPrice}", style = MaterialTheme.typography.bodySmall) }
                                quote.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                OutlinedButton(onClick = { model.shareOrderDocument("quote", quoteId = quote.id) }, enabled = !state.busy) { Text("Compartir PDF") }
                                if ("orders.work" in state.account?.permissions.orEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (quote.status == "Draft") OutlinedButton(onClick = { model.sendQuote(quote.id) }, enabled = !state.busy) { Text("Enviar") }
                                        if (quote.status == "Draft" || quote.status == "Sent") {
                                            OutlinedButton(onClick = { model.decideQuote(quote.id, true) }, enabled = !state.busy) { Text("Aprobada") }
                                            OutlinedButton(onClick = { model.decideQuote(quote.id, false) }, enabled = !state.busy) { Text("Rechazada") }
                                        }
                                    }
                                }
                            }
                        }
                        if (state.orderQuotes.isEmpty()) Text("No hay cotizaciones guardadas.", style = MaterialTheme.typography.bodySmall)
                        if ("orders.work" in state.account?.permissions.orEmpty() && order.status !in setOf("Delivered", "Cancelled")) {
                            OutlinedButton(onClick = model::toggleQuoteEditor, enabled = !state.busy) { Text(if (state.quoteEditorVisible) "Cerrar nueva cotización" else "Nueva cotización") }
                            if (state.quoteEditorVisible) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Labor", "Part", "Other").forEach { kind ->
                                        OutlinedButton(onClick = { model.onQuoteKind(kind) }, enabled = !state.busy) { Text(if (state.quoteKind == kind) "✓ $kind" else kind) }
                                    }
                                }
                                OutlinedTextField(state.quoteDescription, model::onQuoteDescription, label = { Text("Concepto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(state.quotePrice, model::onQuotePrice, label = { Text("Precio (${order.currency})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = model::createQuote, enabled = !state.busy && state.quoteDescription.trim().length >= 2 && (state.quotePrice.toDoubleOrNull() ?: 0.0) >= 0.0 && state.quotePrice.isNotBlank()) { Text("Guardar cotización") }
                            }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pagos y saldo", style = MaterialTheme.typography.titleMedium)
                        val f = state.orderFinancials
                        if (f != null) {
                            Text("Total: ${f.currency} ${f.total} · Pagado: ${f.currency} ${f.paid} · Saldo: ${f.currency} ${f.balanceDue}")
                        } else Text("No se pudo cargar el resumen financiero.", style = MaterialTheme.typography.bodySmall)
                        state.orderPayments.forEach { payment ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${payment.type} · ${payment.currency} ${payment.amount} · ${payment.method}${payment.reference?.let { " · $it" } ?: ""}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                if (payment.type == "Payment") Text("Recibo", Modifier.clickable { model.shareOrderDocument("payment", paymentId = payment.id) }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if ("sales" in state.account?.permissions.orEmpty() && (f?.balanceDue ?: 0.0) > 0) {
                            OutlinedButton(onClick = model::togglePaymentEditor, enabled = !state.busy) { Text(if (state.paymentEditorVisible) "Cerrar pago" else "Registrar pago") }
                            if (state.paymentEditorVisible) {
                                OutlinedTextField(state.paymentAmount, model::onPaymentAmount, label = { Text("Monto en ${f?.currency ?: order.currency}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("Cash", "Transfer", "Card", "MercadoPago", "Other").forEach { method ->
                                        OutlinedButton(onClick = { model.onPaymentMethod(method) }, enabled = !state.busy) { Text(if (state.paymentMethod == method) "✓ $method" else method) }
                                    }
                                }
                                OutlinedTextField(state.paymentReference, model::onPaymentReference, label = { Text("Referencia (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("El servidor valida el saldo y registra efectivo en la caja abierta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = model::addOrderPayment, enabled = !state.busy && (state.paymentAmount.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0 && (state.paymentAmount.replace(',', '.').toDoubleOrNull() ?: Double.MAX_VALUE) <= (f?.balanceDue ?: 0.0)) { Text("Confirmar pago") }
                            }
                        }
                    }
                }
            }
            if ("orders.work" in state.account?.permissions.orEmpty() || "sales" in state.account?.permissions.orEmpty()) {
                item { Text("Avanzar orden", style = MaterialTheme.typography.titleMedium) }
                state.statusWhatsAppUrl?.let { link ->
                    val uri = android.net.Uri.parse(link)
                    if (uri.scheme == "https" && uri.host in setOf("wa.me", "api.whatsapp.com")) item {
                        OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir mensaje de actualización en WhatsApp") }
                    }
                }
                items(order.allowedNextStatuses) { status ->
                    Button(onClick = { model.changeStatus(status) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(status.replace('_', ' ')) }
                }
            }
            if ("orders.manage" in state.account?.permissions.orEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recepción y estado físico", style = MaterialTheme.typography.titleMedium)
                        ChecklistChoice("Enciende", state.receptionChecklist.powersOn) { model.onReceptionChecklist(state.receptionChecklist.copy(powersOn = it)) }
                        ChecklistChoice("Carga", state.receptionChecklist.chargingOk) { model.onReceptionChecklist(state.receptionChecklist.copy(chargingOk = it)) }
                        ChecklistChoice("Pantalla", state.receptionChecklist.screenOk) { model.onReceptionChecklist(state.receptionChecklist.copy(screenOk = it)) }
                        ChecklistChoice("Cámaras", state.receptionChecklist.camerasOk) { model.onReceptionChecklist(state.receptionChecklist.copy(camerasOk = it)) }
                        ChecklistChoice("Bocinas", state.receptionChecklist.speakersOk) { model.onReceptionChecklist(state.receptionChecklist.copy(speakersOk = it)) }
                        ChecklistChoice("Micrófono", state.receptionChecklist.microphoneOk) { model.onReceptionChecklist(state.receptionChecklist.copy(microphoneOk = it)) }
                        ChecklistChoice("Botones", state.receptionChecklist.buttonsOk) { model.onReceptionChecklist(state.receptionChecklist.copy(buttonsOk = it)) }
                        ChecklistChoice("Face ID", state.receptionChecklist.faceIdOk) { model.onReceptionChecklist(state.receptionChecklist.copy(faceIdOk = it)) }
                        ChecklistChoice("Huella", state.receptionChecklist.fingerprintOk) { model.onReceptionChecklist(state.receptionChecklist.copy(fingerprintOk = it)) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Bloqueo en nube", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Unknown" to "?", "On" to "Activo", "Off" to "Inactivo").forEach { (value, label) ->
                                    OutlinedButton(onClick = { model.onReceptionChecklist(state.receptionChecklist.copy(cloudLock = value)) }, enabled = !state.busy) { Text(if (state.receptionChecklist.cloudLock == value) "✓ $label" else label) }
                                }
                            }
                        }
                        OutlinedTextField(value = state.receptionChecklist.batteryPercent?.toString().orEmpty(), onValueChange = { model.onReceptionChecklist(state.receptionChecklist.copy(batteryPercent = it.toIntOrNull()?.coerceIn(0, 100))) }, label = { Text("Batería (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = state.receptionChecklist.cosmeticNotes.orEmpty(), onValueChange = { model.onReceptionChecklist(state.receptionChecklist.copy(cosmeticNotes = it.ifBlank { null })) }, label = { Text("Observaciones cosméticas") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Button(onClick = model::saveReceptionChecklist, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Guardar checklist de recepción") }
                    }
                }
            }
            if ("orders.work" in state.account?.permissions.orEmpty() && order.status in setOf("InProgress", "Testing", "WaitingParts")) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Control de calidad de salida", style = MaterialTheme.typography.titleMedium)
                        Text("La aprobación es necesaria para pasar la orden a lista para retirar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ChecklistChoice("Enciende", state.qaChecklist.powersOn) { model.onQaChecklist(state.qaChecklist.copy(powersOn = it)) }
                        ChecklistChoice("Pantalla", state.qaChecklist.screenOk) { model.onQaChecklist(state.qaChecklist.copy(screenOk = it)) }
                        ChecklistChoice("Táctil", state.qaChecklist.touchOk) { model.onQaChecklist(state.qaChecklist.copy(touchOk = it)) }
                        ChecklistChoice("Cámaras", state.qaChecklist.camerasOk) { model.onQaChecklist(state.qaChecklist.copy(camerasOk = it)) }
                        ChecklistChoice("Audio", state.qaChecklist.audioOk) { model.onQaChecklist(state.qaChecklist.copy(audioOk = it)) }
                        ChecklistChoice("Micrófono", state.qaChecklist.microphoneOk) { model.onQaChecklist(state.qaChecklist.copy(microphoneOk = it)) }
                        ChecklistChoice("Botones", state.qaChecklist.buttonsOk) { model.onQaChecklist(state.qaChecklist.copy(buttonsOk = it)) }
                        ChecklistChoice("Carga", state.qaChecklist.chargingOk) { model.onQaChecklist(state.qaChecklist.copy(chargingOk = it)) }
                        ChecklistChoice("Conectividad", state.qaChecklist.connectivityOk) { model.onQaChecklist(state.qaChecklist.copy(connectivityOk = it)) }
                        ChecklistChoice("Biometría", state.qaChecklist.biometricsOk) { model.onQaChecklist(state.qaChecklist.copy(biometricsOk = it)) }
                        OutlinedTextField(value = state.qaChecklist.batteryHealthPercent?.toString().orEmpty(), onValueChange = { model.onQaChecklist(state.qaChecklist.copy(batteryHealthPercent = it.toIntOrNull()?.coerceIn(0, 100))) }, label = { Text("Salud de batería (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = state.qaChecklist.notes.orEmpty(), onValueChange = { model.onQaChecklist(state.qaChecklist.copy(notes = it.ifBlank { null })) }, label = { Text("Notas de calidad") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { model.saveQaChecklist(false) }, enabled = !state.busy) { Text("Guardar revisión") }
                            Button(onClick = { model.saveQaChecklist(true) }, enabled = !state.busy) { Text("Aprobar QA") }
                        }
                    }
                }
            }
            item { Text("Evidencias", style = MaterialTheme.typography.titleMedium) }
            if (state.orderEvidence.isEmpty()) item { Text("No hay archivos adjuntos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.orderEvidence, key = { it.id }) { evidence ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(evidence.fileName ?: evidence.label ?: "Archivo adjunto")
                        evidence.createdAtUtc.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            if ("orders.work" in state.account?.permissions.orEmpty()) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val directory = java.io.File(context.cacheDir, "fixi-camera").apply { mkdirs() }
                        val file = java.io.File.createTempFile("evidence_", ".jpg", directory)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                        cameraUri = uri
                        camera.launch(uri)
                    }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Tomar foto") }
                    Button(onClick = { evidencePicker.launch("image/*") }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Elegir foto") }
                }
            }
            item { Text("Notas", style = MaterialTheme.typography.titleMedium) }
            if (state.orderNotes.isEmpty()) item { Text("Sin notas registradas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.orderNotes, key = { it.id }) { note ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(note.body)
                        Text(note.createdByName ?: note.createdAtUtc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if ("orders.work" in state.account?.permissions.orEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = state.newOrderNote, onValueChange = model::onNewOrderNote, label = { Text("Agregar nota interna") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(onClick = model::addOrderNote, enabled = !state.busy && state.newOrderNote.trim().length >= 2, modifier = Modifier.fillMaxWidth()) { Text("Guardar nota") }
                }
            }
            item { Text("Historial", style = MaterialTheme.typography.titleMedium) }
            if ("orders.work" in state.account?.permissions.orEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Asignación técnica", style = MaterialTheme.typography.titleMedium)
                        Box {
                            OutlinedButton(onClick = { technicianMenu = true }, enabled = !state.busy) {
                                Text(state.technicians.firstOrNull { it.id == state.selectedTechnicianId }?.displayName ?: "Sin asignar")
                            }
                            DropdownMenu(expanded = technicianMenu, onDismissRequest = { technicianMenu = false }) {
                                DropdownMenuItem(text = { Text("Sin asignar") }, onClick = { model.onTechnicianSelected(null); technicianMenu = false })
                                state.technicians.filter { it.isActive }.forEach { tech ->
                                    DropdownMenuItem(text = { Text("${tech.displayName} · ${tech.role}") }, onClick = { model.onTechnicianSelected(tech.id); technicianMenu = false })
                                }
                            }
                        }
                        Button(onClick = model::saveTechnicianPlan, enabled = !state.busy && state.selectedTechnicianId != order.assignedTechnicianId, modifier = Modifier.fillMaxWidth()) { Text("Guardar asignación") }
                    }
                }
            }
            if (state.loadingDetail) item { CircularProgressIndicator() }
            items(state.history) { event ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text("${event.fromStatus} → ${event.toStatus}"); Text(event.changedAtUtc, style = MaterialTheme.typography.bodySmall); event.changedByName?.let { Text(it, style = MaterialTheme.typography.labelSmall) }; event.reason?.let { Text(it) } } }
            }
            state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
    }
}

@Composable
private fun ChecklistChoice(label: String, value: Boolean?, onChange: (Boolean?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf<Pair<Boolean?, String>>(null to "—", true to "Sí", false to "No").forEach { (choice, title) ->
                OutlinedButton(onClick = { onChange(choice) }, modifier = Modifier.weight(1f)) { Text(if (value == choice) "✓ $title" else title) }
            }
        }
    }
}

