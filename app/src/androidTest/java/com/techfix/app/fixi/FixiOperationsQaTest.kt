package com.techfix.app.fixi

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.techfix.app.BuildConfig
import com.techfix.app.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.UUID

/** Real UI actions, real Android repositories, and independent API persistence checks. */
@RunWith(AndroidJUnit4::class)
class FixiOperationsQaTest {
    @get:Rule(order = 0) val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule(order = 1) val failureEvidence = object : TestWatcher() {
        override fun starting(description: Description) { scenario = description.methodName }
        override fun succeeded(description: Description) {
            screenshot("v5-${description.methodName}")
        }
        override fun failed(error: Throwable, description: Description) {
            runCatching { screenshot("failure-${description.methodName}") }
        }
    }
    private lateinit var token: String
    private lateinit var account: JSONObject
    private var scenario = ""
    private val vm get() = ViewModelProvider(compose.activity)[FixiViewModel::class.java]
    private val state get() = vm.state.value

    @Before
    fun isolatedAccount() {
        if (BuildConfig.APPLICATION_ID.endsWith(".productionqa")) {
            check(InstrumentationRegistry.getArguments().getString("allowProduction") == "true")
            check(URL(BuildConfig.FIXI4V_API_BASE_URL).host == "api-fixi.serviciosdigitalesmx.online")
        } else {
            check(BuildConfig.APPLICATION_ID.endsWith(".integration"))
            check(URL(BuildConfig.FIXI4V_API_BASE_URL).host in setOf("10.0.2.2", "127.0.0.1", "localhost"))
        }
        compose.waitUntil(60_000) { !state.busy }
        if (state.account != null) {
            compose.runOnUiThread { vm.logout() }
            compose.waitUntil(30_000) { state.account == null && !state.busy }
        }
        val email = "qa-${UUID.randomUUID()}@example.com"
        val password = ByteArray(24).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
        account = request("POST", "auth/signup", obj("email" to email, "password" to password,
            "shopName" to "QA ${UUID.randomUUID().toString().take(8)}", "ownerName" to "QA Operator",
            "country" to "MX", "timeZone" to "America/Mexico_City", "acceptTerms" to true), bearer = null).getJSONObject("data")
        token = account.getString("accessToken")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("login_submit").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Correo").performTextInput(email)
        compose.onNodeWithText("Contraseña").performTextInput(password)
        dismissKeyboard()
        submitLogin()
        compose.waitUntil(60_000) { state.account != null && !state.busy }
        assertNull(state.error)
    }

    @Test
    fun customerAndDeviceEditsPersistCancellationDoesNotAndOwnedRecordsCanBeDeleted() {
        val customer = request("POST", "customers", obj("fullName" to "QA Customer", "phone" to "5551234567")).getJSONObject("data")
        val customerId = customer.getString("id")
        val device = request("POST", "devices", obj("customerId" to customerId, "brand" to "QA Brand", "model" to "QA Device")).getJSONObject("data")
        val deviceId = device.getString("id")
        compose.onNodeWithTag("nav_catalogs").performClick()
        compose.onNodeWithText("Clientes").performClick()
        compose.onNodeWithText("Buscar clientes").performTextInput(customer.getString("fullName"))
        dismissKeyboard()
        compose.onNodeWithText("Buscar", useUnmergedTree = true).performClick()
        compose.waitUntil(30_000) { !state.busy && state.customers.any { it.id == customerId } }
        compose.onNodeWithTag("customers_list").performScrollToNode(hasTestTag("customer_row_$customerId"))
        compose.onNodeWithTag("customer_row_$customerId").performClick()
        compose.waitUntil(30_000) { state.customerSummary?.customer?.id == customerId && !state.busy }
        compose.onNodeWithText("Editar").performClick()
        customerField("Nombre", "QA Discarded")
        customerClick("Cancelar")
        assertEquals("QA Customer", get("customers/$customerId").getJSONObject("data").getString("fullName"))
        compose.onNodeWithText("Editar").performClick()
        customerField("Nombre", "QA Customer Edited")
        customerClick("Guardar cambios")
        compose.waitUntil(30_000) { !state.busy && state.customerSummary?.customer?.fullName == "QA Customer Edited" }
        assertEquals("QA Customer Edited", get("customers/$customerId").getJSONObject("data").getString("fullName"))
        customerClick("Editar equipo")
        customerField("Modelo", "QA Device Edited")
        customerClick("Guardar equipo")
        compose.waitUntil(30_000) { !state.busy && state.editingDevice == null }
        assertEquals("QA Device Edited", get("devices/$deviceId").getJSONObject("data").getString("model"))
        compose.onNodeWithContentDescription("Volver a clientes").performClick()
        operation("devices_delete", mapOf("id" to deviceId))
        assertEquals(404, status("GET", "devices/$deviceId", token))
        operation("customers_delete", mapOf("id" to customerId))
        assertEquals(404, status("GET", "customers/$customerId", token))
    }

    @Test
    fun inventorySupplierAndPurchaseLifecyclePersistsStock() {
        val sku = "QA-${UUID.randomUUID().toString().take(8)}"
        val item = operation("inventory_create", mapOf("sku" to sku, "name" to "QA Part",
            "initialQuantity" to "5", "unitCost" to "40", "salePrice" to "100", "isSellable" to "true")).getJSONObject("data")
        val itemId = item.getString("id")
        operation("inventory_update", mapOf("id" to itemId, "name" to "QA Part Edited", "salePrice" to "100", "isSellable" to "true"))
        assertEquals("QA Part Edited", get("inventory/$itemId").getJSONObject("data").getString("name"))
        val compat = operation("inventory_compat_add", mapOf("id" to itemId, "brand" to "QA Brand", "model" to "QA Model")).getJSONObject("data")
        operation("inventory_compat", mapOf("id" to itemId))
        operation("inventory_compat_delete", mapOf("id" to itemId, "compatibilityId" to compat.getString("id")))
        assertEquals(0, get("inventory/$itemId/compatibility").getJSONArray("data").length())
        val supplier = operation("supplier_create", mapOf("name" to "QA Supplier", "phone" to "5551234567")).getJSONObject("data")
        val supplierId = supplier.getString("id")
        operation("supplier_update", mapOf("id" to supplierId, "name" to "QA Supplier Edited"))
        val suppliers = get("suppliers").getJSONArray("data")
        assertEquals("QA Supplier Edited", suppliers.getJSONObject(0).getString("name"))
        val lines = JSONArray().put(obj("inventoryItemId" to itemId, "quantity" to 2, "unitCost" to 50)).toString()
        val purchase = operation("purchase_create", mapOf("supplierId" to supplierId, "currency" to "MXN", "lines" to lines)).getJSONObject("data")
        val purchaseId = purchase.getString("id")
        operation("purchase_update", mapOf("id" to purchaseId, "supplierId" to supplierId, "currency" to "MXN", "lines" to lines, "notes" to "QA changed"))
        operation("purchase_ordered", mapOf("id" to purchaseId))
        val lineId = get("purchase-orders/$purchaseId").getJSONObject("data").getJSONArray("lines").getJSONObject(0).getString("id")
        operation("purchase_receive", mapOf("id" to purchaseId, "lines" to JSONArray().put(obj("lineId" to lineId, "quantity" to 2)).toString()))
        assertEquals("Received", get("purchase-orders/$purchaseId").getJSONObject("data").getString("status"))
        assertEquals(7, get("inventory/$itemId").getJSONObject("data").getInt("quantityOnHand"))
        val cancelled = operation("purchase_create", mapOf("supplierId" to supplierId, "currency" to "MXN", "lines" to lines)).getJSONObject("data").getString("id")
        operation("purchase_cancel", mapOf("id" to cancelled))
        assertEquals("Cancelled", get("purchase-orders/$cancelled").getJSONObject("data").getString("status"))
    }

    @Test
    fun nativeCashAndPosSaleRefundDocumentAndClosing() {
        val item = fixtureItem()
        nativeModule("Caja")
        fillNative("Fondo inicial", "100")
        fillNative("Moneda (3 letras, por ejemplo MXN)", "MXN")
        clickNative("Abrir caja")
        compose.waitUntil(30_000) { state.cashSession?.status == "Open" && !state.busy }
        assertNull(state.error)
        val sessionId = get("cash/current").getJSONObject("data").getString("id")
        fillNative("Monto · MXN", "20")
        fillNative("Descripción", "QA income")
        clickNative("Registrar movimiento")
        compose.waitUntil(30_000) { !state.busy && state.cashMovementAmount.isEmpty() }
        assertNull(state.error)
        clickNative("Egreso")
        fillNative("Monto · MXN", "10")
        fillNative("Descripción", "QA expense")
        clickNative("Registrar movimiento")
        compose.waitUntil(30_000) { !state.busy && state.cashMovementAmount.isEmpty() }
        assertNull(state.error)
        assertTrue(get("cash/current").getJSONObject("data").getJSONArray("movements").toString().contains("QA expense"))
        nativeModule("Punto de venta")
        compose.waitUntil(30_000) { !state.busy && state.posCatalog.any { it.id == item.getString("id") } }
        clickNative(item.getString("name"))
        compose.waitUntil(5_000) { state.posCart.size == 1 }
        clickNative("Cobrar MXN 100.0")
        compose.waitUntil(30_000) { state.posLastSale != null || state.error != null }
        assertNull(state.error)
        val saleId = requireNotNull(state.posLastSale).id
        val sale = get("sales/$saleId").getJSONObject("data")
        assertEquals(100.0, sale.getDouble("total"), 0.001)
        assertEquals(4, get("inventory/${item.getString("id")}").getJSONObject("data").getInt("quantityOnHand"))
        val document = operation("commercial_issue", mapOf("sourceId" to saleId)).getJSONObject("data")
        assertEquals(100.0, document.getDouble("total"), 0.001)
        download("commercial_pdf", mapOf("id" to document.getString("id")), "%PDF")
        operation("commercial_cancel", mapOf("id" to document.getString("id"), "reason" to "QA cancellation"))
        assertEquals("Cancelled", get("commercial-documents/${document.getString("id")}").getJSONObject("data").getString("status"))
        val refundLines = JSONArray().put(obj("saleLineId" to sale.getJSONArray("lines").getJSONObject(0).getString("id"), "quantity" to 1))
        operation("sales_refund", mapOf("id" to saleId, "lines" to refundLines.toString(), "reason" to "QA refund"))
        assertEquals(5, get("inventory/${item.getString("id")}").getJSONObject("data").getInt("quantityOnHand"))
        download("sales_ticket", mapOf("id" to saleId), "%PDF")
        nativeModule("Caja")
        fillNative("Efectivo contado · MXN", "110")
        clickNative("Cerrar caja")
        compose.waitUntil(30_000) { state.cashSession?.status == "Closed" && !state.busy }
        assertNull(state.error)
        assertTrue(get("cash/current").isNull("data"))
        assertEquals(0.0, get("cash/sessions/$sessionId").getJSONObject("data").getDouble("difference"), 0.001)
        operation("cash_session", mapOf("id" to sessionId))
        download("cash_report", mapOf("id" to sessionId), "%PDF")
    }

    @Test
    fun usersBranchesSettingsAndTemplatesPersistAndCancelSafely() {
        val branch = operation("branches_create", mapOf("name" to "QA Branch")).getJSONObject("data")
        val branchId = branch.getString("id")
        operation("branches_active", mapOf("id" to branchId, "value" to "false"))
        operation("branches_active", mapOf("id" to branchId, "value" to "true"))
        val email = "tech-${UUID.randomUUID()}@example.com"
        val invited = operation("users_invite", mapOf("email" to email, "displayName" to "QA Technician")).getJSONObject("data")
        val userId = invited.getJSONObject("user").getString("id")
        operation("users_update", mapOf("id" to userId, "displayName" to "QA Edited", "role" to "Tech", "isActive" to "true"))
        operation("users_grant_shop", mapOf("id" to userId, "shopId" to branchId))
        operation("users_revoke_shop", mapOf("id" to userId, "shopId" to branchId))
        val users = get("users").getJSONArray("data")
        val savedUser = (0 until users.length()).map(users::getJSONObject).single { it.getString("id") == userId }
        assertEquals("QA Edited", savedUser.getString("displayName"))
        assertFalse(savedUser.getJSONArray("shops").toString().contains(branchId))
        val template = operation("templates_create", mapOf("key" to "QA_${UUID.randomUUID().toString().take(8)}", "title" to "QA Template", "body" to "QA message {customerName}")).getJSONObject("data")
        val templateId = template.getString("id")
        operation("templates_update", mapOf("id" to templateId, "title" to "QA Edited", "body" to "QA persisted"))
        // Cancel the confirmation through the UI, then independently verify nothing was deleted.
        openOperation("templates_delete", mapOf("id" to templateId))
        clickTag("parity_form", "parity_execute")
        compose.onNodeWithText("Cancelar", useUnmergedTree = true).performClick()
        assertTrue(get("templates?includeInactive=true").getJSONArray("data").toString().contains(templateId))
        operation("templates_delete", mapOf("id" to templateId))
        operation("settings_update", mapOf("name" to "QA Workshop Edited", "country" to "MX", "email" to "qa@example.com"))
        assertEquals("QA Workshop Edited", get("settings").getJSONObject("data").getString("name"))
    }

    @Test
    fun everyParameterlessReadAndSpreadsheetExportUsesTheRealUi() {
        // This is read coverage, not proof of write/CRUD coverage for these operations.
        val reads = ParityCatalog.operations.filter { operation ->
            operation.method == ParityHttpMethod.GET && operation.module != ParityModule.Fiscal &&
                operation.fields.none { it.required } && ParityCatalog.allowed(operation, requireNotNull(state.account).permissions)
        }
        assertTrue(reads.isNotEmpty())
        reads.forEach { operation(it.id) }
        download("report_export", mapOf("report" to "revenue"), "PK")
        download("inventory_export", emptyMap(), "PK")
        download("customers_export", emptyMap(), "PK")
    }

    @Test
    fun quotePaymentQualityDeliveryAndWarrantyDocuments() {
        val customer = request("POST", "customers", obj("fullName" to "QA Repair Customer", "phone" to "5551234567")).getJSONObject("data")
        val device = request("POST", "devices", obj("customerId" to customer.getString("id"), "brand" to "QA Brand", "model" to "QA Model")).getJSONObject("data")
        val order = request("POST", "orders", obj("customerId" to customer.getString("id"), "deviceId" to device.getString("id"),
            "issueDescription" to "QA battery failure", "warrantyDays" to 30)).getJSONObject("data")
        val id = order.getString("id")
        request("POST", "cash/open", obj("openingCash" to 0, "currency" to "MXN"))
        compose.onNodeWithTag("nav_orders").performClick()
        compose.waitUntil(30_000) { !state.busy && state.orders.any { it.id == id } }
        compose.onNodeWithText(order.getString("code")).performClick()
        compose.waitUntil(30_000) { state.selectedOrder?.id == id && !state.loadingDetail }
        orderClick("Diagnosing")
        compose.waitUntil(30_000) { state.selectedOrder?.status == "Diagnosing" && !state.busy }
        compose.onNodeWithTag("order_tab_2").performScrollTo().performClick()
        orderClick("Nueva cotización")
        orderField("Concepto", "QA repair labor")
        orderField("Precio (MXN)", "100")
        orderClick("Guardar cotización")
        compose.waitUntil(30_000) { state.orderQuotes.isNotEmpty() || state.error != null }
        assertNull(state.error)
        val quoteId = state.orderQuotes.single().id
        orderClick("Aprobada")
        compose.onNodeWithText("Confirmar", useUnmergedTree = true).performClick()
        compose.waitUntil(30_000) { state.orderQuotes.any { it.status == "Approved" } || state.error != null }
        assertNull(state.error)
        assertEquals("Approved", get("orders/$id/quotes/$quoteId").getJSONObject("data").getString("status"))
        compose.onNodeWithTag("order_tab_0").performScrollTo().performClick()
        orderClick("InProgress")
        compose.waitUntil(30_000) { state.selectedOrder?.status == "InProgress" && !state.busy }
        compose.onNodeWithTag("order_tab_1").performScrollTo().performClick()
        listOf("Enciende", "Pantalla", "Táctil", "Cámaras", "Audio", "Micrófono", "Botones", "Carga", "Conectividad", "Biometría")
            .forEach { label ->
                clickTag("order_detail_list", "qa_${label}_Sí")
                assertTrue("QA checklist choice '$label' was not applied in the ViewModel", qaValue(label) == true)
            }
        assertTrue("Not all QA checks were selected", listOf("Enciende", "Pantalla", "Táctil", "Cámaras", "Audio", "Micrófono", "Botones", "Carga", "Conectividad", "Biometría").all { qaValue(it) == true })
        val qaDraft = state.qaChecklist
        orderClick("Aprobar QA")
        compose.onNodeWithText("Confirmar", useUnmergedTree = true).performClick()
        compose.waitUntil(30_000) { !state.busy && (state.qaChecklist !== qaDraft || state.error != null) }
        assertNull(state.error)
        assertTrue(get("orders/$id/qa").getJSONObject("data").getBoolean("passed"))
        compose.onNodeWithTag("order_tab_0").performScrollTo().performClick()
        orderClick("Ready")
        compose.waitUntil(30_000) { state.selectedOrder?.status == "Ready" && !state.busy }
        compose.onNodeWithTag("order_tab_2").performScrollTo().performClick()
        orderClick("Registrar pago")
        orderField("Monto en MXN", "100")
        clickTag("order_detail_list", "order_payment_confirm")
        compose.waitUntil(5_000) {
            runCatching { compose.onNodeWithText("Confirmar", useUnmergedTree = true).assertExists(); true }.getOrDefault(false)
        }
        compose.onNodeWithText("Confirmar", useUnmergedTree = true).performClick()
        compose.waitUntil(30_000) { !state.busy && (state.orderPayments.isNotEmpty() || state.error != null) }
        assertNull(state.error)
        assertEquals(0.0, get("orders/$id").getJSONObject("data").getDouble("balanceDue"), 0.001)
        compose.onNodeWithTag("order_tab_0").performScrollTo().performClick()
        orderClick("Delivered")
        compose.waitUntil(30_000) { state.selectedOrder?.status == "Delivered" && !state.busy }
        assertTrue(get("orders/$id").getJSONObject("data").getBoolean("underWarranty"))
        assertEquals(4, get("orders/$id/history").getJSONArray("data").length())
        download("order_doc_intake", mapOf("id" to id), "%PDF")
        download("order_doc_label", mapOf("id" to id), "%PDF")
        download("order_doc_warranty", mapOf("id" to id), "%PDF")
        download("order_doc_quote", mapOf("id" to id, "quoteId" to quoteId), "%PDF")
    }

    @Test
    fun transfersMoveStockBetweenAuthorizedBranchesAndCancellationRestoresIt() {
        val item = fixtureItem()
        val itemId = item.getString("id")
        val branchName = "QA Destination"
        val branch = operation("branches_create", mapOf("name" to branchName)).getJSONObject("data")
        val branchId = branch.getString("id")
        val line = JSONArray().put(obj("inventoryItemId" to itemId, "quantity" to 2)).toString()
        val cancelled = operation("transfer_create", mapOf("toShopId" to branchId, "lines" to line)).getJSONObject("data").getString("id")
        operation("transfer_cancel", mapOf("id" to cancelled))
        assertEquals(5, get("inventory/$itemId").getJSONObject("data").getInt("quantityOnHand"))
        val transfer = operation("transfer_create", mapOf("toShopId" to branchId, "lines" to line)).getJSONObject("data")
        assertEquals(3, get("inventory/$itemId").getJSONObject("data").getInt("quantityOnHand"))
        more()
        compose.onNodeWithTag("nav_home").performClick()
        compose.waitUntil(30_000) { !state.busy && state.account?.shops?.any { it.shopId == branchId } == true }
        compose.onNodeWithTag("branch_picker").performClick()
        compose.onNodeWithText(branchName).performClick()
        compose.waitUntil(30_000) { !state.busy && state.account?.user?.shopId == branchId }
        token = requireNotNull(state.account).accessToken
        operation("transfer_receive", mapOf("id" to transfer.getString("id")))
        val stock = get("inventory").getJSONArray("data")
        assertEquals(2, stock.getJSONObject(0).getInt("quantityOnHand"))
        assertEquals(item.getString("sku"), stock.getJSONObject(0).getString("sku"))
        assertEquals(404, status("GET", "inventory/$itemId", token))
    }

    @Test
    fun lightAndDarkAppearanceRemainReadableAndNavigationAccessible() {
        listOf("Claro" to "LIGHT", "Oscuro" to "DARK").forEach { (label, mode) ->
            compose.onNodeWithTag("nav_more").performClick()
            compose.onNodeWithTag("menu_settings").performClick()
            compose.onNodeWithTag("settings_content").performScrollToNode(hasText(label))
            compose.onNodeWithText(label).performClick()
            compose.waitUntil(5_000) {
                compose.activity.getSharedPreferences("fixi_appearance", Context.MODE_PRIVATE).getString("mode", null) == mode
            }
            compose.onNodeWithTag("nav_home").performClick()
            compose.waitUntil(30_000) { !state.busy }
            compose.onNodeWithTag("nav_home").assertIsDisplayed()
            compose.onNodeWithText("Hola, QA").assertIsDisplayed()
            val density = compose.activity.resources.displayMetrics.density
            listOf("nav_home", "nav_orders", "nav_catalogs", "nav_notifications", "nav_more").forEach { tag ->
                val bounds = compose.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue("Touch target $tag is too small", bounds.width >= 48 * density && bounds.height >= 48 * density)
            }
            screenshot("appearance-$mode")
        }
    }

    @Test
    fun requiredFieldsAndCrossTenantAccessAreRejected() {
        openOperation("supplier_create", emptyMap())
        clickTag("parity_form", "parity_execute")
        compose.waitUntil(10_000) { !state.parity.busy && state.parity.error != null }
        assertEquals(0, get("suppliers").getJSONArray("data").length())
        val item = fixtureItem()
        val otherPassword = UUID.randomUUID().toString() + "Aa1"
        val other = request("POST", "auth/signup", obj("email" to "other-${UUID.randomUUID()}@example.com",
            "password" to otherPassword, "shopName" to "Other QA", "ownerName" to "Other QA",
            "country" to "MX", "timeZone" to "America/Mexico_City", "acceptTerms" to true), bearer = null).getJSONObject("data")
        assertEquals(404, status("GET", "inventory/${item.getString("id")}", other.getString("accessToken")))
        // Invitation is accepted only against this ephemeral API; no external email is sent.
        // Exact roles and permissions from RepairShop.Application.Security.Permissions.
        val roles = mapOf("Tech" to setOf("orders.manage", "orders.work"),
            "Reception" to setOf("orders.manage", "orders.work", "sales"), "Cashier" to setOf("sales"))
        roles.forEach { (role, permissions) ->
            val invited = request("POST", "users", obj("email" to "role-${UUID.randomUUID()}@example.com", "displayName" to "QA $role", "role" to role)).getJSONObject("data")
            val inviteToken = android.net.Uri.parse(invited.getString("url")).getQueryParameter("token")!!
            val accepted = request("POST", "auth/accept-invitation", obj("token" to inviteToken, "password" to otherPassword), bearer = null).getJSONObject("data")
            val actual = accepted.getJSONArray("permissions")
            assertEquals(permissions, (0 until actual.length()).map(actual::getString).toSet())
            val roleToken = accepted.getString("accessToken")
            assertEquals(403, status("GET", "suppliers", roleToken))
            assertEquals(403, status("GET", "reports/revenue", roleToken))
            assertEquals(403, status("GET", "users", roleToken))
            assertEquals(if ("sales" in permissions) 200 else 403, status("GET", "sales", roleToken))
        }
    }

    private fun fixtureItem(): JSONObject = request("POST", "inventory", obj("sku" to "QA-${UUID.randomUUID().toString().take(8)}",
        "name" to "QA POS Item", "initialQuantity" to 5, "unitCost" to 40, "unitCostCurrency" to "MXN",
        "isSellable" to true, "salePrice" to 100, "salePriceCurrency" to "MXN")).getJSONObject("data")

    private fun operation(id: String, fields: Map<String, String> = emptyMap()): JSONObject {
        openOperation(id, fields)
        clickTag("parity_form", "parity_execute")
        if (requireNotNull(ParityCatalog.byId(id)).destructive) compose.onNodeWithText("Confirmar", useUnmergedTree = true).performClick()
        compose.waitUntil(45_000) { !state.parity.busy && (state.parity.message != null || state.parity.error != null) }
        assertNull("Operation $id: ${state.parity.error}", state.parity.error)
        assertNotNull(state.parity.message)
        record(id)
        val text = state.parity.resultText
        return if (text?.trim()?.startsWith("{") == true) JSONObject(text) else JSONObject()
    }

    private fun download(id: String, fields: Map<String, String>, magic: String) {
        operation(id, fields)
        val uri = requireNotNull(state.parity.fileUri)
        val header = compose.activity.contentResolver.openInputStream(android.net.Uri.parse(uri))!!.use { input ->
            val bytes = ByteArray(magic.length); assertEquals(bytes.size, input.read(bytes)); String(bytes, Charsets.US_ASCII)
        }
        assertEquals(magic, header)
    }

    private fun openOperation(id: String, fields: Map<String, String>) {
        val operation = requireNotNull(ParityCatalog.byId(id))
        if (!state.parity.visible) {
            more()
            clickTag("more_content", "open_advanced_hub")
        }
        if (state.parity.operationId != null) compose.onNodeWithContentDescription("Volver").performClick()
        if (state.parity.module != null && state.parity.module != operation.module) compose.onNodeWithContentDescription("Volver").performClick()
        if (state.parity.module == null) clickTag("parity_modules", "module_${operation.module.name}")
        clickTag("parity_operations", "operation_$id")
        fields.forEach { (key, value) ->
            val field = operation.fields.single { it.key == key }
            val tag = if (field.kind == ParityFieldKind.CHOICE) "field_${key}_$value" else "field_$key"
            compose.onNodeWithTag("parity_form").performScrollToNode(hasTestTag(tag))
            val node = compose.onNodeWithTag(tag)
            when (field.kind) {
                ParityFieldKind.BOOLEAN -> if (state.parity.form[key] != value) node.performClick()
                ParityFieldKind.CHOICE -> node.performClick()
                else -> node.performTextReplacement(value)
            }
            compose.waitUntil(5_000) { state.parity.form[key] == value }
        }
        dismissKeyboard()
    }

    private fun more() {
        if (state.selectedOrder != null) compose.onNodeWithContentDescription("Volver").performClick()
        if (state.parity.visible) {
            while (state.parity.visible) compose.onNodeWithContentDescription("Volver").performClick()
        }
        compose.onNodeWithTag("nav_more").performClick()
        compose.onNodeWithTag("menu_advanced").performClick()
    }

    private fun nativeModule(title: String) {
        more()
        clickNative(title)
        compose.waitUntil(30_000) { !state.busy }
        assertNull(state.error)
    }

    private fun fillNative(label: String, value: String) {
        compose.onNodeWithTag("more_content").performScrollToNode(hasText(label))
        compose.onNodeWithText(label).performTextReplacement(value)
        dismissKeyboard()
    }

    private fun orderField(label: String, value: String) {
        compose.onNodeWithTag("order_detail_list").performScrollToNode(hasText(label))
        compose.onNodeWithText(label).performTextReplacement(value)
        dismissKeyboard()
    }

    private fun customerField(label: String, value: String) {
        compose.onNodeWithTag("customer_detail").performScrollToNode(hasText(label))
        compose.onNodeWithText(label).performTextReplacement(value)
        dismissKeyboard()
    }

    private fun customerClick(text: String) {
        val matcher = hasText(text) and hasClickAction()
        compose.onNodeWithTag("customer_detail").performScrollToNode(matcher)
        compose.onNode(matcher).performClick()
    }

    private fun orderClick(text: String) {
        dismissKeyboard()
        val matcher = hasText(text) and hasClickAction()
        compose.onNodeWithTag("order_detail_list").performScrollToNode(matcher)
        compose.onNode(matcher).performClick()
    }

    private fun clickNative(text: String) {
        dismissKeyboard()
        val matcher = hasText(text) and hasClickAction()
        compose.onNodeWithTag("more_content").performScrollToNode(matcher)
        compose.onNode(matcher).performClick()
    }

    private fun clickTag(list: String, tag: String) {
        val listNode = compose.onNodeWithTag(list)
        listNode.performScrollToNode(hasTestTag(tag))
        for (attempt in 0 until 8) {
            val target = compose.onNodeWithTag(tag)
            val displayed = runCatching { target.assertIsDisplayed(); true }.getOrDefault(false)
            if (displayed) break
            listNode.performTouchInput { swipeUp() }
            compose.waitForIdle()
        }
        compose.onNodeWithTag(tag).assertIsDisplayed().assertIsEnabled().performClick()
        compose.waitForIdle()
    }

    private fun submitLogin() {
        fun tapSubmit() = compose.onNodeWithTag("login_submit").performScrollTo().performClick()
        tapSubmit()
        val stateChanged = runCatching {
            compose.waitUntil(5_000) { state.busy || state.account != null || state.error != null }
            true
        }.getOrDefault(false)
        if (!stateChanged) {
            tapSubmit()
            compose.waitUntil(10_000) { state.busy || state.account != null || state.error != null }
        }
    }

    private fun dismissKeyboard() {
        compose.runOnUiThread {
            compose.activity.currentFocus?.clearFocus()
            (compose.activity.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(compose.activity.window.decorView.windowToken, 0)
        }
        compose.waitUntil(10_000) { compose.activity.window.decorView.rootWindowInsets?.isVisible(android.view.WindowInsets.Type.ime()) == false }
        compose.waitForIdle()
    }

    private fun qaValue(label: String): Boolean? = when (label) {
        "Enciende" -> state.qaChecklist.powersOn
        "Pantalla" -> state.qaChecklist.screenOk
        "Táctil" -> state.qaChecklist.touchOk
        "Cámaras" -> state.qaChecklist.camerasOk
        "Audio" -> state.qaChecklist.audioOk
        "Micrófono" -> state.qaChecklist.microphoneOk
        "Botones" -> state.qaChecklist.buttonsOk
        "Carga" -> state.qaChecklist.chargingOk
        "Conectividad" -> state.qaChecklist.connectivityOk
        "Biometría" -> state.qaChecklist.biometricsOk
        else -> error("Unknown QA checklist field")
    }

    private fun obj(vararg fields: Pair<String, Any>): JSONObject = JSONObject().apply { fields.forEach { put(it.first, it.second) } }
    private fun get(path: String) = request("GET", path)
    private fun status(method: String, path: String, bearer: String): Int {
        val connection = URL(BuildConfig.FIXI4V_API_BASE_URL + path).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method; connection.connectTimeout = 15_000; connection.readTimeout = 30_000
            connection.setRequestProperty("Authorization", "Bearer $bearer")
            connection.responseCode
        } finally { connection.disconnect() }
    }
    private fun request(method: String, path: String, body: JSONObject? = null, bearer: String? = if (::token.isInitialized) token else null): JSONObject {
        val connection = URL(BuildConfig.FIXI4V_API_BASE_URL + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method; connection.connectTimeout = 15_000; connection.readTimeout = 30_000
            if (bearer != null) connection.setRequestProperty("Authorization", "Bearer $bearer")
            if (body != null) {
                connection.setRequestProperty("Content-Type", "application/json"); connection.doOutput = true
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            assertTrue("Fixture $method ${path.substringBefore('?')} HTTP $code", code in 200..299)
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally { connection.disconnect() }
    }

    private fun record(id: String) {
        // Names only: no payloads, account details, tokens or personal information.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        check(id.all { it.isLetterOrDigit() || it == '_' })
        check(scenario.all { it.isLetterOrDigit() || it == '_' })
        val row = obj("operation" to id, "scenario" to scenario, "result" to "passed").toString()
        listOf("mkdir -p /sdcard/Download/fixi-ui-evidence", "echo '$row' >> /sdcard/Download/fixi-ui-evidence/qa-operations.jsonl").forEach { command ->
            android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { it.readBytes() }
        }
    }

    private fun screenshot(name: String) {
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        listOf("mkdir -p /sdcard/Download/fixi-ui-evidence", "screencap -p /sdcard/Download/fixi-ui-evidence/$name.png").forEach { command ->
            android.os.ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command)).use { it.readBytes() }
        }
    }
}
