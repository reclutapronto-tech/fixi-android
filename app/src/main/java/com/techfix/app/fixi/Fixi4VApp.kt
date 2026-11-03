package com.techfix.app.fixi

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun Fixi4VApp(model: FixiViewModel = viewModel()) {
    val state by model.state.collectAsState()
    when {
        state.account == null -> FixiLogin(state, model)
        state.receivingOrder -> ReceiveOrderScreen(state, model)
        state.selectedOrder != null -> OrderDetail(state, model)
        state.currentSection == FixiSection.Home -> WorkshopHome(state, model)
        state.currentSection == FixiSection.Orders -> OrdersScreen(state, model)
        state.currentSection == FixiSection.Customers -> CustomersScreen(state, model)
        state.currentSection == FixiSection.Inventory -> InventoryScreen(state, model)
        else -> ComingSoonScreen(state, model)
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
                    if (account.shops.size > 1) Text(account.user.shopName ?: "Sucursal", modifier = Modifier.clickable { branchPicker = !branchPicker }.padding(8.dp), style = MaterialTheme.typography.labelMedium)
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
            item { Button(onClick = model::receiveOrder, enabled = !state.busy && !state.receiveDeviceOutcomeUncertain && state.receiveCustomerId != null && state.receiveBrand.trim().length >= 2 && state.receiveModel.trim().length >= 2 && state.receiveIssue.trim().length >= 5, modifier = Modifier.fillMaxWidth()) { Text(if (state.busy) "Guardando…" else "Crear orden y registrar recepción") } }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ComingSoonScreen(state: FixiUiState, model: FixiViewModel) {
    val title = state.currentSection.label
    Scaffold(bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) }, topBar = { TopAppBar(title = { Text(title) }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("Esta sección móvil requiere conectar sus contratos y permisos de Fixi 4V. No hay datos de demostración.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(customer.fullName, style = MaterialTheme.typography.titleMedium)
                        Text(customer.phone, style = MaterialTheme.typography.bodyMedium)
                        customer.email?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        customer.address?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FixiBottomBar(current: FixiSection, onSelect: (FixiSection) -> Unit) {
    val items = listOf(
        FixiSection.Home to Icons.Rounded.Home,
        FixiSection.Orders to Icons.Rounded.ListAlt,
        FixiSection.Customers to Icons.Rounded.People,
        FixiSection.Inventory to Icons.Rounded.Inventory2,
        FixiSection.More to Icons.Rounded.MoreHoriz,
    )
    NavigationBar {
        items.forEach { (section, icon) ->
            NavigationBarItem(selected = current == section, onClick = { onSelect(section) }, icon = { Icon(icon, contentDescription = section.label) }, label = { Text(section.label, maxLines = 1) })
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
    var technicianMenu by remember { mutableStateOf(false) }
    val evidencePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let(model::uploadOrderEvidence) }
    Scaffold(topBar = { TopAppBar(title = { Text(order.code) }, navigationIcon = { IconButton(onClick = model::closeOrder) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text(order.statusLabel, style = MaterialTheme.typography.headlineSmall); Text(order.customerName); Text(order.customerPhone); Text(order.deviceLabel); Text(order.issueDescription); Text("Prioridad: ${order.priority}"); order.assignedTechnicianName?.let { Text("Técnico: $it") }; Text("Saldo: ${order.currency} ${order.balanceDue}") }
            if ("orders.work" in state.account?.permissions.orEmpty() || "sales" in state.account?.permissions.orEmpty()) {
                item { Text("Avanzar orden", style = MaterialTheme.typography.titleMedium) }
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
                Button(onClick = { evidencePicker.launch("image/*") }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Agregar foto desde el celular") }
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

