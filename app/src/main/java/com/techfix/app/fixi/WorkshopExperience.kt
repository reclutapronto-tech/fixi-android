package com.techfix.app.fixi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.techfix.app.core.designsystem.*
import com.techfix.app.core.designsystem.FixiV5OutlinedButton as OutlinedButton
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
                subtitle = "Todas las reparaciones de tu taller, bajo control",
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FixiV5LabeledTextField(
                        label = "Correo",
                        value = state.email,
                        onValueChange = model::onEmail,
                        required = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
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
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let { WorkshopError(it) }
                    Button(
                        onClick = { focus.clearFocus(); model.login() },
                        enabled = !state.busy && state.email.isNotBlank() && state.password.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14B8A6), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("login_submit"),
                    ) {
                        if (state.busy) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White)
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, _ ->
                val isCompleted = index < step
                val isCurrent = index == step
                val circleBg = when {
                    isCompleted -> completeColor
                    isCurrent -> activeColor
                    else -> Color(0xFFCBD5E1)
                }
                Surface(shape = CircleShape, color = circleBg, modifier = Modifier.size(26.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = Color.White,
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
                if (index < labels.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 2.dp,
                        color = if (index < step) completeColor else Color(0xFFCBD5E1),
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
            .heightIn(min = 68.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (highlighted) Color(0xFF14B8A6) else Color(0xFFF1F5F9),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.padding(5.dp).size(18.dp),
                    tint = if (highlighted) Color.White else MaterialTheme.colorScheme.onSurface,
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
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(14.dp),
                            shape = CircleShape,
                            color = Color(0xFFEF4444),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = if (wideLayout) 24.dp else 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Hola, ${account.user.displayName.substringBefore(' ')} 👋",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Box {
                        Row(
                            modifier = Modifier
                                .clickable(enabled = account.shops.size > 1) { branches = true }
                                .padding(vertical = 2.dp)
                                .then(if (account.shops.size > 1) Modifier.testTag("branch_picker") else Modifier),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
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
                }.coerceAtLeast((heroOrders - summary.readyOrders - unassignedCount).coerceAtLeast(0))
                val deliveredCount = (summary.totalOrders - summary.openOrders).coerceAtLeast(
                    state.orders.count { it.status.equals("Delivered", ignoreCase = true) },
                )

                item {
                    Card(
                        onClick = { model.selectSection(FixiSection.Orders) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF134E5E), Color(0xFF16697A)),
                                    ),
                                ),
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    color = Color(0xFF25D2D9).copy(alpha = 0.35f),
                                    radius = size.height * 0.85f,
                                    center = Offset(size.width * 0.92f, size.height * 0.55f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(shape = CircleShape, color = Color(0xFF25D2D9).copy(alpha = 0.25f)) {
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
                            value = inProcessCount.toString(),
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
                            title = "Entregadas",
                            value = deliveredCount.toString(),
                            onClick = { model.selectSection(FixiSection.Orders) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if ("reports" in account.permissions) {
                    val today = summary.today
                    val primaryRevenue = today?.byCurrency?.firstOrNull()
                        ?: CurrencyAmount(today?.currency?.ifBlank { "MXN" } ?: "MXN", today?.converted ?: 0.0)
                    item {
                        Card(
                            onClick = model::openReports,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(shape = CircleShape, color = Color(0xFFF1F5F9)) {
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
                                            text = workshopMoney(primaryRevenue.amount, primaryRevenue.currency),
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

            items(state.orders.take(1), key = { it.id }) { order ->
                Card(
                    onClick = { model.openOrder(order.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FixiV5DeviceThumbnail(deviceLabel = order.deviceLabel, size = 38.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = order.code,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = order.deviceLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FixiV5StatusBadge(
                            status = order.status,
                            label = order.statusLabel,
                            isOverdue = order.isOverdue,
                        )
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
                        label = "Crear orden",
                        icon = Icons.Rounded.Description,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    ) {
                        if ("orders.manage" in account.permissions) model.startReception()
                        else model.selectSection(FixiSection.Orders)
                    }
                    DashboardAction(
                        label = "Cliente",
                        icon = Icons.Rounded.PersonOutline,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    ) { model.selectSection(FixiSection.Customers) }
                    DashboardAction(
                        label = "Catálogo",
                        icon = Icons.Rounded.Layers,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    ) { model.selectSection(FixiSection.Catalogs) }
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
    val columnWidth = ((screenWidthDp - 40) / 3).coerceAtLeast(110).dp

    val filteredOrders = remember(state.orders, statusFilter) {
        when (statusFilter) {
            "Unassigned" -> state.orders.filter {
                it.assignedTechnicianId == null || it.status.equals("Received", ignoreCase = true)
            }
            "InProgress" -> state.orders.filter {
                it.status.equals("InProgress", ignoreCase = true) ||
                    it.status.equals("Diagnosing", ignoreCase = true)
            }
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
                    Surface(
                        onClick = { if (state.showOrderBoard) model.toggleOrderBoard() else model.searchOrders() },
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.padding(end = 6.dp).size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Search, contentDescription = "Buscar", modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        onClick = { model.toggleOrderBoard() },
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(36.dp)
                            .testTag(if (state.showOrderBoard) "orders_view_list" else "orders_view_board"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.showOrderBoard) Icons.Rounded.Tune else Icons.Rounded.GridView,
                                contentDescription = if (state.showOrderBoard) "Lista" else "Tablero",
                                modifier = Modifier.size(18.dp),
                            )
                        }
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
                FixiV5SearchBar(
                    value = state.query,
                    onValueChange = model::onQuery,
                    placeholder = "Buscar por folio, equipo o cliente...",
                    onSearch = model::searchOrders,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                val unassignedCount = state.orders.count {
                    it.assignedTechnicianId == null || it.status.equals("Received", ignoreCase = true)
                }
                val inProgressCount = state.orders.count {
                    it.status.equals("InProgress", ignoreCase = true) ||
                        it.status.equals("Diagnosing", ignoreCase = true)
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val chips = listOf(
                        "All" to "Todas (${state.orders.size})",
                        "Unassigned" to "Por asignar ($unassignedCount)",
                        "InProgress" to "En proceso ($inProgressCount)",
                    )
                    items(chips, key = { it.first }) { (key, label) ->
                        FixiV5FilterPill(
                            label = label,
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Text(
                        text = "Más recientes ⌄",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                FixiV5ViewToggle(
                    isBoard = true,
                    onSelectList = { if (state.showOrderBoard) model.toggleOrderBoard() },
                    onSelectBoard = { if (!state.showOrderBoard) model.toggleOrderBoard() },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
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
                                    .background(laneColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${column.label} (${column.count})",
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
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
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                FixiV5DeviceThumbnail(deviceLabel = order.deviceLabel, size = 28.dp)
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = order.code,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = order.deviceLabel,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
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
    var showExistingCustomerSearch by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(step, state.receiveCustomerId) {
        if (step == 1 && state.receiveCustomerId != null) model.loadReceptionDevices()
    }
    BackHandler { model.receptionBack() }

    Scaffold(
        bottomBar = {
            FixiV5FixedActionBar {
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
                    shape = RoundedCornerShape(12.dp),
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
                            0, 1 -> "Siguiente →"
                            else -> if (state.busy) "Guardando…" else "✓  Registrar equipo"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ReceptionProgress(step) }
            state.error?.let { item { WorkshopError(it) } }
            if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }

            when (step) {
                0 -> {
                    val selectedCustomer = state.customers.firstOrNull { it.id == state.receiveCustomerId }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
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

                                FixiV5LabeledTextField(
                                    label = "Nombre",
                                    required = true,
                                    value = if (selectedCustomer != null && state.customerName.isBlank()) selectedCustomer.fullName else state.customerName,
                                    onValueChange = model::onCustomerName,
                                    placeholder = "Karla Lozano",
                                )

                                FixiV5LabeledTextField(
                                    label = "Teléfono",
                                    required = true,
                                    value = if (selectedCustomer != null && state.customerPhone.isBlank()) selectedCustomer.phone else state.customerPhone,
                                    onValueChange = model::onCustomerPhone,
                                    placeholder = "812 971 6485",
                                    trailingIcon = Icons.Rounded.Phone,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                )

                                FixiV5LabeledTextField(
                                    label = "Correo",
                                    required = false,
                                    value = if (selectedCustomer != null && state.customerEmail.isBlank()) selectedCustomer.email.orEmpty() else state.customerEmail,
                                    onValueChange = model::onCustomerEmail,
                                    placeholder = "karla@ejemplo.com",
                                    trailingIcon = Icons.Rounded.MailOutline,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                )

                                if (state.customerName.trim().length >= 3 &&
                                    state.customerPhone.filter(Char::isDigit).length >= 6
                                ) {
                                    Button(
                                        onClick = { focus.clearFocus(); model.createCustomer() },
                                        enabled = !state.busy && state.receiveCreatedDeviceId == null,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14B8A6)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Guardar cliente")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            onClick = { showExistingCustomerSearch = !showExistingCustomerSearch },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFECFEFF),
                            border = BorderStroke(1.dp, Color(0xFFA5F3FC)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = Color(0xFF0D9488),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Buscar cliente existente",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Por nombre, teléfono o correo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (showExistingCustomerSearch) {
                        item {
                            FixiV5SearchBar(
                                value = state.receptionCustomerQuery,
                                onValueChange = model::searchReceptionCustomers,
                                placeholder = "Buscar cliente o teléfono",
                            )
                        }
                        items(state.customers, key = { it.id }) { customer ->
                            val selected = customer.id == state.receiveCustomerId
                            Card(
                                onClick = {
                                    model.onReceiveCustomer(customer.id)
                                    showExistingCustomerSearch = false
                                },
                                enabled = !state.busy && state.receiveCreatedDeviceId == null,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) Color(0xFFECFEFF) else MaterialTheme.colorScheme.surface,
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    RadioButton(selected = selected, onClick = null)
                                    Column(Modifier.weight(1f)) {
                                        Text(customer.fullName, fontWeight = FontWeight.Bold)
                                        Text(customer.phone, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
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

                                if (state.receptionDevices.isNotEmpty() && state.receiveCreatedDeviceId == null) {
                                    state.receptionDevices.forEach { device ->
                                        OutlinedCard(
                                            onClick = { model.selectReceptionDevice(device) },
                                            enabled = !state.busy,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("reception_device_${device.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                RadioButton(
                                                    selected = state.receiveExistingDeviceId == device.id,
                                                    onClick = null,
                                                )
                                                Text("${device.brand} ${device.model}", Modifier.padding(start = 6.dp))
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

                                FixiV5DropdownField(
                                    label = "Tipo de dispositivo",
                                    required = true,
                                    selectedValue = deviceType,
                                    options = listOf("Celular", "Tablet", "Laptop", "Smartwatch"),
                                    onSelect = { deviceType = it },
                                    leadingIcon = Icons.Rounded.PhoneAndroid,
                                )

                                FixiV5DropdownField(
                                    label = "Marca",
                                    required = true,
                                    selectedValue = state.receiveBrand.ifBlank { "Apple" },
                                    options = listOf("Apple", "Samsung", "Xiaomi", "Motorola", "Huawei", "Otra"),
                                    onSelect = model::onReceiveBrand,
                                    enabled = state.receiveCreatedDeviceId == null && state.receiveExistingDeviceId == null,
                                    leadingIcon = Icons.Rounded.Devices,
                                )

                                FixiV5LabeledTextField(
                                    label = "Modelo",
                                    required = true,
                                    value = state.receiveModel,
                                    onValueChange = model::onReceiveModel,
                                    enabled = state.receiveCreatedDeviceId == null && state.receiveExistingDeviceId == null,
                                    placeholder = "iPhone 14",
                                )

                                FixiV5LabeledTextField(
                                    label = "Falla reportada",
                                    required = true,
                                    value = state.receiveIssue,
                                    onValueChange = model::onReceiveIssue,
                                    enabled = !state.receiveOrderRequestStarted,
                                    singleLine = false,
                                    minLines = 3,
                                    placeholder = "Pantalla estrellada",
                                    counterText = "${state.receiveIssue.length} / 200",
                                )
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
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
                                                text = customer?.fullName ?: state.customerName.ifBlank { "Cliente seleccionado" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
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
                                                text = "${state.receiveBrand} • $deviceType",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalOffer,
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
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }

                                val defaultCurrency = state.shopSettings?.defaultCurrency ?: "MXN"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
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
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFCCFBF1),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.End,
                                            ) {
                                                Text(
                                                    text = "Total estimado",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF0F766E),
                                                )
                                                Text(
                                                    text = workshopMoney(0.0, defaultCurrency),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF0F172A),
                                                )
                                            }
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
