package com.techfix.app.fixi

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.semantics.SemanticsActions
import android.view.inputmethod.InputMethodManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import androidx.lifecycle.ViewModelProvider
import com.techfix.app.BuildConfig
import com.techfix.app.MainActivity
import android.graphics.Bitmap
import android.util.Log
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.UUID

/** Exercises the shipped Compose screens against a temporary real RepairShop + PostgreSQL. */
@RunWith(AndroidJUnit4::class)
class FixiApiWorkflowTest {
    @get:Rule(order = 0) val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule(order = 1) val failureEvidence = object : TestWatcher() {
        override fun failed(error: Throwable, description: Description) {
            runCatching {
                val state = ViewModelProvider(compose.activity)[FixiViewModel::class.java].state.value
                Log.e("FixiQaFailure", "step=${state.receptionStep} busy=${state.busy} receiving=${state.receivingOrder} hasError=${state.error != null}")
                captureEvidence("failure-before-activity-close")
            }
        }
    }

    @Test
    fun signupLoginCustomerReceptionPersistenceAndShopIsolation() {
        if (BuildConfig.APPLICATION_ID.endsWith(".productionqa")) {
            check(androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("allowProduction") == "true")
        }
        val initialModel = ViewModelProvider(compose.activity)[FixiViewModel::class.java]
        compose.waitUntil(60_000) { !initialModel.state.value.busy }
        if (initialModel.state.value.account != null) {
            compose.runOnUiThread { initialModel.logout() }
            compose.waitUntil(30_000) { initialModel.state.value.account == null && !initialModel.state.value.busy }
        }
        val account = createTemporaryAccount()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("Iniciar sesión").fetchSemanticsNodes().isNotEmpty()
        }
        captureEvidence("00-v5-login")
        compose.onNodeWithText("Correo").performTextInput(account.email)
        compose.onNodeWithText("Contraseña").performTextInput(account.password)
        compose.onNodeWithText("Iniciar sesión").performScrollTo().performClick()
        compose.waitUntil(60_000) {
            compose.onAllNodesWithText("Órdenes abiertas", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        val viewModel = ViewModelProvider(compose.activity)[FixiViewModel::class.java]
        captureEvidence("01-inicio")

        compose.onNodeWithTag("nav_notifications").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.notificationsLoaded || viewModel.state.value.error != null }
        assertTrue("Notifications screen must load real RepairShop outbox data", viewModel.state.value.error == null)
        compose.onNodeWithTag("nav_more").performClick()
        compose.onNodeWithTag("menu_settings").performClick()
        compose.waitUntil(30_000) { !viewModel.state.value.busy && viewModel.state.value.shopSettings != null }
        assertEquals(account.shopName, viewModel.state.value.shopSettings?.name)
        compose.onNodeWithTag("nav_orders").performClick()
        compose.onNodeWithContentDescription("Recibir equipo").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receivingOrder || viewModel.state.value.error != null }
        assertTrue("Reception must open after loading its real customers: ${viewModel.state.value.error}", viewModel.state.value.receivingOrder)
        scrollToNode("reception_form_list", hasText("Registrar nuevo cliente")).performClick()
        val customerName = "QA ${UUID.randomUUID().toString().take(8)}"
        scrollToNode("reception_form_list", hasText("Nombre completo")).performTextInput(customerName)
        val phone = "555${UUID.randomUUID().toString().filter(Char::isDigit).take(7)}"
        scrollToNode("reception_form_list", hasText("Teléfono (mínimo 6 caracteres)")).performTextInput(phone)
        scrollToNode("reception_form_list", hasText("Guardar cliente")).performClick()
        compose.waitUntil(30_000) { viewModel.state.value.customers.any { it.fullName == customerName } }
        val persistedCustomers = request("GET", "customers?take=50", account.accessToken).getJSONArray("data")
        val createdCustomer = (0 until persistedCustomers.length()).map(persistedCustomers::getJSONObject)
            .firstOrNull { it.optString("fullName") == customerName }
        assertTrue("Customer created from Android must persist through the real API", createdCustomer != null)
        val customerId = createdCustomer!!.getString("id")

        compose.waitUntil(5_000) { viewModel.state.value.receiveCustomerId == customerId }
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasTestTag("reception_next"))
        compose.onNodeWithTag("reception_next").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receptionStep == 1 && !viewModel.state.value.busy }
        scrollToNode("reception_form_list", hasText("Marca")).performTextInput("Pixel")
        val model = "QA-${UUID.randomUUID().toString().take(6)}"
        scrollToNode("reception_form_list", hasText("Modelo")).performTextInput(model)
        val issue = "Prueba Android ${UUID.randomUUID().toString().take(8)}"
        scrollToNode("reception_form_list", hasText("Falla reportada (mínimo 5 caracteres)")).performTextInput(issue)
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasText("Sí"))
        compose.onNodeWithText("Sí").performClick()
        val receptionDraft = viewModel.state.value
        assertEquals(customerId, receptionDraft.receiveCustomerId)
        assertEquals("Pixel", receptionDraft.receiveBrand)
        assertEquals(model, receptionDraft.receiveModel)
        assertEquals(issue, receptionDraft.receiveIssue)
        assertEquals(true, receptionDraft.receivePowersOn)
        // Regression: back/forward must preserve the customer, device and failure description.
        dismissKeyboard()
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasTestTag("reception_next"))
        compose.onNodeWithTag("reception_next").assertIsEnabled().performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receptionStep == 2 && !viewModel.state.value.busy }
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasText("Atrás"))
        compose.onNodeWithText("Atrás").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receptionStep == 1 && !viewModel.state.value.busy }
        assertEquals(model, viewModel.state.value.receiveModel)
        assertEquals(customerId, viewModel.state.value.receiveCustomerId)
        dismissKeyboard()
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasTestTag("reception_next"))
        compose.onNodeWithTag("reception_next").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receptionStep == 2 && !viewModel.state.value.busy }
        val submitButton = scrollToNode("reception_form_list", hasTestTag("receive_order_submit")).assertIsEnabled()
        captureEvidence("02-confirmar-recepcion")
        val hasClickAction = submitButton.fetchSemanticsNode().config.contains(SemanticsActions.OnClick)
        assertTrue("Reception CTA must expose its click action", hasClickAction)
        val ctaNode = submitButton.fetchSemanticsNode()
        Log.i("FixiApiWorkflowTest", "reception-cta bounds=${ctaNode.boundsInRoot} window=${ctaNode.boundsInWindow} config=${ctaNode.config}")
        submitButton.printToLog("FixiReceptionCta")
        Log.i("FixiApiWorkflowTest", "reception-cta clickAction=$hasClickAction")
        compose.activity.runOnUiThread {
            compose.activity.currentFocus?.clearFocus()
            val inputMethod = compose.activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethod.hideSoftInputFromWindow(compose.activity.window.decorView.windowToken, 0)
        }
        compose.waitUntil(10_000) {
            compose.activity.window.decorView.rootWindowInsets?.isVisible(android.view.WindowInsets.Type.ime()) == false
        }
        compose.waitForIdle()
        val visibleSubmit = scrollToNode("reception_form_list", hasTestTag("receive_order_submit"))
        val visibleCta = visibleSubmit.fetchSemanticsNode()
        Log.i("FixiApiWorkflowTest", "reception-cta-after-ime bounds=${visibleCta.boundsInRoot} window=${visibleCta.boundsInWindow}")
        visibleSubmit.performClick()
        Log.i("FixiApiWorkflowTest", "reception-cta semantics action dispatched stateBusy=${viewModel.state.value.busy}")
        compose.waitUntil(60_000) {
            val current = viewModel.state.value
            current.selectedOrder != null || (!current.busy && current.error != null)
        }
        val receptionResult = viewModel.state.value
        assertTrue("Android reception failed before displaying a created order: ${receptionResult.error}", receptionResult.selectedOrder != null)
        captureEvidence("03-orden-creada")

        val orders = request("GET", "orders?take=50", account.accessToken).getJSONArray("data")
        val created = (0 until orders.length()).map(orders::getJSONObject).firstOrNull { it.optString("issueDescription") == issue }
        assertTrue("Order created from Android must be persisted by the real API", created != null)
        assertEquals(customerName, created!!.getString("customerName"))
        assertEquals(account.shopId, created.getString("shopId"))
        val orderId = created.getString("id")
        val devices = request("GET", "devices?customerId=$customerId", account.accessToken).getJSONArray("data")
        val createdDevice = (0 until devices.length()).map(devices::getJSONObject).firstOrNull { it.optString("model") == model }
        assertTrue("Device submitted from Android must be persisted by the real API", createdDevice != null)
        assertEquals(customerId, createdDevice!!.getString("customerId"))
        assertEquals(account.shopId, createdDevice.getString("shopId"))
        val recoveredOrder = request("GET", "orders/$orderId", account.accessToken).getJSONObject("data")
        assertEquals(orderId, recoveredOrder.getString("id"))
        assertEquals(customerName, recoveredOrder.getString("customerName"))
        val orderCode = receptionResult.selectedOrder!!.code
        val checklist = request("GET", "orders/$orderId/checklist", account.accessToken).getJSONObject("data")
        assertTrue("Reception checklist value must persist on the same order", checklist.getBoolean("powersOn"))

        compose.onNodeWithTag("order_tab_1").performScrollTo().performClick()
        val note = "Android QA ${UUID.randomUUID().toString().take(8)}"
        compose.onNodeWithTag("order_detail_list").performScrollToNode(hasText("Agregar nota interna"))
        compose.onNodeWithText("Agregar nota interna").performTextInput(note)
        compose.onNodeWithTag("order_detail_list").performScrollToNode(hasText("Guardar nota"))
        compose.onNodeWithText("Guardar nota").performClick()
        compose.waitUntil(30_000) {
            val state = viewModel.state.value
            state.orderNotes.any { it.body == note } || state.error != null
        }
        assertTrue("Internal note must return in Android state after the real API write: ${viewModel.state.value.error}", viewModel.state.value.orderNotes.any { it.body == note })
        val notes = request("GET", "orders/$orderId/notes", account.accessToken).getJSONArray("data")
        assertTrue("Internal note must persist through the actual API", (0 until notes.length()).any { notes.getJSONObject(it).optString("body") == note })

        val client = FixiClient(compose.activity.applicationContext, BuildConfig.FIXI4V_API_BASE_URL)
        client.session.accessToken = account.accessToken
        val imageBytes = ByteArrayOutputStream().use { output ->
            Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { compress(Bitmap.CompressFormat.PNG, 100, output); recycle() }
            output.toByteArray()
        }
        val photoName = "android-qa-${UUID.randomUUID().toString().take(8)}.png"
        val photo = MultipartBody.Part.createFormData("file", photoName, imageBytes.toRequestBody("image/png".toMediaType()))
        val uploaded = runBlocking { client.api.uploadOrderEvidence(orderId, photo) }
        assertTrue("Android multipart evidence upload must succeed against RepairShop", uploaded.isSuccessful)
        val evidence = runBlocking { client.api.orderEvidence(orderId) }
        assertTrue(evidence.isSuccessful)
        assertTrue(evidence.body()?.data.orEmpty().any { it.fileName == photoName })

        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithTag("nav_orders").performClick()
        compose.waitUntil(30_000) { compose.onAllNodesWithText(orderCode).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(orderCode).performClick()
        compose.waitUntil(30_000) { viewModel.state.value.selectedOrder?.id == orderId && !viewModel.state.value.loadingDetail }
        compose.onNodeWithTag("order_tab_3").performScrollTo().performClick()
        compose.waitUntil(30_000) { compose.onAllNodes(androidx.compose.ui.test.hasTestTag("evidence_preview")).fetchSemanticsNodes().isNotEmpty() }
        scrollToNode("order_detail_list", hasText("Ver foto")).performClick()
        captureEvidence("04-foto-autenticada")
        compose.onNodeWithText("Cerrar foto").performClick()
        compose.onNodeWithTag("order_tab_0").performScrollTo().performClick()
        compose.onNodeWithTag("order_tab_0").assertIsSelected()
        // LazyColumn does not compose the assignment card until it is scrolled into view.
        compose.onNodeWithTag("order_detail_list").performScrollToNode(hasTestTag("order_technician_picker"))
        compose.onNodeWithTag("order_technician_picker").performClick()
        compose.waitUntil(30_000) { compose.onAllNodesWithText("Android Integration · Admin").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Android Integration · Admin").performClick()
        compose.onNodeWithText("Guardar asignación").performClick()
        compose.waitUntil(30_000) {
            viewModel.state.value.selectedOrder?.assignedTechnicianId == account.userId && !viewModel.state.value.busy
        }
        val assigned = request("GET", "orders/$orderId", account.accessToken).getJSONObject("data")
        assertEquals(account.userId, assigned.getString("assignedTechnicianId"))

        // A second reception reuses the actual device; it must not POST another device.
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithTag("nav_orders").performClick()
        compose.onNodeWithContentDescription("Recibir equipo").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receivingOrder || viewModel.state.value.error != null }
        assertTrue("Second reception must open: ${viewModel.state.value.error}", viewModel.state.value.receivingOrder)
        scrollToNode("reception_form_list", hasText(customerName)).performClick()
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasTestTag("reception_next"))
        compose.onNodeWithTag("reception_next").performClick()
        compose.waitUntil(30_000) { !viewModel.state.value.busy && viewModel.state.value.receptionDevices.any { it.id == createdDevice.getString("id") } }
        scrollToNode("reception_form_list", hasTestTag("reception_device_${createdDevice.getString("id")}")).performClick()
        val secondIssue = "Segunda recepción ${UUID.randomUUID().toString().take(8)}"
        scrollToNode("reception_form_list", hasText("Falla reportada (mínimo 5 caracteres)")).performTextInput(secondIssue)
        compose.onNodeWithTag("reception_form_list").performScrollToNode(hasTestTag("reception_next"))
        compose.onNodeWithTag("reception_next").performClick()
        compose.waitUntil(30_000) { viewModel.state.value.receptionStep == 2 && !viewModel.state.value.busy }
        scrollToNode("reception_form_list", hasTestTag("receive_order_submit")).performClick()
        compose.waitUntil(60_000) { viewModel.state.value.selectedOrder != null || (!viewModel.state.value.busy && viewModel.state.value.error != null) }
        assertEquals(secondIssue, viewModel.state.value.selectedOrder?.issueDescription)
        val devicesAfterReuse = request("GET", "devices?customerId=$customerId", account.accessToken).getJSONArray("data")
        assertEquals("Reusing a device must not create a duplicate", devices.length(), devicesAfterReuse.length())
        val secondOrderId = requireNotNull(viewModel.state.value.selectedOrder).id
        assertEquals(secondIssue, request("GET", "orders/$secondOrderId", account.accessToken).getJSONObject("data").getString("issueDescription"))

        val branchName = "QA ${UUID.randomUUID().toString().take(8)}"
        request("POST", "settings/branches", account.accessToken, JSONObject().put("name", branchName).put("copyTemplates", true))
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithTag("nav_home").performClick()
        compose.onNodeWithContentDescription("Actualizar").performClick()
        compose.waitUntil(30_000) {
            viewModel.state.value.account?.shops?.any { it.shopName == branchName } == true
        }
        compose.waitUntil(30_000) { compose.onAllNodesWithText(account.shopName).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("branch_picker").performClick()
        compose.onNodeWithText(branchName).performClick()
        compose.waitUntil(60_000) {
            viewModel.state.value.account?.user?.shopName == branchName &&
                !viewModel.state.value.busy && viewModel.state.value.orders.isEmpty()
        }
        compose.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_empty_orders"))
        compose.onNodeWithTag("dashboard_empty_orders").assertIsDisplayed()
        compose.onAllNodesWithText(issue).assertCountEquals(0)

        // A fresh Activity/ViewModel must restore through the encrypted rotating refresh cookie.
        val relaunched = ActivityScenario.launch(MainActivity::class.java)
        var restoredEmail: String? = null
        val restoreDeadline = System.currentTimeMillis() + 60_000
        while (restoredEmail == null && System.currentTimeMillis() < restoreDeadline) {
            relaunched.onActivity { activity ->
                restoredEmail = ViewModelProvider(activity)[FixiViewModel::class.java].state.value.account?.user?.email
            }
            if (restoredEmail == null) Thread.sleep(250)
        }
        relaunched.close()
        assertEquals("Encrypted refresh cookie should restore the existing test account", account.email, restoredEmail)
    }

    // Lazy list children can be absent from semantics until their item is composed.
    // Scroll the container first; performScrollTo() requires the child to already exist.
    private fun scrollToNode(listTag: String, matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.onNodeWithTag(listTag).performScrollToNode(matcher)
        return compose.onNode(matcher)
    }

    private fun captureEvidence(name: String) {
        compose.waitForIdle()
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        // Runner-owned storage survives Gradle's uninstall of the app after instrumentation.
        listOf("mkdir -p /sdcard/Download/fixi-ui-evidence", "screencap -p /sdcard/Download/fixi-ui-evidence/$name.png").forEach { command ->
            val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
            android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
        }
    }

    private fun dismissKeyboard() {
        compose.activity.runOnUiThread {
            compose.activity.currentFocus?.clearFocus()
            val input = compose.activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
            input.hideSoftInputFromWindow(compose.activity.window.decorView.windowToken, 0)
        }
        compose.waitUntil(10_000) {
            compose.activity.window.decorView.rootWindowInsets?.isVisible(android.view.WindowInsets.Type.ime()) == false
        }
        compose.waitForIdle()
    }

    private fun createTemporaryAccount(): TestAccount {
        val password = ByteArray(24).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
        val email = "android-${UUID.randomUUID()}@example.com"
        val signup = JSONObject()
            .put("shopName", "Android QA ${UUID.randomUUID().toString().take(8)}")
            .put("ownerName", "Android Integration")
            .put("email", email)
            .put("password", password)
            .put("country", "MX")
            .put("timeZone", "America/Mexico_City")
            .put("acceptTerms", true)
        val data = request("POST", "auth/signup", null, signup).getJSONObject("data")
        val user = data.getJSONObject("user")
        return TestAccount(email, password, data.getString("accessToken"), user.getString("id"), user.getString("shopId"), user.getString("shopName"))
    }

    private fun request(method: String, path: String, token: String?, body: JSONObject? = null): JSONObject {
        val connection = (URL(BuildConfig.FIXI4V_API_BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/json")
            if (path.startsWith("auth/")) setRequestProperty("X-RS-Refresh", "1")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
        }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        assertTrue("RepairShop $method $path returned HTTP $status: ${text.take(1_000)}", status in 200..299)
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    private data class TestAccount(val email: String, val password: String, val accessToken: String, val userId: String, val shopId: String, val shopName: String)
}
