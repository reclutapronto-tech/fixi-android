package com.techfix.app.fixi

import kotlinx.serialization.Serializable

@Serializable data class ApiEnvelope<T>(val data: T? = null)
@Serializable data class LoginRequest(val email: String, val password: String)
@Serializable data class SwitchShopRequest(val shopId: String)
@Serializable data class LoginResponse(
    val accessToken: String,
    val user: ApiUser,
    val accessTokenExpiresAtUtc: String,
    val shops: List<ShopAccess> = emptyList(),
    val permissions: List<String> = emptyList(),
)
@Serializable data class ApiUser(
    val id: String,
    val shopId: String,
    val email: String,
    val displayName: String,
    val role: String,
    val shopName: String? = null,
    val organizationId: String? = null,
    val emailVerified: Boolean = true,
)
@Serializable data class ShopAccess(val shopId: String, val shopName: String, val role: String, val isHome: Boolean)
@Serializable data class MeResponse(
    val user: ApiUser,
    val shops: List<ShopAccess> = emptyList(),
    val permissions: List<String> = emptyList(),
)
@Serializable data class DashboardSummary(
    val totalOrders: Int = 0,
    val openOrders: Int = 0,
    val myOpenOrders: Int = 0,
    val overdueOrders: Int = 0,
    val readyOrders: Int = 0,
    val today: RevenueSummary? = null,
    val lowStockItems: Int = 0,
    val quotesPendingDecision: Int = 0,
)
@Serializable data class RevenueSummary(val byCurrency: List<CurrencyAmount> = emptyList(), val converted: Double? = null, val currency: String)
@Serializable data class CurrencyAmount(val currency: String, val amount: Double)
@Serializable data class RepairOrder(
    val id: String,
    val shopId: String,
    val orderNumber: Int,
    val code: String,
    val status: String,
    val statusLabel: String,
    val customerName: String,
    val customerPhone: String,
    val deviceLabel: String,
    val issueDescription: String,
    val priority: String,
    val assignedTechnicianId: String? = null,
    val assignedTechnicianName: String? = null,
    val promisedAtUtc: String? = null,
    val isOverdue: Boolean = false,
    val balanceDue: Double = 0.0,
    val currency: String = "MXN",
    val allowedNextStatuses: List<String> = emptyList(),
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val photosCount: Int = 0,
)
@Serializable data class OrderBoard(val columns: List<OrderBoardColumn> = emptyList())
@Serializable data class OrderBoardColumn(val status: String, val label: String, val count: Int, val items: List<OrderCard> = emptyList())
@Serializable data class OrderCard(val id: String, val code: String, val status: String, val customerName: String, val deviceLabel: String, val issueDescription: String, val priority: String, val assignedTechnicianId: String? = null, val assignedTechnicianName: String? = null, val promisedAtUtc: String? = null, val isOverdue: Boolean = false, val balanceDue: Double = 0.0, val currency: String = "MXN")
@Serializable data class ChangeOrderStatusRequest(val status: String, val enqueueOutbox: Boolean = false)
@Serializable data class ChangeOrderStatusResponse(val orderId: String, val fromStatus: String, val toStatus: String, val suggestedMessage: String, val outboxItemId: String? = null, val whatsAppUrl: String? = null)
@Serializable data class ProblemDetails(val title: String? = null, val detail: String? = null, val status: Int? = null)

@Serializable data class Customer(
    val id: String,
    val shopId: String,
    val fullName: String,
    val phone: String,
    val notes: String? = null,
    val createdAtUtc: String,
    val email: String? = null,
    val address: String? = null,
    val tags: String? = null,
    val notificationsOptIn: Boolean = false,
    val marketingOptIn: Boolean = false,
    val whatsAppNumber: String? = null,
)

@Serializable data class CustomerCreateRequest(
    val fullName: String,
    val phone: String,
    val notes: String? = null,
    val email: String? = null,
    val address: String? = null,
    val tags: String? = null,
    val notificationsOptIn: Boolean = false,
    val marketingOptIn: Boolean = false,
)

@Serializable data class Device(
    val id: String, val shopId: String, val customerId: String, val brand: String, val model: String,
    val label: String? = null, val serialNumber: String? = null, val notes: String? = null,
    val createdAtUtc: String, val imei: String? = null, val customerName: String? = null,
)

@Serializable data class DeviceCreateRequest(
    val customerId: String, val brand: String, val model: String, val label: String? = null,
    val serialNumber: String? = null, val notes: String? = null, val imei: String? = null,
)

@Serializable data class PendingReception(
    val userId: String,
    val shopId: String,
    val customerId: String,
    val brand: String,
    val model: String,
    val issue: String,
    val notes: String? = null,
    val powersOn: Boolean? = null,
    val idempotencyKey: String,
    val deviceId: String? = null,
    val deviceRequestStarted: Boolean = false,
    val orderId: String? = null,
    val orderRequestStarted: Boolean = false,
    val orderRequestStartedAtEpochMillis: Long? = null,
)

@Serializable data class RepairOrderCreateRequest(
    val customerId: String, val deviceId: String, val issueDescription: String, val notes: String? = null,
    val issueCategory: String? = null, val priority: String = "Normal", val assignedTechnicianId: String? = null,
    val promisedAtUtc: String? = null, val warrantyDays: Int? = null, val sendReceivedMessage: Boolean = false,
)

@Serializable data class ReceptionChecklistRequest(
    val powersOn: Boolean? = null, val chargingOk: Boolean? = null, val screenOk: Boolean? = null,
    val camerasOk: Boolean? = null, val speakersOk: Boolean? = null, val microphoneOk: Boolean? = null,
    val buttonsOk: Boolean? = null, val faceIdOk: Boolean? = null, val fingerprintOk: Boolean? = null,
    val cloudLock: String = "Unknown", val batteryPercent: Int? = null, val cosmeticNotes: String? = null,
)

@Serializable data class ReceptionChecklistResponse(
    val id: String, val repairOrderId: String, val powersOn: Boolean? = null, val chargingOk: Boolean? = null,
    val screenOk: Boolean? = null, val camerasOk: Boolean? = null, val speakersOk: Boolean? = null,
    val microphoneOk: Boolean? = null, val buttonsOk: Boolean? = null, val faceIdOk: Boolean? = null,
    val fingerprintOk: Boolean? = null, val cloudLock: String = "Unknown", val batteryPercent: Int? = null,
    val cosmeticNotes: String? = null, val updatedByUserId: String = "", val updatedAtUtc: String = "",
)

@Serializable data class InventoryItem(
    val id: String, val shopId: String, val sku: String, val name: String, val quantityOnHand: Int,
    val unitCost: Double? = null, val unitCostCurrency: String? = null, val isActive: Boolean = true,
    val createdAtUtc: String, val updatedAtUtc: String, val category: String? = null,
    val barcode: String? = null, val minStock: Int = 0, val trackStock: Boolean = true,
    val isSellable: Boolean = false, val salePrice: Double? = null, val salePriceCurrency: String? = null,
    val location: String? = null, val reservedQuantity: Int = 0, val availableQuantity: Int = 0,
    val isLowStock: Boolean = false,
)

@Serializable data class AssignableTechnician(
    val id: String, val email: String = "", val displayName: String, val role: String,
    val isActive: Boolean = true,
)

@Serializable data class PlanOrderRequest(
    val assignedTechnicianId: String?, val priority: String, val promisedAtUtc: String? = null,
)

@Serializable data class RepairOrderNote(
    val id: String, val body: String, val createdByUserId: String, val createdAtUtc: String,
    val isPublic: Boolean = false, val createdByName: String? = null,
)

@Serializable data class OrderEvidence(
    val id: String, val url: String? = null, val label: String? = null,
    val createdByUserId: String = "", val createdAtUtc: String = "", val kind: String = "Link",
    val fileId: String? = null, val fileName: String? = null, val contentType: String? = null,
    val sizeBytes: Long? = null,
)

@Serializable data class AddOrderNoteRequest(val body: String, val isPublic: Boolean = false)

