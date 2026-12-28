package com.techfix.app

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Aviso de actualización para la APK descargada directo (fuera de Play Store).
 *
 * Al abrir la app se consulta un JSON público y estable:
 *   https://fixi.serviciosdigitalesmx.online/android-version.json
 * con los campos latestVersionName, latestVersionCode,
 * minSupportedVersionCode, downloadUrl y mensaje.
 *
 * Si el versionCode instalado es menor que latestVersionCode se muestra un
 * diálogo con botón de descarga. La APK nueva debe llevar el mismo paquete
 * (applicationId), la misma firma y un versionCode mayor para instalarse
 * encima conservando los datos. Si el versionCode instalado es menor que
 * minSupportedVersionCode el diálogo no se puede cerrar sin actualizar.
 *
 * Cualquier fallo de red o de formato se ignora en silencio: el aviso nunca
 * debe impedir abrir la app.
 */
private const val ANDROID_VERSION_URL =
    "https://fixi.serviciosdigitalesmx.online/android-version.json"
private const val ALLOWED_DOWNLOAD_PREFIX =
    "https://fixi.serviciosdigitalesmx.online/"

private data class AndroidUpdate(
    val latestVersionName: String,
    val latestVersionCode: Int,
    val minSupportedVersionCode: Int,
    val downloadUrl: String,
    val mensaje: String,
)

private suspend fun fetchAndroidUpdate(): AndroidUpdate? = withContext(Dispatchers.IO) {
    runCatching {
        val connection = (URL(ANDROID_VERSION_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 5_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val downloadUrl = json.optString("downloadUrl")
            // Solo se abre una descarga del dominio oficial de Fixi.
            if (!downloadUrl.startsWith(ALLOWED_DOWNLOAD_PREFIX)) return@runCatching null
            AndroidUpdate(
                latestVersionName = json.optString("latestVersionName"),
                latestVersionCode = json.optInt("latestVersionCode", 0),
                minSupportedVersionCode = json.optInt("minSupportedVersionCode", 1),
                downloadUrl = downloadUrl,
                mensaje = json.optString(
                    "mensaje",
                    "Hay una actualización de Fixi disponible.",
                ),
            )
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

@Composable
fun FixiUpdateDialog() {
    val context = LocalContext.current
    var update by remember { mutableStateOf<AndroidUpdate?>(null) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val remote = fetchAndroidUpdate()
        if (remote != null && BuildConfig.VERSION_CODE < remote.latestVersionCode) {
            update = remote
        }
    }

    val available = update
    if (available == null || dismissed) return

    val forced = BuildConfig.VERSION_CODE < available.minSupportedVersionCode
    AlertDialog(
        onDismissRequest = { if (!forced) dismissed = true },
        title = { Text("Hay una actualización de Fixi") },
        text = {
            Text(
                buildString {
                    append(available.mensaje)
                    if (available.latestVersionName.isNotBlank()) {
                        append("\n\nVersión ${available.latestVersionName} disponible")
                        append(" (tienes la ${BuildConfig.VERSION_NAME}).")
                    }
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(available.downloadUrl)),
                        )
                    }
                    if (!forced) dismissed = true
                },
            ) {
                Text("Descargar actualización")
            }
        },
        dismissButton = {
            if (!forced) {
                TextButton(onClick = { dismissed = true }) {
                    Text("Ahora no")
                }
            }
        },
    )
}
