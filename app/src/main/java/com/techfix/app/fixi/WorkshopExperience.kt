package com.techfix.app.fixi

import com.techfix.app.core.designsystem.FixiV5TopTitle
import com.techfix.app.core.designsystem.FixiV5Empty
import com.techfix.app.core.designsystem.FixiV5Metric
import com.techfix.app.core.designsystem.FixiV5SectionTitle
import com.techfix.app.core.designsystem.FixiV5PageIntro
import com.techfix.app.core.designsystem.FixoraTheme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

internal fun workshopMoney(amount: Double, currency: String): String = runCatching {
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).apply {
        this.currency = Currency.getInstance(currency)
    }.format(amount)
}.getOrElse { "$currency $amount" }

@Composable
internal fun WorkshopLogin(state: FixiUiState, model: FixiViewModel) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(Icons.Rounded.Build, null, Modifier.padding(20.dp).size(36.dp), tint = FixoraTheme.primaryOnSurface)
            }
            FixiV5PageIntro("ACCESO SEGURO", "Bienvenido a FIXI", "Todas las reparaciones de tu taller, bajo control")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(state.email, model::onEmail, label = { Text("Correo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(state.password, model::onPassword, label = { Text("Contraseña") }, singleLine = true,
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (visible) "Ocultar contraseña" else "Mostrar contraseña")
                } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focus.clearFocus()
                    if (!state.busy && state.email.isNotBlank() && state.password.isNotBlank()) model.login()
                }), modifier = Modifier.fillMaxWidth())
            state.error?.let { WorkshopError(it) }
            Button(onClick = { focus.clearFocus(); model.login() },
                enabled = !state.busy && state.email.isNotBlank() && state.password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("login_submit")) {
                if (state.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text("Iniciar sesión")
            }
            Text("Usa tu cuenta de Fixi. Trabajarás con los datos y permisos de tu taller.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun WorkshopError(message: String) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.ErrorOutline, null)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ActionMetric(title: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FixiV5Metric(title = title, value = value, onClick = onClick, modifier = modifier)
}

@Composable
private fun ReceptionProgress(step: Int) {
    val labels = listOf("Cliente", "Equipo", "Confirmar")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("RECEPCIÓN · PASO ${step + 1}/3", style = MaterialTheme.typography.labelLarge,
                color = FixoraTheme.primaryOnSurface, fontWeight = FontWeight.Bold)
            Text(labels[step.coerceIn(0,2)], style = MaterialTheme.typography.titleSmall)
        }
        LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { index, label ->
                Surface(modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = if (index <= step) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp,
                        if (index == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (index < step) "✓" else "${index + 1}", fontWeight = FontWeight.Bold,
                            color = if (index <= step) FixoraTheme.primaryOnSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(label, style = MaterialTheme.typography.labelSmall,
                            color = if (index <= step) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkshopOverview(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    var branches by remember { mutableStateOf(false) }
    Scaffold(bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) }, topBar = {
        TopAppBar(title = { Column {
            FixiV5TopTitle(account.user.shopName ?: "Mi taller", "FIXI / RESUMEN")
        } }, actions = {
            if (account.shops.size > 1) IconButton(onClick = { branches = true }, modifier = Modifier.testTag("branch_picker")) {
                Icon(Icons.Rounded.Storefront, "Cambiar taller")
            }
            DropdownMenu(expanded = branches, onDismissRequest = { branches = false }) {
                account.shops.forEach { shop -> DropdownMenuItem(text = { Text(shop.shopName) }, onClick = {
                    branches = false
                    if (shop.shopId != account.user.shopId) model.switchShop(shop.shopId)
                }) }
            }
            IconButton(onClick = model::loadWorkspace) { Icon(Icons.Rounded.Refresh, "Actualizar") }
        })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("dashboard_list"), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { FixiV5PageIntro("OPERACIÓN DEL TALLER", "Hola, ${account.user.displayName.substringBefore(' ')}",
                account.user.shopName ?: "Todas tus reparaciones bajo control") }
            if ("orders.manage" in account.permissions) item {
                Card(onClick = { model.startReception() }, enabled = !state.busy,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_reception_cta")) {
                    Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ACCIÓN PRINCIPAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            Text("Recibir equipo", style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                            Text("Inicia una nueva orden", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary)
                        }
                        Icon(Icons.Rounded.AddCircle, "Recibir equipo", Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            item { FixiV5SectionTitle("Indicadores", "Actualizados desde tu taller") }
            state.error?.let { item { WorkshopError(it) } }
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            state.summary?.let { summary ->
                item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionMetric("Órdenes abiertas", (if (account.user.role == "Tech") summary.myOpenOrders else summary.openOrders).toString(), { model.selectSection(FixiSection.Orders) }, Modifier.weight(1f))
                    ActionMetric("Listas", summary.readyOrders.toString(), { model.openOrderBoard() }, Modifier.weight(1f))
                } }
                item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionMetric("Atrasadas", summary.overdueOrders.toString(), { model.openOrderBoard() }, Modifier.weight(1f))
                    ActionMetric("Stock bajo", summary.lowStockItems.toString(), { model.selectSection(FixiSection.Inventory) }, Modifier.weight(1f))
                } }
                if ("reports" in account.permissions) summary.today?.let { today ->
                    item { FixiV5SectionTitle("Ingresos de hoy", "Por moneda") }
                    items(today.byCurrency) { amount ->
                        ActionMetric(amount.currency, workshopMoney(amount.amount, amount.currency), model::openReports, Modifier.fillMaxWidth())
                    }
                }
            }
            item { FixiV5SectionTitle("Trabajo activo", "Órdenes que necesitan seguimiento", "Ver todas") { model.selectSection(FixiSection.Orders) } }
            if (!state.busy && state.orders.isEmpty()) item {
                FixiV5Empty("Sin órdenes abiertas", "Las nuevas reparaciones aparecerán aquí.", modifier = Modifier.testTag("dashboard_empty_orders"),
                    actionLabel = if ("orders.manage" in account.permissions) "Recibir equipo" else null,
                    onAction = if ("orders.manage" in account.permissions) ({ model.startReception() }) else null)
            }
            items(state.orders.take(5), key = { it.id }) { order -> OrderCard(order) { model.openOrder(order.id) } }
            if ("sales" in account.permissions) item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = model::openPos, modifier = Modifier.weight(1f)) { Text("Nueva venta") }
                OutlinedButton(onClick = model::openCashRegister, modifier = Modifier.weight(1f)) { Text("Caja y cierre") }
            } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkshopOrders(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    Scaffold(bottomBar = { FixiBottomBar(state.currentSection, model::selectSection) },
        floatingActionButton = { if ("orders.manage" in account.permissions) ExtendedFloatingActionButton(
            onClick = { model.startReception() }, icon = { Icon(Icons.Rounded.Add, "Recibir equipo") }, text = { Text("Recibir equipo") }) },
        topBar = { TopAppBar(title = { Text("Órdenes", fontWeight = FontWeight.Bold) }, actions = {

            IconButton(onClick = { if (state.showOrderBoard) model.loadOrderBoard() else model.searchOrders() }) { Icon(Icons.Rounded.Refresh, "Actualizar") }
        }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FixiV5PageIntro("REPARACIONES", "Órdenes del taller", "Consulta por estado, cliente y equipo",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                SegmentedButton(selected = !state.showOrderBoard, onClick = {
                    if (state.showOrderBoard) model.toggleOrderBoard()
                }, shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("orders_view_list")) { Text("Lista") }
                SegmentedButton(selected = state.showOrderBoard, onClick = {
                    if (!state.showOrderBoard) model.toggleOrderBoard()
                }, shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("orders_view_board")) { Text("Tablero") }
            }
            OutlinedTextField(state.query, model::onQuery, label = { Text("Buscar folio, cliente o equipo") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            state.error?.let { WorkshopError(it) }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.showOrderBoard) {
                if (state.orderBoard != null) LazyRow(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 88.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(state.orderBoard.columns, key = { it.status }) { column ->
                        Column(Modifier.width(296.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(column.label, style = MaterialTheme.typography.titleMedium)
                                    Text(column.count.toString(), fontWeight = FontWeight.Bold)
                                }
                            }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (column.items.isEmpty()) item { Text("Sin órdenes", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                items(column.items, key = { it.id }) { order ->
                                    Card(onClick = { model.openOrder(order.id) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(order.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                if (order.isOverdue) Text("Atrasada", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                            }
                                            Text(order.deviceLabel, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                            Text(order.customerName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else if (!state.busy) FixiV5Empty("Tablero vacío", "No se encontraron estados de reparación.", Modifier.padding(20.dp))
            } else LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!state.busy && state.orders.isEmpty()) item { FixiV5Empty("Sin órdenes", "No hay reparaciones disponibles con estos filtros.") }
                items(state.orders, key = { it.id }) { order -> OrderCard(order) { model.openOrder(order.id) } }
                if (state.ordersHasMore) item { OutlinedButton(onClick = model::loadMoreOrders, enabled = !state.busy) { Text("Cargar más órdenes") } }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkshopReception(state: FixiUiState, model: FixiViewModel) {
    val focus = LocalFocusManager.current
    val step = state.receptionStep
    LaunchedEffect(step, state.receiveCustomerId) {
        if (step == 1 && state.receiveCustomerId != null) model.loadReceptionDevices()
    }
    BackHandler { model.receptionBack() }
    Scaffold(topBar = { TopAppBar(title = { Text("Nueva recepción") }, navigationIcon = {
        IconButton(onClick = model::receptionBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Cancelar") }
    }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).imePadding().testTag("reception_form_list"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { FixiV5PageIntro("NUEVA ORDEN", "Recibir equipo", "Captura los datos en tres pasos") }
            item { ReceptionProgress(step) }
            state.error?.let { item { WorkshopError(it) } }
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            when (step) {
                0 -> {
                    item {
                        Text("¿De quién es el equipo?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Busca un cliente o regístralo aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item { OutlinedTextField(state.receptionCustomerQuery, model::searchReceptionCustomers, label = { Text("Buscar cliente o teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Rounded.Search, null) }) }
                    item { OutlinedButton(onClick = model::toggleReceptionCustomerEditor, enabled = !state.busy && state.receiveCreatedDeviceId == null, modifier = Modifier.fillMaxWidth()) { Text(if (state.receptionCustomerEditor) "Cerrar nuevo cliente" else "Registrar nuevo cliente") } }
                    if (state.receptionCustomerEditor) item {
                        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Nuevo cliente", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(state.customerName, model::onCustomerName, label = { Text("Nombre completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.customerPhone, model::onCustomerPhone, label = { Text("Teléfono (mínimo 6 caracteres)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(state.customerEmail, model::onCustomerEmail, label = { Text("Correo (opcional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                            Button(onClick = { focus.clearFocus(); model.createCustomer() }, enabled = !state.busy && state.customerName.trim().length >= 3 && state.customerPhone.filter(Char::isDigit).length >= 6, modifier = Modifier.fillMaxWidth()) { Text("Guardar cliente") }
                        } }
                    }
                    items(state.customers, key = { it.id }) { customer ->
                        Card(onClick = { model.onReceiveCustomer(customer.id) }, enabled = !state.busy && state.receiveCreatedDeviceId == null,
                            modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (customer.id == state.receiveCustomerId) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                RadioButton(selected = customer.id == state.receiveCustomerId, onClick = null)
                                Column { Text(customer.fullName, fontWeight = FontWeight.SemiBold); Text(customer.phone, style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                    if (!state.busy && state.customers.isEmpty()) item { Text("No se encontraron clientes. Puedes registrar uno aquí.") }
                    item { Button(onClick = { focus.clearFocus(); model.receptionNext() }, enabled = !state.busy && state.receiveCustomerId != null, modifier = Modifier.fillMaxWidth().testTag("reception_next")) { Text("Continuar con equipo") } }
                }
                1 -> {
                    item { Text("Equipo y falla", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                    if (state.receptionDevices.isNotEmpty() && state.receiveCreatedDeviceId == null) {
                        item { Text("Equipos de este cliente", style = MaterialTheme.typography.titleMedium) }
                        items(state.receptionDevices, key = { it.id }) { device ->
                            OutlinedCard(onClick = { model.selectReceptionDevice(device) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("reception_device_${device.id}")) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = state.receiveExistingDeviceId == device.id, onClick = null)
                                    Text("${device.brand} ${device.model}", Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                        item { TextButton(onClick = { model.selectReceptionDevice(null) }, enabled = !state.busy) { Text("Registrar otro equipo") } }
                    }
                    item { OutlinedTextField(state.receiveBrand, model::onReceiveBrand, enabled = state.receiveCreatedDeviceId == null && state.receiveExistingDeviceId == null, label = { Text("Marca") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(state.receiveModel, model::onReceiveModel, enabled = state.receiveCreatedDeviceId == null && state.receiveExistingDeviceId == null, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(state.receiveIssue, model::onReceiveIssue, enabled = !state.receiveOrderRequestStarted, label = { Text("Falla reportada (mínimo 5 caracteres)") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(state.receiveNotes, model::onReceiveNotes, enabled = !state.receiveOrderRequestStarted, label = { Text("Notas de recepción (opcional)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item { Text("¿El equipo enciende?", style = MaterialTheme.typography.titleMedium) }
                    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Sin revisar", true to "Sí", false to "No").forEach { (value, label) ->
                            FilterChip(selected = state.receivePowersOn == value, onClick = { model.onReceivePowersOn(value) }, enabled = !state.busy, label = { Text(label) })
                        }
                    } }
                    item { Button(onClick = { focus.clearFocus(); model.receptionNext() }, enabled = !state.busy && state.receiveBrand.trim().length >= 2 && state.receiveModel.trim().length >= 2 && state.receiveIssue.trim().length >= 5, modifier = Modifier.fillMaxWidth().testTag("reception_next")) { Text("Revisar recepción") } }
                }
                else -> {
                    item { Text("Confirma la recepción", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                    item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Cliente", style = MaterialTheme.typography.labelLarge, color = FixoraTheme.primaryOnSurface)
                        Text(state.customers.firstOrNull { it.id == state.receiveCustomerId }?.fullName ?: "Cliente seleccionado", style = MaterialTheme.typography.titleMedium)
                        HorizontalDivider()
                        Text("${state.receiveBrand} ${state.receiveModel}", style = MaterialTheme.typography.titleLarge)
                        Text(state.receiveIssue)
                        if (state.receiveNotes.isNotBlank()) Text(state.receiveNotes, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Enciende: ${when (state.receivePowersOn) { true -> "Sí"; false -> "No"; null -> "Sin revisar" }}")
                    } } }
                    if (state.receiveDeviceOutcomeUncertain) item { WorkshopError("Se interrumpió la respuesta al registrar el equipo. Verifica en Fixi Web si se creó antes de continuar; no se reenviará automáticamente.") }
                    if (state.receiveCreatedDeviceId != null) item { Text("El equipo ya está registrado. Se recuperará la misma recepción.", color = FixoraTheme.primaryOnSurface) }
                    item { Button(onClick = { focus.clearFocus(); model.submitReception() }, enabled = !state.busy && !state.receiveDeviceOutcomeUncertain && state.receiveCustomerId != null, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("receive_order_submit")) { Text(if (state.busy) "Guardando…" else "Crear orden y registrar recepción") } }
                }
            }
            if (step > 0) item { TextButton(onClick = model::receptionBack, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Atrás") } }
        }
    }
}
