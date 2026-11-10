package com.techfix.app.fixi

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

@Composable
internal fun EvidenceCard(evidence: OrderEvidence, model: FixiViewModel) {
    var retry by remember(evidence.id) { mutableIntStateOf(0) }
    var expanded by remember(evidence.id) { mutableStateOf(false) }
    var error by remember(evidence.id, retry) { mutableStateOf(false) }
    var bitmap by remember(evidence.fileId, retry) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(evidence.fileId, evidence.contentType, retry) {
        bitmap = null
        val file = evidence.fileId
        if (file == null || evidence.contentType?.startsWith("image/") != true) {
            return@LaunchedEffect
        }
        try { bitmap = model.evidencePreview(file) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { error = true }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            bitmap?.let { image ->
                Image(image.asImageBitmap(), evidence.label ?: evidence.fileName ?: "Evidencia de la reparación",
                    Modifier.fillMaxWidth().height(190.dp).testTag("evidence_preview").clickable { expanded = true }, contentScale = ContentScale.Crop)
                TextButton(onClick = { expanded = true }) { Text("Ver foto") }
            }
            if (bitmap == null && !error && evidence.fileId != null && evidence.contentType?.startsWith("image/") == true) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error) TextButton(onClick = { retry++ }) { Text("No se pudo cargar la foto · Reintentar") }
            Text(evidence.fileName ?: evidence.label ?: "Archivo adjunto", style = MaterialTheme.typography.titleSmall)
            evidence.createdAtUtc.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
    }
    if (expanded && bitmap != null) AlertDialog(onDismissRequest = { expanded = false },
        confirmButton = { TextButton(onClick = { expanded = false }) { Text("Cerrar foto") } },
        text = { Image(requireNotNull(bitmap).asImageBitmap(), evidence.label ?: "Foto de la reparación", Modifier.fillMaxWidth().heightIn(max = 460.dp), contentScale = ContentScale.Fit) })
}
