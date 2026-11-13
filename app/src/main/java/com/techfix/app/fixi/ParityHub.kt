package com.techfix.app.fixi

import com.techfix.app.core.designsystem.FixiV5OutlinedButton as OutlinedButton

import com.techfix.app.core.designsystem.FixiV5PageIntro
import com.techfix.app.core.designsystem.FixiV5TopTitle
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.techfix.app.core.designsystem.FixoraTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ParityHubScreen(state: FixiUiState, model: FixiViewModel) {
    val parity = state.parity
    val context = LocalContext.current
    val permissions = state.account?.permissions.orEmpty()
    var confirm by remember(parity.operationId) { mutableStateOf(false) }
    var pendingFileField by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val fieldKey = pendingFileField
        if (fieldKey != null && uri != null) model.setParityFile(fieldKey, uri)
        pendingFileField = null
    }

    BackHandler { model.parityBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    FixiV5TopTitle(when {
                        parity.operationId != null -> ParityCatalog.byId(parity.operationId)?.title ?: "Función"
                        parity.module != null -> parity.module.label
                        else -> "Funciones avanzadas"
                    }, "MÓDULOS DEL TALLER")
                },
                navigationIcon = {
                    IconButton(onClick = model::parityBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        when {
            parity.operationId != null -> {
                val operation = ParityCatalog.byId(parity.operationId)
                if (operation == null) {
                    Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                        Text("La función ya no existe en el catálogo.")
                    }
                } else {
                    ParityOperationScreen(
                        state = state,
                        operation = operation,
                        model = model,
                        modifier = Modifier.padding(padding),
                        onPickFile = { field ->
                            pendingFileField = field.key
                            val mime = if (field.kind == ParityFieldKind.IMAGE_DATA_URL) "image/*" else "*/*"
                            filePicker.launch(mime)
                        },
                        onOpenExternal = { url ->
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        },
                        onShareFile = { uriString, mime ->
                            val uri = Uri.parse(uriString)
                            val intent = Intent(Intent.ACTION_SEND)
                                .setType(mime.ifBlank { "*/*" })
                                .putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            context.startActivity(Intent.createChooser(intent, "Compartir archivo Fixi"))
                        },
                        requestConfirmation = { confirm = true },
                    )
                }
            }
            parity.module != null -> {
                val module = requireNotNull(parity.module)
                ParityOperationList(
                    module = module,
                    state = state,
                    permissions = permissions,
                    country = state.shopSettings?.country,
                    model = model,
                    modifier = Modifier.padding(padding),
                )
            }
            else -> {
                ParityModuleList(
                    permissions = permissions,
                    country = state.shopSettings?.country,
                    model = model,
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }

    if (confirm) {
        val operation = ParityCatalog.byId(parity.operationId)
        AlertDialog(
            onDismissRequest = { if (!parity.busy) confirm = false },
            title = { Text("Confirmar operación") },
            text = { Text("Esta acción puede modificar o eliminar información. ${operation?.title.orEmpty()} se ejecutará contra la API real del taller.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirm = false
                        model.executeParityOperation()
                    },
                    enabled = !parity.busy,
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }, enabled = !parity.busy) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ParityModuleList(
    permissions: Collection<String>,
    country: String?,
    model: FixiViewModel,
    modifier: Modifier = Modifier,
) {
    val modules = ParityCatalog.modules(permissions).filter { it != ParityModule.Fiscal || parityIsArgentina(country) }
    LazyColumn(
        modifier.fillMaxSize().padding(16.dp).testTag("parity_modules"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Paridad Web → Android", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Aquí viven las funciones administrativas o poco frecuentes. Las tareas diarias siguen en Inicio, Órdenes, Catálogo y Avisos.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        items(modules, key = { it.name }) { module ->
            val count = ParityCatalog.operations(module, permissions).size
            Card(
                Modifier.fillMaxWidth().testTag("module_${module.name}").clickable { model.openParityModule(module) },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(parityModuleIcon(module), contentDescription = null, tint = FixoraTheme.primaryOnSurface)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(module.label, style = MaterialTheme.typography.titleMedium)
                        Text(module.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$count funciones", style = MaterialTheme.typography.labelMedium, color = FixoraTheme.primaryOnSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParityOperationList(
    module: ParityModule,
    state: FixiUiState,
    permissions: Collection<String>,
    country: String?,
    model: FixiViewModel,
    modifier: Modifier = Modifier,
) {
    val operations = ParityCatalog.operations(module, permissions).filter { operation ->
        operation.id != "settings_fiscal" || parityIsArgentina(country)
    }
    LazyColumn(
        modifier.fillMaxSize().padding(16.dp).testTag("parity_operations"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.parity.selectedRecord?.let { record ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Registro seleccionado", style = MaterialTheme.typography.titleSmall)
                        Text(parityRecordTitle(record), style = MaterialTheme.typography.bodyMedium)
                        Text("Las acciones siguientes tomarán IDs y valores de este registro cuando corresponda.", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = model::clearParitySelection) { Text("Quitar selección") }
                    }
                }
            }
        }

        items(operations, key = { it.id }) { operation ->
            Card(
                Modifier.fillMaxWidth().testTag("operation_${operation.id}").clickable { model.openParityOperation(operation) },
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(operation.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            operation.method.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = FixoraTheme.primaryOnSurface,
                        )
                    }
                    Text(operation.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (operation.destructive) {
                        Text("Requiere confirmación", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParityOperationScreen(
    state: FixiUiState,
    operation: ParityOperation,
    model: FixiViewModel,
    modifier: Modifier = Modifier,
    onPickFile: (ParityFieldSpec) -> Unit,
    onOpenExternal: (String) -> Unit,
    onShareFile: (String, String) -> Unit,
    requestConfirmation: () -> Unit,
) {
    val parity = state.parity
    LazyColumn(
        modifier.fillMaxSize().padding(16.dp).testTag("parity_form"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(operation.description, style = MaterialTheme.typography.bodyMedium)
                    Text("Fixi valida tu sesión, sucursal y permisos con RepairShop.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        operation.fields.forEach { field ->
            item(key = "field-${field.key}") {
                ParityField(
                    field = field,
                    value = parity.form[field.key].orEmpty(),
                    selectedFileName = if (parity.fileFieldKey == field.key) parity.fileName else null,
                    enabled = !parity.busy,
                    onChange = { model.setParityField(field.key, it) },
                    onPickFile = { onPickFile(field) },
                )
            }
        }

        parity.error?.let { error ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(error, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }

        parity.message?.let { message ->
            item {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = FixoraTheme.primaryOnSurface)
            }
        }

        item {
            Button(
                onClick = {
                    if (operation.destructive) requestConfirmation() else model.executeParityOperation()
                },
                enabled = !parity.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("parity_execute"),
            ) {
                if (parity.busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 8.dp))
                    Text("Procesando…")
                } else {
                    Text(
                        when (operation.method) {
                            ParityHttpMethod.GET -> "Consultar"
                            ParityHttpMethod.DOWNLOAD -> "Descargar"
                            ParityHttpMethod.UPLOAD -> "Subir archivo"
                            else -> operation.title
                        },
                    )
                }
            }
        }

        parity.externalUrl?.let { url ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enlace generado", style = MaterialTheme.typography.titleSmall)
                        Text(url, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onOpenExternal(url) }) { Text("Abrir enlace") }
                    }
                }
            }
        }

        parity.fileUri?.let { uri ->
            val isChosenInput = parity.fileFieldKey != null
            if (!isChosenInput) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(parity.fileName ?: "Archivo listo", style = MaterialTheme.typography.titleSmall)
                            Button(onClick = { onShareFile(uri, parity.fileMime.orEmpty()) }) { Text("Compartir archivo") }
                        }
                    }
                }
            }
        }

        if (parity.records.isNotEmpty()) {
            item {
                HorizontalDivider()
                Text("Resultados", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                Text("Toca un registro para usarlo en otra acción del mismo módulo.", style = MaterialTheme.typography.bodySmall)
            }
            items(parity.records, key = { record ->
                (record["id"] as? JsonPrimitive)?.contentOrNull ?: record.hashCode().toString()
            }) { record ->
                Card(
                    Modifier.fillMaxWidth().clickable { model.selectParityRecord(record) },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(parityRecordTitle(record), style = MaterialTheme.typography.titleSmall)
                        Text(parityRecordSubtitle(record), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        parityRecordDetails(record).forEach { (label, value) ->
                            Text("$label: $value", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParityField(
    field: ParityFieldSpec,
    value: String,
    selectedFileName: String?,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onPickFile: () -> Unit,
) {
    when (field.kind) {
        ParityFieldKind.BOOLEAN -> {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(field.label, style = MaterialTheme.typography.bodyMedium)
                    field.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Switch(
                    checked = value.equals("true", ignoreCase = true),
                    onCheckedChange = { onChange(it.toString()) },
                    modifier = Modifier.testTag("field_${field.key}"),
                    enabled = enabled,
                )
            }
        }
        ParityFieldKind.CHOICE -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(field.label, style = MaterialTheme.typography.bodyMedium)
                field.options.forEach { option ->
                    FilterChip(
                        selected = value == option,
                        modifier = Modifier.testTag("field_${field.key}_$option"),
                        onClick = { onChange(option) },
                        label = { Text(if (option.isBlank()) "Sin especificar" else option) },
                        enabled = enabled,
                    )
                }
                field.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        ParityFieldKind.FILE, ParityFieldKind.IMAGE_DATA_URL -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(field.label, style = MaterialTheme.typography.bodyMedium)
                selectedFileName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                OutlinedButton(onClick = onPickFile, enabled = enabled) {
                    Text(if (selectedFileName == null) "Seleccionar archivo" else "Cambiar archivo")
                }
                field.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        else -> {
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                label = { Text(field.label + if (field.required) " *" else "") },
                supportingText = { field.hint?.let { Text(it) } },
                enabled = enabled,
                singleLine = field.kind != ParityFieldKind.JSON,
                minLines = if (field.kind == ParityFieldKind.JSON) 4 else 1,
                visualTransformation = if (field.kind == ParityFieldKind.PASSWORD) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                keyboardOptions = if (field.kind == ParityFieldKind.NUMBER) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth().testTag("field_${field.key}"),
            )
        }
    }
}

private fun parityRecordTitle(record: JsonObject): String {
    val keys = listOf("code", "name", "displayName", "fullName", "title", "email", "sku", "id")
    return keys.firstNotNullOfOrNull { key ->
        (record[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    } ?: "Registro"
}

private fun parityRecordSubtitle(record: JsonObject): String {
    val preferred = listOf("status", "role", "email", "phone", "currency", "total", "createdAtUtc", "id")
    val parts = preferred.mapNotNull { key ->
        (record[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }?.let { "$key: $it" }
    }
    return parts.take(3).joinToString(" · ").ifBlank { "Toca para seleccionar" }
}

private fun parityRecordDetails(record: JsonObject): List<Pair<String, String>> {
    val labels = mapOf(
        "customerName" to "Cliente", "customerPhone" to "Teléfono", "deviceLabel" to "Equipo",
        "orderNumber" to "Orden", "balanceDue" to "Saldo", "totalAmount" to "Total",
        "paidAmount" to "Pagado", "currency" to "Moneda", "quantity" to "Cantidad",
        "isActive" to "Activo", "createdAtUtc" to "Creado", "updatedAtUtc" to "Actualizado",
    )
    val hidden = setOf("accesstoken", "refreshtoken", "token", "secret", "password", "certificatepfxbase64", "certificatepassword")
    return record.mapNotNull { (key, value) ->
        if (key.lowercase() in hidden || key.lowercase().contains("token") || key.lowercase().contains("secret")) return@mapNotNull null
        val rendered = when (value) {
            is JsonPrimitive -> value.contentOrNull
            is JsonObject -> "${value.size} campos"
            else -> null
        }?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        (labels[key] ?: key.replace(Regex("([a-z])([A-Z])"), "\$1 \$2").replaceFirstChar(Char::uppercase)) to rendered
    }.take(8)
}

private fun parityModuleIcon(module: ParityModule): ImageVector = when (module) {
    ParityModule.Security -> Icons.Rounded.Lock
    ParityModule.Billing -> Icons.Rounded.CreditCard
    ParityModule.Users -> Icons.Rounded.People
    ParityModule.Branches -> Icons.Rounded.Business
    ParityModule.Settings -> Icons.Rounded.Settings
    ParityModule.Customers -> Icons.Rounded.People
    ParityModule.Orders -> Icons.Rounded.Tune
    ParityModule.Sales -> Icons.Rounded.ReceiptLong
    ParityModule.Cash -> Icons.Rounded.AccountBalanceWallet
    ParityModule.Inventory -> Icons.Rounded.Inventory2
    ParityModule.Purchasing -> Icons.Rounded.ShoppingCart
    ParityModule.Transfers -> Icons.Rounded.SwapHoriz
    ParityModule.Reports -> Icons.Rounded.Assessment
    ParityModule.Fiscal -> Icons.Rounded.Payments
}

private fun parityIsArgentina(country: String?): Boolean = country?.trim()?.uppercase() in setOf("AR", "ARG", "ARGENTINA")
