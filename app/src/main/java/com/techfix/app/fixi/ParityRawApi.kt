package com.techfix.app.fixi

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Streaming
import retrofit2.http.Url

internal enum class ParityModule(val label: String, val description: String) {
    Security("Cuenta y seguridad", "Sesión, contraseña y seguridad personal."),
    Billing("Suscripción", "Plan, módulos contratados y administración de la suscripción."),
    Users("Personal", "Usuarios, roles y accesos a sucursales."),
    Branches("Sucursales", "Alta, consulta y estado de sucursales."),
    Settings("Administración", "Configuración, integraciones, plantillas y auditoría."),
    Customers("Clientes y equipos", "Operaciones avanzadas de clientes y dispositivos."),
    Orders("Órdenes avanzadas", "Funciones menos frecuentes de reparación, documentos y comunicación."),
    Sales("Ventas y documentos", "Historial, devoluciones y documentos comerciales."),
    Cash("Caja", "Historial de sesiones y reportes de caja."),
    Inventory("Inventario avanzado", "Alta, edición, compatibilidades, importación y exportación."),
    Purchasing("Compras y proveedores", "Proveedores y ciclo completo de órdenes de compra."),
    Transfers("Transferencias", "Movimientos de inventario entre sucursales."),
    Reports("Reportes", "Indicadores operativos, financieros y exportaciones."),
    Fiscal("Fiscal por país", "Funciones fiscales heredadas que sólo aplican donde el backend y el país las habilitan."),
}

internal enum class ParityHttpMethod { GET, POST, PUT, DELETE, DOWNLOAD, UPLOAD }
internal enum class ParityFieldTarget { PATH, QUERY, BODY, FILE }
internal enum class ParityFieldKind { TEXT, PASSWORD, NUMBER, BOOLEAN, CHOICE, JSON, FILE, IMAGE_DATA_URL }

internal data class ParityFieldSpec(
    val key: String,
    val label: String,
    val target: ParityFieldTarget,
    val kind: ParityFieldKind = ParityFieldKind.TEXT,
    val required: Boolean = false,
    val options: List<String> = emptyList(),
    val defaultValue: String = "",
    val hint: String? = null,
    val sourceKey: String? = null,
)

internal data class ParityOperation(
    val id: String,
    val module: ParityModule,
    val title: String,
    val description: String,
    val method: ParityHttpMethod,
    val path: String,
    val permission: String? = null,
    val fields: List<ParityFieldSpec> = emptyList(),
    val idempotent: Boolean = false,
    val destructive: Boolean = false,
    val fileName: String? = null,
    val mimeType: String? = null,
)

internal data class ParityUiState(
    val visible: Boolean = false,
    val module: ParityModule? = null,
    val operationId: String? = null,
    val form: Map<String, String> = emptyMap(),
    val context: Map<String, String> = emptyMap(),
    val records: List<kotlinx.serialization.json.JsonObject> = emptyList(),
    val selectedRecord: kotlinx.serialization.json.JsonObject? = null,
    val resultText: String? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val fileFieldKey: String? = null,
    val fileUri: String? = null,
    val fileMime: String? = null,
    val fileName: String? = null,
    val externalUrl: String? = null,
)

internal interface FixiRawApi {
    @GET
    suspend fun get(@Url url: String): Response<ResponseBody>

    @POST
    suspend fun post(
        @Url url: String,
        @Header("Idempotency-Key") idempotencyKey: String? = null,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @PUT
    suspend fun put(
        @Url url: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>

    @DELETE
    suspend fun delete(@Url url: String): Response<ResponseBody>

    @Streaming
    @GET
    suspend fun download(@Url url: String): Response<ResponseBody>

    @Multipart
    @POST
    suspend fun upload(
        @Url url: String,
        @Part file: MultipartBody.Part,
    ): Response<ResponseBody>
}
