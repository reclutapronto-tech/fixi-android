package com.techfix.app.fixi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techfix.app.core.designsystem.FixiV5Empty
import com.techfix.app.core.designsystem.FixiV5FixedActionBar
import com.techfix.app.core.designsystem.FixiV5Metric
import com.techfix.app.core.designsystem.FixiV5OutlinedButton as OutlinedButton
import com.techfix.app.core.designsystem.FixiV5PageIntro
import com.techfix.app.core.designsystem.FixiV5SectionTitle
import com.techfix.app.core.designsystem.FixiV5StatusBadge
import com.techfix.app.core.designsystem.FixoraTheme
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ReferenceBrand("V5")
            FixiV5PageIntro(
                eyebrow = "ACCESO SEGURO",
                title = "Bienvenido a FIXI",
                subtitle = "Gestión integral de talleres y reparaciones",
            )
            Spacer(Modifier.height(4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = model::onEmail,
                        label = { Text("Correo") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = model::onPassword,
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }) {
                                Icon(
                                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focus.clearFocus()
                            if (!state.busy && state.email.isNotBlank() && state.password.isNotBlank()) model.login()
                        }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let { WorkshopError(it) }
                    Button(
                        onClick = { focus.clearFocus(); model.login() },
                        enabled = !state.busy && state.email.isNotBlank() && state.password.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("login_submit"),
                    ) {
                        if (state.busy) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Iniciar sesión", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Text(
                text = "Usa tu cuenta de Fixi. Trabajarás con los datos y permisos de tu taller.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun WorkshopError(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
private fun ActionMetric(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FixiV5Metric(title = title, value = value, onClick = onClick, modifier = modifier)
}

@Composable
private fun ReceptionProgress(step: Int) {
    val labels = listOf("Cliente", "Equipo", "Confirmar")
    val completeColor = Color(0xFF10B981)
    val activeColor = Color(0xFF14B8A6)

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, _ ->
                val isCompleted = index < step
                val isCurrent = index == step
                val circleBg = when {
                    isCompleted -> completeColor
                    isCurrent -> activeColor
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Surface(shape = CircleShape, color = circleBg, modifier = Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isCompleted) "✓" else "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (index <= step) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (index < labels.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        thickness = 2.dp,
                        color = if (index < step) completeColor else MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            labels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (index == step) FontWeight.Bold else FontWeight.Normal,
                    color = if (index <= step) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DashboardAction(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 74.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (highlighted) Color(0xFF14B8A6) else MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.padding(6.dp).size(18.dp),
                    tint = if (highlighted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkshopOverview(state: FixiUiState, model: FixiViewModel) {
    val account = state.account ?: return
    val wideLayout = LocalConfiguration.current.screenWidthDp >= 840
    var branches by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection)
        },
        topBar = {
            TopAppBar(
                title = { ReferenceBrand() },
                actions = {
                    Box {
                        IconButton(
                            onClick = { model.selectSection(FixiSection.Notifications) },
                            modifier = Modifier.testTag("dashboard_notifications"),
                        ) {
                            Icon(Icons.Rounded.NotificationsNone, contentDescription = "Avisos")
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .background(Color(0xFFEF4444), CircleShape),
                        )
                    }
                    IconButton(onClick = model::loadWorkspace) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = if (wideLayout) 24.dp else 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Hola, ${account.user.displayName.substringBefore(' ')} 👋",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Box {
                        Row(
                            modifier = Modifier
                                .clickable(enabled = account.shops.size > 1) { branches = true }
                                .padding(vertical = 2.dp)
                                .then(if (account.shops.size > 1) Modifier.testTag("branch_picker") else Modifier),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = account.user.shopName ?: "Taller Principal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Cambiar taller",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(expanded = branches, onDismissRequest = { branches = false }) {
                            account.shops.forEach { shop ->
                                DropdownMenuItem(
                                    text = { Text(shop.shopName) },
                                    onClick = {
                                        branches = false
                                        if (shop.shopId != account.user.shopId) model.switchShop(shop.shopId)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            state.error?.let { item { WorkshopError(it) } }
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }

            state.summary?.let { summary ->
                val heroOrders = if (account.user.role == "Tech") summary.myOpenOrders else summary.openOrders
                val unassignedCount = state.orders.count { it.assignedTechnicianId == null }
                val inProcessCount = state.orders.count {
                    it.status.equals("InProgress", ignoreCase = true) ||
                        it.status.equals("Diagnosing", ignoreCase = true)
                }

                item {
                    Card(
                        onClick = { model.selectSection(FixiSection.Orders) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF134E5E), Color(0xFF1B7A8C), Color(0xFF25D2D9)),
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = null,
                                    modifier = Modifier.padding(10.dp).size(22.dp),
                                    tint = Color.White,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Órdenes hoy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Text(
                                    text = heroOrders.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionMetric(
                            title = "Por asignar",
                            value = unassignedCount.toString(),
                            onClick = model::openOrderBoard,
                            modifier = Modifier.weight(1f),
                        )
                        ActionMetric(
                            title = "En proceso",
                            value = inProcessCount.coerceAtLeast(heroOrders - summary.readyOrders).coerceAtLeast(0).toString(),
                            onClick = model::openOrderBoard,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionMetric(
                            title = "Por entregar",
                            value = summary.readyOrders.toString(),
                            onClick = model::openOrderBoard,
                            modifier = Modifier.weight(1f),
                        )
                        ActionMetric(
                            title = "Atrasadas",
                            value = summary.overdueOrders.toString(),
                            onClick = model::openOrderBoard,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if ("reports" in account.permissions) {
                    summary.today?.let { today ->
                        val itemsList = today.byCurrency.ifEmpty {
                            listOf(CurrencyAmount(today.currency.ifBlank { "MXN" }, today.converted ?: 0.0))
                        }
                        items(itemsList) { amount ->
                            Card(
                                onClick = model::openReports,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AttachMoney,
                                                contentDescription = null,
                                                modifier = Modifier.padding(6.dp).size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Ingresos de hoy",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = workshopMoney(amount.amount, amount.currency),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(26.dp),
                                        tint = Color(0xFF14B8A6),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                FixiV5SectionTitle(
                    title = "Órdenes de hoy",
                    actionLabel = "Ver todas",
                    onAction = { model.selectSection(FixiSection.Orders) },
                )
            }

            if (!state.busy && state.orders.isEmpty()) {
                item {
                    FixiV5Empty(
                        title = "Sin órdenes abiertas",
                        description = "Las nuevas reparaciones aparecerán aquí.",
                        modifier = Modifier.testTag("dashboard_empty_orders"),
                    )
                }
            }

            items(state.orders.take(2), key = { it.id }) { order ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.fillMaxWidth(if (wideLayout) 0.72f else 1f)) {
                        OrderCard(order) { model.openOrder(order.id) }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if ("orders.manage" in account.permissions) {
                        DashboardAction(
                            label = "Recibir equipo",
                            icon = Icons.Rounded.Add,
                            highlighted = true,
                            modifier = Modifier.weight(1f).testTag("dashboard_reception_cta"),
                            enabled = !state.busy,
                        ) { model.startReception() }
                    }
                    DashboardAction(
                        label = if ("sales" in account.permissions) "Nueva venta" else "Crear orden",
                        icon = if ("sales" in account.permissions) Icons.Rounded.ReceiptLong else Icons.Rounded.Description,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    ) {
                        if ("sales" in account.permissions) model.openPos() else model.startReception()
                    }
                    DashboardAction(
                        label = "Cliente",
                        icon = Icons.Rounded.PersonOutline,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    ) { model.selectSection(FixiSection.Customers) }
                    DashboardAction(
                        label = "Catálogo",
                        icon = Icons.Rounded.Inventory2,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    ) { model.selectSection(FixiSection.Catalogs) }
                }
            }

            if ("sales" in account.permissions) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = model::openCashRegister, modifier = Modifier.weight(1f)) {
                            Text("Caja")
                        }
                        OutlinedButton(
                            onClick = { model.selectSection(FixiSection.More) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Más operaciones")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkshopOrders(state: FixiUiState, model: FixiViewModel) {
    var statusFilter by rememberSaveable { mutableStateOf("All") }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val columnWidth = ((screenWidthDp - 40) / 3).coerceAtLeast(112).dp

    val filteredOrders = remember(state.orders, statusFilter) {
        when (statusFilter) {
            "Unassigned" -> state.orders.filter { it.assignedTechnicianId == null }
            "InProgress" -> state.orders.filter {
                it.status.equals("InProgress", ignoreCase = true) ||
                    it.status.equals("Diagnosing", ignoreCase = true)
            }
            "Ready" -> state.orders.filter { it.status.equals("Ready", ignoreCase = true) }
            else -> state.orders
        }
    }

    Scaffold(
        bottomBar = {
            FixiBottomBar(state.currentSection, state.account?.permissions.orEmpty(), model::selectSection)
        },
        floatingActionButton = {
            if ("orders.manage" in state.account?.permissions.orEmpty() && !state.showOrderBoard) {
                FloatingActionButton(
                    onClick = { model.startReception() },
                    shape = CircleShape,
                    containerColor = Color(0xFF14B8A6),
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Recibir equipo")
                }
            }
        },
        topBar = {
            TopAppBar(
                title = { Text("Órdenes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        if (state.showOrderBoard) model.loadOrderBoard() else model.searchOrders()
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!state.showOrderBoard) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = model::onQuery,
                    placeholder = { Text("Buscar por folio, equipo o cliente...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val unassignedCount = state.orders.count { it.assignedTechnicianId == null }
                    val inProgressCount = state.orders.count {
                        it.status.equals("InProgress", ignoreCase = true) ||
                            it.status.equals("Diagnosing", ignoreCase = true)
                    }
                    val chips = listOf(
                        "All" to "Todas (${state.orders.size})",
                        "Unassigned" to "Por asignar ($unassignedCount)",
                        "InProgress" to "En proceso ($inProgressCount)",
                    )
                    items(chips, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(999.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                    SegmentedButton(
                        selected = !state.showOrderBoard,
                        onClick = { if (state.showOrderBoard) model.toggleOrderBoard() },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("orders_view_list"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lista")
                    }
                    SegmentedButton(
                        selected = state.showOrderBoard,
                        onClick = { if (!state.showOrderBoard) model.toggleOrderBoard() },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("orders_view_board"),
                    ) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tablero")
                    }
                }
                if (!state.showOrderBoard) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Más recientes ⌄",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.error?.let { Box(Modifier.padding(horizontal = 12.dp)) { WorkshopError(it) } }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

            if (state.showOrderBoard) {
                if (state.orderBoard != null) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.orderBoard.columns, key = { it.status }) { column ->
                            val laneColor = when (column.status) {
                                "Received" -> Color(0xFFFEF3C7)
                                "Ready", "Delivered" -> Color(0xFFDCFCE7)
                                else -> Color(0xFFE0F2FE)
                            }
                            Column(
                                modifier = Modifier
                                    .width(columnWidth)
                                    .fillMaxHeight()
                                    .background(laneColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${column.label} (${column.count})",
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (column.items.isEmpty()) {
                                        item {
                                            Text(
                                                text = "Sin órdenes",
                                                modifier = Modifier.padding(8.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    items(column.items, key = { it.id }) { order ->
                                        Card(
                                            onClick = { model.openOrder(order.id) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PhoneAndroid,
                                                        contentDescription = null,
                                                        modifier = Modifier.padding(4.dp).size(14.dp),
                                                        tint = FixoraTheme.primaryOnSurface,
                                                    )
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = order.code,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = order.deviceLabel,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (!state.busy) {
                    FixiV5Empty("Tablero vacío", "No se encontraron estados de reparación.", Modifier.padding(20.dp))
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!state.busy && filteredOrders.isEmpty()) {
                        item {
                            FixiV5Empty("Sin órdenes", "No hay reparaciones disponibles con estos filtros.")
                        }
                    }
                    items(filteredOrders, key = { it.id }) { order ->
                        OrderCard(order) { model.openOrder(order.id) }
                    }
                    if (state.ordersHasMore) {
                        item {
                            OutlinedButton(
                                onClick = model::loadMoreOrders,
                                enabled = !state.busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Cargar más órdenes")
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
internal fun WorkshopReception(state: FixiUiState, model: FixiViewModel) {
    val focus = LocalFocusManager.current
    val step = state.receptionStep
    var deviceType by rememberSaveable { mutableStateOf("Celular") }

    LaunchedEffect(step, state.receiveCustomerId) {
        if (step == 1 && state.receiveCustomerId != null) model.loadReceptionDevices()
    }
    BackHandler { model.receptionBack() }

    Scaffold(
        bottomBar = {
            FixiV5FixedActionBar {
                if (step > 0) {
                    TextButton(onClick = model::receptionBack, enabled = !state.busy) {
                        Text("Atrás")
                    }
                }
                Button(
                    onClick = {
                        focus.clearFocus()
                        if (step == 2) model.submitReception() else model.receptionNext()
                    },
                    enabled = when (step) {
                        0 -> !state.busy && state.receiveCustomerId != null
                        1 -> !state.busy &&
                            state.receiveBrand.trim().length >= 2 &&
                            state.receiveModel.trim().length >= 2 &&
                            state.receiveIssue.trim().length >= 5
                        else -> !state.busy && !state.receiveDeviceOutcomeUncertain && state.receiveCustomerId != null
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF14B8A6),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(if (step == 2) "receive_order_submit" else "reception_next"),
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Siguiente →"
                            1 -> "Siguiente →"
                            else -> if (state.busy) "Guardando…" else "✓ Registrar equipo"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "Recepción de equipo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Paso ${step + 1} de 3",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = model::receptionBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cancelar")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .testTag("reception_form_list"),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ReceptionProgress(step) }
            state.error?.let { item { WorkshopError(it) } }
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }

            when (step) {
                0 -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = Color(0xFF14B8A6),
                                    )
                                    Text(
                                        text = "Datos del cliente",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                OutlinedButton(
                                    onClick = model::toggleReceptionCustomerEditor,
                                    enabled = !state.busy && state.receiveCreatedDeviceId == null,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (state.receptionCustomerEditor) "Cerrar nuevo cliente" else "Registrar nuevo cliente")
                                }
                                if (state.receptionCustomerEditor) {
                                    OutlinedTextField(
                                        value = state.customerName,
                                        onValueChange = model::onCustomerName,
                                        label = { Text("Nombre *") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = state.customerPhone,
                                        onValueChange = model::onCustomerPhone,
                                        label = { Text("Teléfono *") },
                                        trailingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = state.customerEmail,
                                        onValueChange = model::onCustomerEmail,
                                        label = { Text("Correo") },
                                        trailingIcon = { Icon(Icons.Rounded.MailOutline, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = { focus.clearFocus(); model.createCustomer() },
                                        enabled = !state.busy &&
                                            state.customerName.trim().length >= 3 &&
                                            state.customerPhone.filter(Char::isDigit).length >= 6,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Guardar cliente")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Buscar cliente existente",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                OutlinedTextField(
                                    value = state.receptionCustomerQuery,
                                    onValueChange = model::searchReceptionCustomers,
                                    label = { Text("Por nombre, teléfono o correo") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                )
                            }
                        }
                    }

                    items(state.customers, key = { it.id }) { customer ->
                        val selected = customer.id == state.receiveCustomerId
                        Card(
                            onClick = { model.onReceiveCustomer(customer.id) },
                            enabled = !state.busy && state.receiveCreatedDeviceId == null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            ),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(0xFF14B8A6) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Column(Modifier.weight(1f)) {
                                    Text(customer.fullName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = customer.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    if (!state.busy && state.customers.isEmpty()) {
                        item {
                            Text(
                                text = "No se encontraron clientes. Puedes registrar uno aquí.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneAndroid,
                                        contentDescription = null,
                                        tint = Color(0xFF14B8A6),
                                    )
                                    Text(
                                        text = "Datos del equipo",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                Text("Tipo de dispositivo *", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Celular", "Tablet", "Laptop").forEach { kind ->
                                        FilterChip(
                                            selected = deviceType == kind,
                                            onClick = { deviceType = kind },
                                            label = { Text(kind) },
                                        )
                                    }
                                }

                                if (state.receptionDevices.isNotEmpty() && state.receiveCreatedDeviceId == null) {
                                    Text("Equipos de este cliente", style = MaterialTheme.typography.titleSmall)
                                    state.receptionDevices.forEach { device ->
                                        OutlinedCard(
                                            onClick = { model.selectReceptionDevice(device) },
                                            enabled = !state.busy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("reception_device_${device.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                RadioButton(
                                                    selected = state.receiveExistingDeviceId == device.id,
                                                    onClick = null,
                                                )
                                                Text(
                                                    text = "${device.brand} ${device.model}",
                                                    modifier = Modifier.padding(start = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                    TextButton(
                                        onClick = { model.selectReceptionDevice(null) },
                                        enabled = !state.busy,
                                    ) {
                                        Text("Registrar otro equipo")
                                    }
                                }

                                OutlinedTextField(
                                    value = state.receiveBrand,
                                    onValueChange = model::onReceiveBrand,
                                    enabled = state.receiveCreatedDeviceId == null && state.receiveExistingDeviceId == null,
                                    label = { Text("Marca *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = state.receiveModel,
                                    onValueChange = model::onReceiveModel,
                                    enabled = state.receiveCreatedDeviceId == null && state.receiveExistingDeviceId == null,
                                    label = { Text("Modelo *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = state.receiveIssue,
                                    onValueChange = model::onReceiveIssue,
                                    enabled = !state.receiveOrderRequestStarted,
                                    label = { Text("Falla reportada *") },
                                    supportingText = {
                                        Text(
                                            text = "${state.receiveIssue.length} / 200",
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.End,
                                        )
                                    },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = state.receiveNotes,
                                    onValueChange = model::onReceiveNotes,
                                    enabled = !state.receiveOrderRequestStarted,
                                    label = { Text("Notas de recepción (opcional)") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text("¿El equipo enciende?", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(null to "Sin revisar", true to "Sí", false to "No").forEach { (value, label) ->
                                        FilterChip(
                                            selected = state.receivePowersOn == value,
                                            onClick = { model.onReceivePowersOn(value) },
                                            enabled = !state.busy,
                                            label = { Text(label) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = Color(0xFF14B8A6),
                                    )
                                    Text(
                                        text = "Confirmar recepción",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                val customer = state.customers.firstOrNull { it.id == state.receiveCustomerId }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Column {
                                        Text(
                                            text = "Cliente",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = customer?.fullName ?: "Cliente seleccionado",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneAndroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Column {
                                        Text(
                                            text = "Equipo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = state.receiveModel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${state.receiveBrand} · $deviceType",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Build,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Column {
                                        Text(
                                            text = "Falla reportada",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = state.receiveIssue,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (state.receiveNotes.isNotBlank()) {
                                            Text(
                                                text = state.receiveNotes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                val defaultCurrency = state.shopSettings?.defaultCurrency ?: "MXN"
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
                                            imageVector = Icons.Rounded.AttachMoney,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Column {
                                            Text(
                                                text = "Anticipo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = workshopMoney(0.0, defaultCurrency),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.End,
                                        ) {
                                            Text(
                                                text = "Total estimado",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = workshopMoney(0.0, defaultCurrency),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = FixoraTheme.primaryOnSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.receiveDeviceOutcomeUncertain) {
                        item {
                            WorkshopError("Se interrumpió la respuesta al registrar el equipo. Verifica en Fixi Web si se creó antes de continuar; no se reenviará automáticamente.")
                        }
                    }
                    if (state.receiveCreatedDeviceId != null) {
                        item {
                            Text(
                                text = "El equipo ya está registrado. Se recuperará la misma recepción.",
                                color = FixoraTheme.primaryOnSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}