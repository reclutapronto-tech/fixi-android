package com.techfix.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FixiV5OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = FixoraTheme.primaryOnSurface),
        content = content,
    )
}

@Composable
fun FixiV5TopTitle(title: String, subtitle: String = "FIXI") {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun FixiV5PageIntro(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.padding(4.dp).size(11.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = FixoraTheme.primaryOnSurface,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun FixiV5SectionTitle(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun FixiV5DeviceThumbnail(
    deviceLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val normalized = deviceLabel.lowercase()
    val isSynthetic = normalized.contains("sintético") || normalized.contains("sintetico") || normalized.contains("prueba")
    val isTablet = normalized.contains("ipad") || normalized.contains("tablet")
    val isDarkPhone = normalized.contains("iphone 13") || normalized.contains("iphone 11") || normalized.contains("xiaomi")
    val isBlueCyanPhone = normalized.contains("iphone 12") || normalized.contains("samsung") || normalized.contains("s23")

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
    ) {
        if (isSynthetic) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(size * 0.58f),
                    tint = Color(0xFF64748B),
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val w = this.size.width
                val h = this.size.height
                val phoneW = if (isTablet) w * 0.78f else w * 0.62f
                val phoneH = h * 0.92f
                val left = (w - phoneW) / 2f
                val top = (h - phoneH) / 2f

                drawRoundRect(
                    color = if (isTablet) Color(0xFFCBD5E1) else Color(0xFF1E293B),
                    topLeft = Offset(left, top),
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(6f, 6f),
                )

                val pad = 2.2f
                val screenBrush = when {
                    isTablet -> Brush.linearGradient(
                        colors = listOf(Color(0xFF38BDF8), Color(0xFFFDE047), Color(0xFFF97316)),
                        start = Offset(left, top),
                        end = Offset(left + phoneW, top + phoneH),
                    )
                    isDarkPhone -> Brush.linearGradient(
                        colors = listOf(Color(0xFF0F172A), Color(0xFF334155), Color(0xFF1E293B)),
                        start = Offset(left, top),
                        end = Offset(left + phoneW, top + phoneH),
                    )
                    isBlueCyanPhone -> Brush.linearGradient(
                        colors = listOf(Color(0xFF1D4ED8), Color(0xFF0284C7), Color(0xFF38BDF8)),
                        start = Offset(left, top),
                        end = Offset(left + phoneW, top + phoneH),
                    )
                    else -> Brush.linearGradient(
                        colors = listOf(Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF06B6D4)),
                        start = Offset(left, top),
                        end = Offset(left + phoneW, top + phoneH),
                    )
                }

                drawRoundRect(
                    brush = screenBrush,
                    topLeft = Offset(left + pad, top + pad),
                    size = Size(phoneW - pad * 2, phoneH - pad * 2),
                    cornerRadius = CornerRadius(4f, 4f),
                )

                val notchW = phoneW * 0.34f
                val notchH = 2.2f
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(left + (phoneW - notchW) / 2f, top + pad + 2f),
                    size = Size(notchW, notchH),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
    }
}

@Composable
fun FixiV5CatalogThumbnail(
    name: String,
    category: String?,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
) {
    val text = "$name ${category.orEmpty()}".lowercase()
    val isBattery = text.contains("bater")
    val isCable = text.contains("cable") || text.contains("cargador") || text.contains("usb")
    val isCase = text.contains("funda") || text.contains("mica") || text.contains("case")

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                isBattery -> {
                    Surface(
                        modifier = Modifier.size(width = 22.dp, height = 32.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF1E293B),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = Color(0xFF22C55E),
                            )
                        }
                    }
                }
                isCable -> {
                    Icon(
                        imageVector = Icons.Rounded.Usb,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = Color(0xFF64748B),
                    )
                }
                isCase -> {
                    Surface(
                        modifier = Modifier.size(width = 22.dp, height = 34.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF475569),
                    ) {}
                }
                else -> {
                    Surface(
                        modifier = Modifier.size(width = 22.dp, height = 34.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                    ) {}
                }
            }
        }
    }
}

@Composable
fun FixiV5SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(999.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xFFF1F5F9),
            unfocusedContainerColor = Color(0xFFF1F5F9),
            focusedBorderColor = Color(0xFF14B8A6),
            unfocusedBorderColor = Color(0xFFE2E8F0),
        ),
        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        modifier = modifier.fillMaxWidth().heightIn(min = 46.dp),
    )
}

@Composable
fun FixiV5FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(32.dp),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color(0xFF14B8A6) else Color(0xFFF1F5F9),
        border = if (selected) null else BorderStroke(1.dp, Color(0xFFE2E8F0)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun FixiV5ViewToggle(
    isBoard: Boolean,
    onSelectList: () -> Unit,
    onSelectBoard: () -> Unit,
    modifier: Modifier = Modifier,
    listTag: String = "orders_view_list",
    boardTag: String = "orders_view_board",
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(38.dp),
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
    ) {
        Row(Modifier.fillMaxSize().padding(3.dp)) {
            Surface(
                onClick = onSelectList,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag(listTag),
                shape = RoundedCornerShape(999.dp),
                color = if (!isBoard) Color(0xFF14B8A6) else Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ListAlt,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (!isBoard) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Lista",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (!isBoard) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                onClick = onSelectBoard,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag(boardTag),
                shape = RoundedCornerShape(999.dp),
                color = if (isBoard) Color(0xFF14B8A6) else Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (isBoard) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Tablero",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isBoard) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun FixiV5FieldLabel(label: String, required: Boolean = false) {
    Text(
        text = buildAnnotatedString {
            append(label)
            if (required) {
                append(" ")
                withStyle(SpanStyle(color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)) {
                    append("*")
                }
            }
        },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun FixiV5LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    counterText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FixiV5FieldLabel(label = label, required = required)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            placeholder = if (placeholder != null) {
                { Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else null,
            leadingIcon = if (leadingIcon != null) {
                { Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else null,
            trailingIcon = if (trailingIcon != null) {
                { Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else null,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFFF8FAFC),
                unfocusedContainerColor = Color(0xFFF8FAFC),
                disabledContainerColor = Color(0xFFF1F5F9),
                focusedBorderColor = Color(0xFF14B8A6),
                unfocusedBorderColor = Color(0xFFE2E8F0),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (counterText != null) {
            Text(
                text = counterText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
fun FixiV5DropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FixiV5FieldLabel(label = label, required = required)
        Box {
            Surface(
                onClick = { if (enabled) expanded = true },
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = selectedValue.ifBlank { "Seleccionar..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun FixiV5Metric(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    trendText: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val isWarning = title.contains("asignar", ignoreCase = true) ||
        title.contains("Atrasada", ignoreCase = true) ||
        title.contains("Stock", ignoreCase = true)
    val isSuccess = title.contains("Lista", ignoreCase = true) ||
        title.contains("Entregada", ignoreCase = true) ||
        title.contains("Ingresos", ignoreCase = true) ||
        title.contains("Tasa", ignoreCase = true)
    val isPurple = (title.contains("entrega", ignoreCase = true) && !title.contains("Entregada", ignoreCase = true)) ||
        title.contains("Ticket", ignoreCase = true) ||
        title.contains("Cotiza", ignoreCase = true)

    val containerBg = when {
        isWarning -> Color(0xFFFEF9C3).copy(alpha = 0.65f)
        isSuccess -> Color(0xFFDCFCE7).copy(alpha = 0.65f)
        isPurple -> Color(0xFFF3E8FF).copy(alpha = 0.65f)
        else -> Color(0xFFE0F2FE).copy(alpha = 0.65f)
    }

    val iconTint = when {
        isWarning -> Color(0xFFD97706)
        isSuccess -> Color(0xFF16A34A)
        isPurple -> Color(0xFF9333EA)
        else -> Color(0xFF0284C7)
    }

    val symbol = when {
        title.contains("Entregada", ignoreCase = true) || title.contains("Lista", ignoreCase = true) || title.contains("Tasa", ignoreCase = true) -> Icons.Rounded.CheckCircle
        title.contains("asignar", ignoreCase = true) || title.contains("Atrasada", ignoreCase = true) -> Icons.Rounded.Schedule
        title.contains("entrega", ignoreCase = true) || title.contains("Stock", ignoreCase = true) -> Icons.Rounded.Inventory2
        title.contains("Ingreso", ignoreCase = true) -> Icons.Rounded.Payments
        title.contains("Ticket", ignoreCase = true) -> Icons.Rounded.LocalOffer
        title.contains("Órdenes", ignoreCase = true) -> Icons.AutoMirrored.Rounded.ListAlt
        else -> Icons.Rounded.Build
    }

    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(shape = CircleShape, color = iconTint.copy(alpha = 0.15f)) {
                Icon(
                    imageVector = symbol,
                    contentDescription = null,
                    modifier = Modifier.padding(5.dp).size(16.dp),
                    tint = iconTint,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trendText != null) {
                    Text(
                        text = trendText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF16A34A),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    val cardModifier = modifier.fillMaxWidth().heightIn(min = 64.dp)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = cardModifier,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = containerBg),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) { content() }
    } else {
        Card(
            modifier = cardModifier,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = containerBg),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) { content() }
    }
}

@Composable
fun FixiV5StatusBadge(status: String, label: String, isOverdue: Boolean = false) {
    val (bg, fg) = when {
        isOverdue -> Color(0xFFFEE2E2) to Color(0xFFB91C1C)
        status.equals("Received", ignoreCase = true) ||
            status.equals("Pending", ignoreCase = true) ||
            label.contains("asignar", ignoreCase = true) ||
            label.contains("Pendiente", ignoreCase = true) ->
            Color(0xFFFEF3C7) to Color(0xFFB45309)
        status.equals("Diagnosing", ignoreCase = true) || label.contains("Diagn", ignoreCase = true) ->
            Color(0xFFEDE9FE) to Color(0xFF6D28D9)
        status.equals("Ready", ignoreCase = true) ||
            status.equals("Delivered", ignoreCase = true) ||
            status.equals("Paid", ignoreCase = true) ||
            label.contains("Listo", ignoreCase = true) ||
            label.contains("Pagado", ignoreCase = true) ||
            label.contains("Normal", ignoreCase = true) ->
            Color(0xFFDCFCE7) to Color(0xFF15803D)
        else -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
    }
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun FixiV5DonutDistributionCard(
    title: String,
    totalCount: Int,
    totalLabel: String = "órdenes",
    segments: List<Triple<String, Int, Color>>,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (totalCount <= 0 || segments.isEmpty()) {
                Text(
                    text = "Sin órdenes registradas en este período.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(82.dp)) {
                            var startAngle = -90f
                            val sum = segments.sumOf { it.second }.coerceAtLeast(1)
                            segments.forEach { (_, count, color) ->
                                val sweep = (count.toFloat() / sum.toFloat()) * 360f
                                if (sweep > 0f) {
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt),
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = totalCount.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = totalLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val sum = segments.sumOf { it.second }.coerceAtLeast(1)
                        segments.forEach { (label, count, color) ->
                            val pct = ((count * 100.0) / sum).toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(Modifier.size(8.dp).background(color, CircleShape))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "$count ($pct%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FixiV5Empty(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    imageVector = Icons.Rounded.Inbox,
                    contentDescription = null,
                    modifier = Modifier.padding(12.dp).size(28.dp),
                    tint = FixoraTheme.primaryOnSurface,
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction, shape = RoundedCornerShape(10.dp)) { Text(actionLabel) }
            }
        }
    }
}

@Composable
fun FixiV5ActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp).size(20.dp),
                    tint = FixoraTheme.primaryOnSurface,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Abrir $title",
                modifier = Modifier.size(18.dp),
                tint = FixoraTheme.primaryOnSurface,
            )
        }
    }
}

@Composable
fun FixiV5PageColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.widthIn(max = FixiV5Layout.formMaximumWidth),
        verticalArrangement = Arrangement.spacedBy(FixiV5Layout.sectionGap),
        content = content,
    )
}

@Composable
fun FixiV5FixedActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = FixiV5Layout.pageHorizontal, vertical = FixiV5Layout.cardGap),
            horizontalArrangement = Arrangement.spacedBy(FixiV5Layout.cardGap),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
