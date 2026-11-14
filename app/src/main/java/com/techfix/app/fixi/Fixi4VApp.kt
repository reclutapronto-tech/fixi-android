package com.techfix.app.fixi

import com.techfix.app.core.designsystem.FixiV5OutlinedButton as OutlinedButton

import com.techfix.app.core.designsystem.FixiV5ActionCard
import com.techfix.app.core.designsystem.FixiV5Empty
import com.techfix.app.core.designsystem.FixiV5Metric
import com.techfix.app.core.designsystem.FixiV5TopTitle
import com.techfix.app.core.designsystem.FixiV5SectionTitle
import com.techfix.app.core.designsystem.FixiV5StatusBadge
import com.techfix.app.core.designsystem.FixiV5PageIntro
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.techfix.app.core.designsystem.FixoraTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.ui.unit.sp
import com.techfix.app.core.designsystem.FixiThemeMode
import com.techfix.app.core.designsystem.LocalFixiAppearance
import com.techfix.app.core.designsystem.FixiSize
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun Fixi4VApp(model: FixiViewModel = viewModel()) {
    val state by model.state.collectAsState()
    when {
        state.account == null -> WorkshopLogin(state, model)
        state.receivingOrder -> WorkshopReception(state, model)
        state.parity.visible -> ParityHubScreen(state, model)
        state.customerSummary != null -> CustomerDetailScreen(state, model)
        state.selectedOrder != null -> OrderDetail(state, model)
        state.reportsVisible || state.purchasingVisible || state.cashVisible || state.posVisible -> MoreScreen(state, model)
        state.currentSection == FixiSection.Home -> WorkshopOverview(state, model)
        state.currentSection == FixiSection.Reports -> MoreScreen(state, model)
        state.currentSection == FixiSection.Orders -> WorkshopOrders(state, model)
        state.currentSection == FixiSection.Catalogs -> CatalogsScreen(state, model)
        state.currentSection == FixiSection.Notifications -> NotificationsScreen(state, model)
        state.currentSection == FixiSection.Settings -> WorkshopSettingsScreen(state, model)
        state.currentSection == FixiSection.Customers -> CustomersScreen(state, model)
        state.currentSection == FixiSection.Inventory -> InventoryScreen(state, model)
        else -> MoreScreen(state, model)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreScreen(state: FixiUiState, model: FixiViewModel) {
    var posCustomerMenu by remember { mutableStateOf(false) }
    Scaffold(
                bottomBar = { FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection) },
        topBar = { TopAppBar(title = { Text(when { state.posVisible -> "Punto de venta"; state.cashVisible -> "Caja"; state.purchasingVisible -> "Proveedores y compras"; state.reportsVisible -> "Reportes"; else -> "Más" }) }, navigationIcon = { if (state.reportsVisible || state.purchasingVisible || state.cashVisible || state.posVisible) IconButton(onClick = { when { state.posVisible -> model.closePos(); state.cashVisible -> model.closeCashRegisterScreen(); state.purchasingVisible -> model.closePurchasing(); else -> model.closeReports() } }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") } }, actions = { if (state.reportsVisible) IconButton(onClick = model::loadReports) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar reportes") }; if (state.purchasingVisible) IconButton(onClick = model::loadPurchasing) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar compras") }; if (state.cashVisible) IconButton(onClick = model::loadCashRegister) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar caja") }; if (state.posVisible) IconButton(onClick = model::loadPos) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar catálogo") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp).testTag("more_content"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Text(item.salePrice?.let { "${item.currency ?: state.posCurrency} $it" } ?: "Sin precio", color = if (item.salePrice == null) MaterialTheme.colorScheme.error else FixoraTheme.primaryOnSurface)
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
                        } else if (!state.reportsVisible && state.currentSection != FixiSection.Reports) {
                item {
                    ReferenceMenuRow(
                        title = "Perfil y taller",
                        description = "Datos del taller, sucursales y usuarios",
                        icon = Icons.Rounded.PersonOutline,
                        modifier = Modifier.testTag("open_advanced_hub"),
                        onClick = model::openParityHub,
                    )
                }
                item {
                    ReferenceMenuRow(
                        title = "Configuración",
                        description = "Preferencias de la app",
                        icon = Icons.Rounded.Settings,
                        modifier = Modifier.testTag("menu_settings"),
                    ) { model.selectSection(FixiSection.Settings) }
                }
                item {
                    ReferenceMenuRow(
                        title = "Catálogos",
                        description = "Marcas, modelos, fallas y más",
                        icon = Icons.Rounded.Inventory2,
                    ) { model.selectSection(FixiSection.Catalogs) }
                }
                item {
                    ReferenceMenuRow(
                        title = "Clientes",
                        description = "Directorio, expedientes y equipos",
                        icon = Icons.Rounded.People,
                    ) { model.selectSection(FixiSection.Customers) }
                }
                if ("reports" in state.account?.permissions.orEmpty()) {
                    item {
                        ReferenceMenuRow(
                            title = "Reportes y cobros",
                            description = "Ingresos, estados y métricas del periodo",
                            icon = Icons.Rounded.Assessment,
                            onClick = model::openReports,
                        )
                    }
                }
                if ("inventory.manage" in state.account?.permissions.orEmpty()) {
                    item {
                        ReferenceMenuRow(
                            title = "Proveedores y compras",
                            description = "Pedidos y recepción de mercancía",
                            icon = Icons.Rounded.LocalShipping,
                            onClick = model::openPurchasing,
                        )
                    }
                }
                if ("sales" in state.account?.permissions.orEmpty()) {
                    item {
                        ReferenceMenuRow(
                            title = "Caja",
                            description = "Apertura, movimientos y cierre",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            onClick = model::openCashRegister,
                        )
                    }
                    item {
                        ReferenceMenuRow(
                            title = "Punto de venta",
                            description = "Productos, cobros y tickets",
                            icon = Icons.Rounded.ShoppingBag,
                            onClick = model::openPos,
                        )
                    }
                }
                item {
                    ReferenceMenuRow(
                        title = "Respaldos y administración",
                        description = "Copias de seguridad, exportación y módulos",
                        icon = Icons.Rounded.CloudQueue,
                        onClick = model::openParityHub,
                    )
                }
                item {
                    ReferenceMenuRow(
                        title = "Acerca de FIXI",
                        description = "Versión ${com.techfix.app.BuildConfig.VERSION_NAME}",
                        icon = Icons.Rounded.Info,
                    ) { model.selectSection(FixiSection.Settings) }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ReferenceBrand("V5")
                        Text(
                            text = "Gestión integral de talleres y reparaciones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                item {
                    LaunchedEffect(state.reportDays) {
                        if (state.revenueReport == null && !state.busy) model.loadReports()
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DateRange,
                                        contentDescription = null,
                                        tint = FixoraTheme.primaryOnSurface,
                                    )
                                    Column {
                                        Text("Período de análisis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        val periodText = state.revenueReport?.period?.let {
                                            "${it.fromUtc.take(10)} – ${it.toUtc.take(10)}"
                                        } ?: "Últimos ${state.reportDays} días"
                                        Text(
                                            text = periodText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1 to "24 h", 7 to "7 días", 30 to "Este mes").forEach { (days, title) ->
                                    FilterChip(
                                        selected = state.reportDays == days,
                                        onClick = { model.selectReportPeriod(days) },
                                        enabled = !state.busy,
                                        label = { Text(title, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                    }
                }

                state.error?.let { item { WorkshopError(it) } }
                if (state.busy && state.revenueReport == null) {
                    item {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.padding(20.dp))
                        }
                    }
                }

                val ordersCount = state.repairTimesReport?.ordersAnalyzed ?: state.summary?.totalOrders ?: state.orders.size
                val primaryTotal = state.revenueReport?.totalsByCurrency?.firstOrNull()
                val currencyCode = primaryTotal?.currency ?: state.shopSettings?.reportingCurrency ?: "MXN"
                val revenueAmount = primaryTotal?.amount ?: state.revenueReport?.totalConverted ?: 0.0
                val avgTicket = if (ordersCount > 0 && revenueAmount > 0.0) revenueAmount / ordersCount else 0.0
                val approvalPct = state.quoteStatsReport?.approvalRate?.let { "${(it * 100).toInt()}%" } ?: "—"

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FixiV5Metric(
                            title = "Órdenes",
                            value = ordersCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        FixiV5Metric(
                            title = "Ingresos",
                            value = workshopMoney(revenueAmount, currencyCode),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FixiV5Metric(
                            title = "Ticket promedio",
                            value = workshopMoney(avgTicket, currencyCode),
                            modifier = Modifier.weight(1f),
                        )
                        FixiV5Metric(
                            title = "Tasa de aprobación",
                            value = approvalPct,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                val statusSegments = state.repairTimesReport?.byStatus?.map { row ->
                    val segColor = when (row.status) {
                        "Received" -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
                        "InProgress", "Diagnosing" -> androidx.compose.ui.graphics.Color(0xFF0EA5E9)
                        "Ready" -> androidx.compose.ui.graphics.Color(0xFF8B5CF6)
                        "Delivered" -> androidx.compose.ui.graphics.Color(0xFF10B981)
                        else -> androidx.compose.ui.graphics.Color(0xFF14B8A6)
                    }
                    Triple(row.label, row.orders, segColor)
                }.orEmpty()

                if (statusSegments.isNotEmpty()) {
                    item {
                        com.techfix.app.core.designsystem.FixiV5DonutDistributionCard(
                            title = "Órdenes por estado",
                            totalCount = statusSegments.sumOf { it.second },
                            segments = statusSegments,
                        )
                    }
                }

                state.revenueReport?.let { report ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Payments,
                                            contentDescription = null,
                                            modifier = Modifier.padding(8.dp).size(20.dp),
                                            tint = FixoraTheme.primaryOnSurface,
                                        )
                                    }
                                    Column {
                                        Text("Cobros del período", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = workshopMoney(revenueAmount, currencyCode),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "${report.rows.size} cortes registrados",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp),
                                    tint = androidx.compose.ui.graphics.Color(0xFF14B8A6),
                                )
                            }
                        }
                    }

                    items(report.rows) { row ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(row.period, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = row.method,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = workshopMoney(row.net, row.currency),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    com.techfix.app.core.designsystem.FixiV5StatusBadge(
                                        status = "Paid",
                                        label = "Pagado",
                                    )
                                }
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
private fun CustomersScreen(state: FixiUiState, model: FixiViewModel) {
    var registrationVisible by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var selectedFilter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("All") }
    val canManage = "orders.manage" in state.account?.permissions.orEmpty()
    val focus = androidx.compose.ui.platform.LocalFocusManager.current

    val filteredCustomers = remember(state.customers, selectedFilter) {
        when (selectedFilter) {
            "Notes" -> state.customers.filter { !it.notes.isNullOrBlank() || !it.tags.isNullOrBlank() }
            "Email" -> state.customers.filter { !it.email.isNullOrBlank() }
            else -> state.customers
        }
    }

    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection) },
        topBar = {
            TopAppBar(
                title = { Text("Clientes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                actions = {
                    if (canManage) {
                        IconButton(onClick = { registrationVisible = !registrationVisible }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Registrar cliente")
                        }
                    }
                    IconButton(onClick = model::loadCustomers) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
                .testTag("customers_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = model::onQuery,
                    placeholder = { Text("Buscar cliente por nombre, teléfono...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotBlank()) {
                            IconButton(onClick = { focus.clearFocus(); model.loadCustomers() }) {
                                Icon(Icons.AutoMirrored.Rounded.ListAlt, contentDescription = "Buscar")
                            }
                        }
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { focus.clearFocus(); model.loadCustomers() },
                    ),
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val notesCount = state.customers.count { !it.notes.isNullOrBlank() || !it.tags.isNullOrBlank() }
                    val emailCount = state.customers.count { !it.email.isNullOrBlank() }
                    listOf(
                        "All" to "Todos (${state.customers.size})",
                        "Notes" to "Frecuentes ($notesCount)",
                        "Email" to "Con correo ($emailCount)",
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                        )
                    }
                }
            }

            if (canManage && registrationVisible) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Registrar cliente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = state.customerName,
                                onValueChange = model::onCustomerName,
                                label = { Text("Nombre completo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.customerPhone,
                                onValueChange = model::onCustomerPhone,
                                label = { Text("Teléfono (mínimo 6 caracteres)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.customerEmail,
                                onValueChange = model::onCustomerEmail,
                                label = { Text("Correo (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.customerAddress,
                                onValueChange = model::onCustomerAddress,
                                label = { Text("Domicilio (opcional)") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.customerNotes,
                                onValueChange = model::onCustomerNotes,
                                label = { Text("Notas internas") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = model::createCustomer,
                                enabled = !state.busy && state.customerName.trim().length >= 3 && state.customerPhone.trim().length >= 6,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (state.busy) "Guardando…" else "Guardar cliente")
                            }
                        }
                    }
                }
            }

            state.error?.let { message -> item { WorkshopError(message) } }

            if (state.busy && state.customers.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.padding(20.dp))
                    }
                }
            } else if (filteredCustomers.isEmpty()) {
                item {
                    FixiV5Empty("Sin clientes", "No se encontraron clientes en esta sucursal.")
                }
            } else {
                items(filteredCustomers, key = { it.id }) { customer ->
                    val ordersForCustomer = state.orders.count {
                        it.customerName.equals(customer.fullName, ignoreCase = true) ||
                            it.customerPhone == customer.phone
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_row_${customer.id}")
                            .clickable { model.openCustomer(customer.id) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = androidx.compose.foundation.shape.CircleShape,
                            ) {
                                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    val initials = customer.fullName
                                        .split(' ')
                                        .filter { it.isNotBlank() }
                                        .take(2)
                                        .map { it.first().uppercaseChar() }
                                        .joinToString("")
                                    Text(
                                        text = initials.ifEmpty { "CL" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = FixoraTheme.primaryOnSurface,
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = customer.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = customer.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (ordersForCustomer > 0) {
                                Text(
                                    text = "$ordersForCustomer órdenes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Ver cliente",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (state.customersHasMore) {
                item {
                    OutlinedButton(
                        onClick = model::loadMoreCustomers,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.busy) "Cargando…" else "Cargar más clientes")
                    }
                }
            }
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
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp).testTag("customer_detail"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { FixiV5PageIntro("EXPEDIENTE", customer.fullName, "Equipos, órdenes y actividad") }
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
    var categoryFilter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("All") }
    val canManageInventory = "inventory.manage" in state.account?.permissions.orEmpty()
    val focus = androidx.compose.ui.platform.LocalFocusManager.current

    val partsCount = state.inventory.count {
        it.category?.contains("Refacc", ignoreCase = true) == true ||
            it.category?.contains("Part", ignoreCase = true) == true ||
            !it.isSellable
    }
    val accessoriesCount = (state.inventory.size - partsCount).coerceAtLeast(0)

    val visibleInventory = remember(state.inventory, categoryFilter) {
        when (categoryFilter) {
            "Parts" -> state.inventory.filter {
                it.category?.contains("Refacc", ignoreCase = true) == true ||
                    it.category?.contains("Part", ignoreCase = true) == true ||
                    !it.isSellable
            }
            "Accessories" -> state.inventory.filter {
                it.category?.contains("Accesor", ignoreCase = true) == true || it.isSellable
            }
            else -> state.inventory
        }
    }

    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.currentSection == FixiSection.Catalogs) "Catálogo" else "Inventario",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    if (canManageInventory) {
                        IconButton(onClick = model::openPurchasing) {
                            Icon(Icons.Rounded.Add, contentDescription = "Compras y recepción")
                        }
                    }
                    IconButton(onClick = model::loadInventory) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = model::onQuery,
                    placeholder = { Text("Buscar producto o refacción...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { focus.clearFocus(); model.loadInventory() },
                    ),
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = categoryFilter == "All",
                        onClick = { categoryFilter = "All" },
                        label = { Text("Todos (${state.inventory.size})", style = MaterialTheme.typography.labelSmall) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    )
                    FilterChip(
                        selected = categoryFilter == "Parts",
                        onClick = { categoryFilter = "Parts" },
                        label = { Text("Refacciones ($partsCount)", style = MaterialTheme.typography.labelSmall) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    )
                    FilterChip(
                        selected = categoryFilter == "Accessories",
                        onClick = { categoryFilter = "Accessories" },
                        label = { Text("Accesorios ($accessoriesCount)", style = MaterialTheme.typography.labelSmall) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    )
                }
            }

            state.inventoryAdjustmentItem?.let { selected ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Ajustar ${selected.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                IconButton(onClick = model::closeInventoryItem) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cerrar ajuste")
                                }
                            }
                            Text(
                                text = "Disponible: ${selected.availableQuantity} · En mano: ${selected.quantityOnHand}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Manual", "Purchase", "Correction", "Return").forEach { type ->
                                    OutlinedButton(
                                        onClick = { model.onInventoryAdjustmentType(type) },
                                        enabled = !state.busy,
                                    ) {
                                        Text(if (state.inventoryAdjustmentType == type) "✓ $type" else type)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = state.inventoryAdjustmentDelta,
                                onValueChange = model::onInventoryAdjustmentDelta,
                                label = { Text("Cambio de cantidad · + agrega / − resta") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.inventoryAdjustmentReason,
                                onValueChange = model::onInventoryAdjustmentReason,
                                label = { Text("Motivo (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = model::submitInventoryAdjustment,
                                enabled = !state.busy &&
                                    canManageInventory &&
                                    selected.trackStock &&
                                    (state.inventoryAdjustmentDelta.toIntOrNull() ?: 0) != 0,
                            ) {
                                Text(if (state.busy) "Guardando…" else "Guardar ajuste")
                            }
                            Text("Movimientos recientes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            state.inventoryAdjustments.forEach { movement ->
                                Text(
                                    text = "${movement.createdAtUtc} · ${movement.type} · ${movement.deltaQuantity}${movement.reason?.let { " · $it" } ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            state.error?.let { message -> item { WorkshopError(message) } }

            if (state.busy && state.inventory.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.padding(20.dp))
                    }
                }
            } else if (visibleInventory.isEmpty()) {
                item {
                    FixiV5Empty("Catálogo vacío", "No hay artículos que coincidan en esta sucursal.")
                }
            } else {
                items(visibleInventory, key = { it.id }) { item ->
                    Card(
                        onClick = { if (canManageInventory) model.openInventoryItem(item) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    modifier = Modifier.padding(10.dp).size(22.dp),
                                    tint = FixoraTheme.primaryOnSurface,
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = item.category ?: "Refacción · SKU ${item.sku}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "Stock: ${item.availableQuantity}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (item.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val price = item.salePrice ?: item.unitCost
                                val currency = item.salePriceCurrency ?: item.unitCostCurrency ?: "MXN"
                                if (price != null) {
                                    Text(
                                        text = workshopMoney(price, currency),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.inventoryHasMore) {
                item {
                    OutlinedButton(
                        onClick = model::loadMoreInventory,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.busy) "Cargando…" else "Cargar más artículos")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogsScreen(state: FixiUiState, model: FixiViewModel) {
    LaunchedEffect(state.account?.user?.shopId) { model.loadInventory() }
    InventoryScreen(state, model)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsScreen(state: FixiUiState, model: FixiViewModel) {
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection) },
        topBar = { TopAppBar(title = { FixiV5TopTitle("Notificaciones", "Cola de mensajes") }, actions = { IconButton(onClick = model::loadNotifications) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { FixiV5PageIntro("COMUNICACIÓN", "Notificaciones", "Mensajes y avisos operativos") }
            state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            if (state.busy && state.notifications.isEmpty()) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.padding(20.dp)) } }
            if (!state.busy && state.notifications.isEmpty() && state.error == null) item {
                FixiV5Empty("Sin notificaciones", "La cola de mensajes está vacía.")
            }
            items(state.notifications, key = { it.id }) { notification ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(notification.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(notification.status, color = FixoraTheme.primaryOnSurface, style = MaterialTheme.typography.labelMedium)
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
    val appearance = LocalFixiAppearance.current
    Scaffold(
        bottomBar = { FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection) },
        topBar = { TopAppBar(title = { FixiV5TopTitle("Configuración", "Preferencias y datos del taller") }, actions = { IconButton(onClick = model::loadShopSettings) { Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar") } }) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp).testTag("settings_content"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { FixiV5PageIntro("PERSONALIZACIÓN", "Configuración", "Apariencia y datos del taller") }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                        Text("Preferencias de esta app en este dispositivo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tema", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FixiThemeMode.entries.forEach { option ->
                                FilterChip(selected = appearance.mode == option, onClick = { appearance.onModeChange(option) }, label = { Text(option.label) })
                            }
                        }
                        Text("Identidad visual: FIXI oficial", style = MaterialTheme.typography.labelLarge)
                        Text("Colores unificados con la landing. El tema claro u oscuro no cambia la marca.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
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
internal fun FixiBottomBar(current: FixiSection, permissions: List<String>, onSelect: (FixiSection) -> Unit) {
    val selectedSection = when (current) {
        FixiSection.Customers, FixiSection.Inventory -> FixiSection.Catalogs
        FixiSection.Settings, FixiSection.Notifications -> FixiSection.More
        else -> current
    }
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp)) {
            buildList {
                add(FixiSection.Home to Icons.Rounded.Home)
                add(FixiSection.Orders to Icons.AutoMirrored.Rounded.ListAlt)
                add(FixiSection.Catalogs to Icons.Rounded.Inventory2)
                if ("reports" in permissions) add(FixiSection.Reports to Icons.Rounded.Assessment)
                add(FixiSection.More to Icons.Rounded.MoreHoriz)
            }.forEach { (section, icon) ->
                val active = selectedSection == section
                Column(Modifier.weight(1f).heightIn(min = 52.dp).testTag("nav_${section.name.lowercase()}")
                    .semantics { selected = active }.clickable(role = Role.Tab) { onSelect(section) }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(icon, section.label, Modifier.size(21.dp), tint = if (active) FixoraTheme.primaryOnSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (section == FixiSection.Catalogs) "Catálogo" else section.label,
                        style = MaterialTheme.typography.labelSmall, maxLines = 1,
                        color = if (active) FixoraTheme.primaryOnSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    FixiV5Metric(title = title, value = value, modifier = modifier.padding(vertical = 2.dp))
}

@Composable
internal fun OrderCard(order: RepairOrder, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp).size(22.dp),
                    tint = FixoraTheme.primaryOnSurface,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = order.code,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = order.deviceLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = order.customerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                order.promisedAtUtc?.take(10)?.let { dateText ->
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FixiV5StatusBadge(
                    status = order.status,
                    label = order.statusLabel,
                    isOverdue = order.isOverdue,
                )
                Text(
                    text = workshopMoney(order.balanceDue, order.currency),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetail(state: FixiUiState, model: FixiViewModel) {
    var pendingConfirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    pendingConfirmation?.let { pending ->
        AlertDialog(
            onDismissRequest = { if (!state.busy) pendingConfirmation = null },
            title = { Text("Confirmar operación") },
            text = { Text(pending.first) },
            confirmButton = {
                TextButton(onClick = {
                    if (!state.busy) {
                        pendingConfirmation = null
                        pending.second.invoke()
                    }
                }, enabled = !state.busy) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmation = null }, enabled = !state.busy) { Text("Cancelar") }
            }
        )
    }
    val order = state.selectedOrder ?: return
    val context = LocalContext.current
    var section by androidx.compose.runtime.saveable.rememberSaveable(order.id) { mutableStateOf(0) }
    androidx.activity.compose.BackHandler(onBack = model::closeOrder)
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
    Scaffold(bottomBar = { FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection) }, topBar = {
        Column {
            TopAppBar(title = { Column { Text(order.code); Text(order.statusLabel, style = MaterialTheme.typography.labelLarge, color = FixoraTheme.primaryOnSurface) } }, navigationIcon = { IconButton(onClick = model::closeOrder) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") } })
            ReferenceStage(order.status)
            ScrollableTabRow(selectedTabIndex = section, edgePadding = 0.dp,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface) {
                listOf("Resumen", "Trabajo", "Cobros", "Fotos", "Historial").forEachIndexed { index, title ->
                    Tab(selected = section == index, onClick = { section = index },
                        modifier = Modifier.testTag("order_tab_$index"),
                        text = { Text(title, maxLines = 1) })
                }
            }
        }
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp, vertical = 8.dp).testTag("order_detail_list"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.error?.let { item { WorkshopError(it) } }
            if (section == 0) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                            Icon(Icons.Rounded.PhoneAndroid, null, Modifier.padding(10.dp).size(25.dp), tint = FixoraTheme.primaryOnSurface)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(order.deviceLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(order.issueDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(order.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(order.customerPhone, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${android.net.Uri.encode(order.customerPhone)}"))) }) {
                            Icon(Icons.Rounded.Call, "Llamar cliente", tint = FixoraTheme.primaryOnSurface)
                        }
                        val phone = order.customerPhone.filter(Char::isDigit)
                        IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$phone"))) }, enabled = phone.isNotBlank()) {
                            Icon(Icons.Rounded.Chat, "WhatsApp", tint = FixoraTheme.extendedColors.successOnSurface)
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    ReferenceInfoRow(Icons.Rounded.Build, "Técnico", order.assignedTechnicianName ?: "Sin asignar")
                    androidx.compose.material3.HorizontalDivider()
                    ReferenceInfoRow(Icons.Rounded.Flag, "Prioridad", when (order.priority) { "Low" -> "Baja"; "High" -> "Alta"; "Urgent" -> "Urgente"; else -> "Normal" })
                    order.promisedAtUtc?.let { ReferenceInfoRow(Icons.Rounded.CalendarToday, "Fecha promesa", it.substringBefore('T')) }
                    if (order.isOverdue) Text("Entrega atrasada", color = MaterialTheme.colorScheme.error)
                } }
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Resumen financiero", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Total" to order.totalAmount, "Pagado" to order.paidAmount, "Saldo" to order.balanceDue).forEach { (label, amount) ->
                            Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.small,
                                color = if (label == "Saldo") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
                                Column(Modifier.padding(6.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                    Text(workshopMoney(amount, order.currency), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } }
                if ("orders.manage" in state.account?.permissions.orEmpty()) {
                    OutlinedButton(onClick = model::beginOrderEdit, enabled = !state.busy) { Text("Editar orden") }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { model.shareOrderDocument("intake") }, enabled = !state.busy) { Text("Comprobante recepción") }
                    if (order.warrantyDays != null) OutlinedButton(onClick = { model.shareOrderDocument("warranty") }, enabled = !state.busy) { Text("Certificado garantía") }
                }
            }
            item {
                OutlinedButton(
                    onClick = model::openSelectedOrderParity,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Funciones avanzadas de esta orden")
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
            if ("orders.work" in state.account?.permissions.orEmpty()) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Asignación técnica", style = MaterialTheme.typography.titleMedium)
                        Box {
                            OutlinedButton(onClick = { technicianMenu = true }, enabled = !state.busy, modifier = Modifier.testTag("order_technician_picker")) {
                                Text(state.technicians.firstOrNull { it.id == state.selectedTechnicianId }?.displayName ?: "Sin asignar")
                            }
                            DropdownMenu(expanded = technicianMenu, onDismissRequest = { technicianMenu = false }) {
                                DropdownMenuItem(text = { Text("Sin asignar") }, onClick = { model.onTechnicianSelected(null); technicianMenu = false })
                                state.technicians.filter { it.isActive }.forEach { tech ->
                                    DropdownMenuItem(
                                        text = { Text("${tech.displayName} · ${tech.role}") },
                                        onClick = { model.onTechnicianSelected(tech.id); technicianMenu = false },
                                        modifier = Modifier.testTag("assignable_technician_${tech.id}")
                                    )
                                }
                            }
                        }
                        Button(onClick = model::saveTechnicianPlan, enabled = !state.busy && state.selectedTechnicianId != order.assignedTechnicianId, modifier = Modifier.fillMaxWidth()) { Text("Guardar asignación") }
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
            }
            if (section == 1) {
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
                        ChecklistChoice("Enciende", state.qaChecklist.powersOn, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(powersOn = it)) }
                        ChecklistChoice("Pantalla", state.qaChecklist.screenOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(screenOk = it)) }
                        ChecklistChoice("Táctil", state.qaChecklist.touchOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(touchOk = it)) }
                        ChecklistChoice("Cámaras", state.qaChecklist.camerasOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(camerasOk = it)) }
                        ChecklistChoice("Audio", state.qaChecklist.audioOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(audioOk = it)) }
                        ChecklistChoice("Micrófono", state.qaChecklist.microphoneOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(microphoneOk = it)) }
                        ChecklistChoice("Botones", state.qaChecklist.buttonsOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(buttonsOk = it)) }
                        ChecklistChoice("Carga", state.qaChecklist.chargingOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(chargingOk = it)) }
                        ChecklistChoice("Conectividad", state.qaChecklist.connectivityOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(connectivityOk = it)) }
                        ChecklistChoice("Biometría", state.qaChecklist.biometricsOk, testPrefix = "qa") { model.onQaChecklist(state.qaChecklist.copy(biometricsOk = it)) }
                        OutlinedTextField(value = state.qaChecklist.batteryHealthPercent?.toString().orEmpty(), onValueChange = { model.onQaChecklist(state.qaChecklist.copy(batteryHealthPercent = it.toIntOrNull()?.coerceIn(0, 100))) }, label = { Text("Salud de batería (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = state.qaChecklist.notes.orEmpty(), onValueChange = { model.onQaChecklist(state.qaChecklist.copy(notes = it.ifBlank { null })) }, label = { Text("Notas de calidad") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { model.saveQaChecklist(false) }, enabled = !state.busy) { Text("Guardar revisión") }
                            Button(onClick = { pendingConfirmation = "¿Aprobar el control de calidad de esta orden?" to { model.saveQaChecklist(true) } }, enabled = !state.busy) { Text("Aprobar QA") }
                        }
                    }
                }
            }
            }
            if (section == 2) {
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
                                            OutlinedButton(onClick = { pendingConfirmation = "¿Marcar esta cotización como aprobada?" to { model.decideQuote(quote.id, true) } }, enabled = !state.busy) { Text("Aprobada") }
                                            OutlinedButton(onClick = { pendingConfirmation = "¿Rechazar esta cotización?" to { model.decideQuote(quote.id, false) } }, enabled = !state.busy) { Text("Rechazada") }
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
                                if (payment.type == "Payment") Text("Recibo", Modifier.clickable { model.shareOrderDocument("payment", paymentId = payment.id) }.padding(8.dp), color = FixoraTheme.primaryOnSurface)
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
                                Button(onClick = { pendingConfirmation = "¿Registrar el pago de ${state.paymentAmount} ${f?.currency ?: order.currency}? Verifica el monto antes de continuar." to { model.addOrderPayment() } }, enabled = !state.busy && (state.paymentAmount.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0 && (state.paymentAmount.replace(',', '.').toDoubleOrNull() ?: Double.MAX_VALUE) <= (f?.balanceDue ?: 0.0), modifier = Modifier.testTag("order_payment_confirm")) { Text("Confirmar pago") }
                            }
                        }
                    }
                }
            }
            }
            if (section == 3) {
            item { Text("Evidencias", style = MaterialTheme.typography.titleMedium) }
            if (state.orderEvidence.isEmpty()) item { Text("No hay archivos adjuntos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.orderEvidence, key = { it.id }) { evidence -> EvidenceCard(evidence, model) }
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
            }
            if (section == 4) {
            if (state.loadingDetail) item { CircularProgressIndicator() }
            items(state.history) { event ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text("${event.fromStatus} → ${event.toStatus}"); Text(event.changedAtUtc, style = MaterialTheme.typography.bodySmall); event.changedByName?.let { Text(it, style = MaterialTheme.typography.labelSmall) }; event.reason?.let { Text(it) } } }
            }
            }
        }
    }
}

@Composable
private fun ChecklistChoice(label: String, value: Boolean?, testPrefix: String = "checklist", onChange: (Boolean?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf<Pair<Boolean?, String>>(null to "Sin revisar", true to "Sí", false to "No").forEach { (choice, title) ->
                val selected = value == choice
                val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                val content = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                Surface(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("${testPrefix}_${label}_$title")
                        .clickable { onChange(choice) }
                        .semantics { role = Role.RadioButton; this.selected = selected },
                    shape = MaterialTheme.shapes.medium,
                    color = container,
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = content)
                        Text(title, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
                    }
                }
            }
        }
    }
}
