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
@Serializable data class ShopNotification(
    val id: String,
    val channel: String,
    val recipient: String,
    val title: String,
    val body: String,
    val status: String,
    val attemptCount: Int,
    val nextAttemptAtUtc: String? = null,
    val lastError: String? = null,
    val templateKey: String? = null,
    val relatedEntityType: String? = null,
    val relatedEntityId: String? = null,
    val provider: String? = null,
    val sentAtUtc: String? = null,
    val createdAtUtc: String,
)
@Serializable data class ShopSettings(
    val id: String,
    val organizationId: String,
    val name: String,
    val phone: String? = null,
    val addressLine: String? = null,
    val city: String? = null,
    val country: String? = null,
    val legalName: String? = null,
    val taxId: String? = null,
    val taxCondition: String,
    val email: String? = null,
    val logoFileId: String? = null,
    val logoUrl: String? = null,
    val defaultCurrency: String,
    val reportingCurrency: String,
    val phoneCountryCode: String,
    val timeZone: String,
    val defaultWarrantyDays: Int,
    val quoteValidityDays: Int,
    val receptionTerms: String? = null,
    val warrantyTerms: String? = null,
    val pickupHours: String? = null,
    val googleReviewUrl: String? = null,
    val readyReminderDays: String,
    val staleOrderDays: Int,
    val notificationsEnabled: Boolean,
    val defaultNotificationChannel: String,
    val sendFeedbackSurvey: Boolean,
    val requireOpenCashSession: Boolean,
    val isActive: Boolean,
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
    val notes: String? = null,
    val warrantyDays: Int? = null,
    val underWarranty: Boolean = false,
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
    val documentType: String = "None",
    val documentNumber: String? = null,
    val taxCondition: String = "ConsumidorFinal",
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
    val documentType: String = "None",
    val documentNumber: String? = null,
    val taxCondition: String = "ConsumidorFinal",
)

@Serializable data class CustomerUpdateRequest(
    val fullName: String,
    val phone: String,
    val notes: String? = null,
    val email: String? = null,
    val address: String? = null,
    val tags: String? = null,
    val notificationsOptIn: Boolean = false,
    val marketingOptIn: Boolean = false,
    val documentType: String = "None",
    val documentNumber: String? = null,
    val taxCondition: String = "ConsumidorFinal",
)

@Serializable data class CustomerSummary(
    val customer: Customer,
    val devices: List<Device> = emptyList(),
    val orders: List<CustomerOrderItem> = emptyList(),
    val sales: List<CustomerSaleItem> = emptyList(),
    val totalSpent: List<CurrencyAmount> = emptyList(),
    val balanceDue: List<CurrencyAmount> = emptyList(),
    val openOrders: Int = 0,
    val lastVisitAtUtc: String? = null,
    val averageFeedbackScore: Double? = null,
)

@Serializable data class CustomerOrderItem(
    val id: String, val code: String, val status: String, val deviceLabel: String,
    val issueDescription: String, val total: Double, val balance: Double, val currency: String,
    val createdAtUtc: String, val deliveredAtUtc: String? = null,
)

@Serializable data class CustomerSaleItem(
    val id: String, val code: String, val status: String, val total: Double,
    val currency: String, val createdAtUtc: String,
)

@Serializable data class DeviceUpdateRequest(
    val brand: String, val model: String, val label: String? = null,
    val serialNumber: String? = null, val notes: String? = null, val imei: String? = null,
)

@Serializable data class RepairQuoteItem(
    val id: String, val position: Int, val kind: String, val description: String,
    val quantity: Double, val unitPrice: Double, val lineTotal: Double,
    val inventoryItemId: String? = null, val warrantyDays: Int? = null,
)

@Serializable data class RepairQuote(
    val id: String, val repairOrderId: String, val version: Int, val status: String,
    val statusLabel: String, val currency: String, val items: List<RepairQuoteItem> = emptyList(),
    val subtotal: Double, val discountAmount: Double, val total: Double,
    val validUntilUtc: String? = null, val warrantyDays: Int? = null, val notes: String? = null,
    val createdAtUtc: String, val sentAtUtc: String? = null, val decidedAtUtc: String? = null,
    val decisionSource: String? = null, val decisionNote: String? = null,
)

@Serializable data class SaveQuoteRequest(
    val currency: String,
    val items: List<QuoteItemRequest>,
    val discountAmount: Double = 0.0,
    val warrantyDays: Int? = null,
    val notes: String? = null,
)

@Serializable data class QuoteItemRequest(
    val kind: String, val description: String, val quantity: Double, val unitPrice: Double,
    val inventoryItemId: String? = null, val warrantyDays: Int? = null,
)

@Serializable data class SendQuoteRequest(val validDays: Int? = null, val enqueueOutbox: Boolean = true, val channel: String? = null)
@Serializable data class DecideQuoteRequest(val note: String? = null)
@Serializable data class QuoteActionResponse(val quote: RepairQuote, val suggestedMessage: String? = null, val whatsAppUrl: String? = null)

@Serializable data class OrderFinancials(
    val currency: String, val agreedPrice: Double, val extraCharges: Double, val total: Double,
    val paid: Double, val balanceDue: Double, val hasAgreedPrice: Boolean,
)

@Serializable data class OrderPayment(
    val id: String, val repairOrderId: String, val amount: Double, val currency: String,
    val method: String, val reference: String? = null, val createdAtUtc: String,
    val type: String = "Payment", val isDeposit: Boolean = false,
    val refundedAmount: Double = 0.0,
)

@Serializable data class AddOrderPaymentRequest(
    val amount: Double, val currency: String, val method: String, val reference: String? = null,
)

@Serializable data class PendingOrderPayment(
    val userId: String,
    val shopId: String,
    val orderId: String,
    val amount: Double,
    val currency: String,
    val method: String,
    val reference: String?,
    val idempotencyKey: String,
    val startedAtEpochMillis: Long,
)

@Serializable data class ReportPeriod(
    val fromUtc: String, val toUtc: String, val reportingCurrency: String,
    val rateSources: List<String> = emptyList(), val missingRates: List<String> = emptyList(),
)

@Serializable data class RevenueRow(
    val period: String, val currency: String, val method: String, val orders: Double,
    val sales: Double, val refunds: Double, val net: Double, val netConverted: Double? = null,
)

@Serializable data class RevenueReport(
    val period: ReportPeriod, val rows: List<RevenueRow> = emptyList(),
    val totalsByCurrency: List<CurrencyAmount> = emptyList(), val totalConverted: Double? = null,
    val byMethod: List<CurrencyAmount> = emptyList(),
)

@Serializable data class StatusDurationRow(
    val status: String, val label: String, val orders: Int, val averageHours: Double, val medianHours: Double,
)

@Serializable data class RepairTimesReport(
    val period: ReportPeriod, val ordersAnalyzed: Int, val averageHoursToReady: Double? = null,
    val averageHoursToDelivery: Double? = null, val byStatus: List<StatusDurationRow> = emptyList(), val bottleneck: String? = null,
)

@Serializable data class QuoteStatsReport(
    val period: ReportPeriod, val total: Int, val approved: Int, val rejected: Int,
    val expired: Int, val pending: Int, val approvalRate: Double? = null,
    val averageApprovedTotal: List<CurrencyAmount> = emptyList(),
)

@Serializable data class Supplier(
    val id: String, val name: String, val contactName: String? = null, val phone: String? = null,
    val email: String? = null, val taxId: String? = null, val notes: String? = null,
    val isActive: Boolean = true, val createdAtUtc: String,
)

@Serializable data class PurchaseOrderLine(
    val id: String, val inventoryItemId: String, val description: String, val quantity: Int,
    val unitCost: Double, val receivedQuantity: Int, val lineTotal: Double,
)

@Serializable data class PurchaseOrder(
    val id: String, val number: Int, val code: String, val supplierId: String,
    val supplierName: String? = null, val status: String, val currency: String, val total: Double,
    val notes: String? = null, val expectedAtUtc: String? = null, val createdAtUtc: String,
    val orderedAtUtc: String? = null, val receivedAtUtc: String? = null,
    val lines: List<PurchaseOrderLine> = emptyList(),
)

@Serializable data class ReceivePurchaseOrderRequest(val lines: List<ReceivePurchaseOrderLine>)
@Serializable data class ReceivePurchaseOrderLine(val lineId: String, val quantity: Int)

@Serializable data class PendingPurchaseReceipt(
    val userId: String, val shopId: String, val orderId: String,
    val lines: List<ReceivePurchaseOrderLine>, val idempotencyKey: String, val startedAtEpochMillis: Long,
)

@Serializable data class CashSummaryLine(
    val currency: String, val method: String, val inflows: Double, val outflows: Double,
    val net: Double, val expected: Double, val declared: Double? = null, val difference: Double? = null,
)

@Serializable data class CashMovement(
    val id: String, val type: String, val method: String, val amount: Double,
    val signedAmount: Double, val currency: String, val description: String,
    val category: String? = null, val relatedEntityType: String? = null,
    val relatedEntityId: String? = null, val createdByUserId: String,
    val createdByName: String? = null, val createdAtUtc: String,
)

@Serializable data class CashSession(
    val id: String, val number: Int, val status: String, val currency: String,
    val openingCash: Double, val openedByUserId: String, val openedByName: String? = null,
    val openedAtUtc: String, val openingNotes: String? = null,
    val closedByUserId: String? = null, val closedByName: String? = null,
    val closedAtUtc: String? = null, val expectedCash: Double? = null,
    val countedCash: Double? = null, val difference: Double? = null,
    val closingNotes: String? = null, val summary: List<CashSummaryLine> = emptyList(),
    val movements: List<CashMovement>? = null,
)

@Serializable data class OpenCashSessionRequest(val openingCash: Double, val currency: String? = null, val notes: String? = null)
@Serializable data class AddCashMovementRequest(val type: String, val amount: Double, val method: String, val currency: String? = null, val description: String, val category: String? = null)
@Serializable data class CloseCashSessionRequest(val countedCash: Double, val declared: List<DeclaredCashAmount>? = null, val notes: String? = null)
@Serializable data class DeclaredCashAmount(val method: String, val currency: String, val amount: Double)

@Serializable data class PendingCashOperation(
    val action: String, val userId: String, val shopId: String, val sessionId: String? = null,
    val amount: Double, val currency: String?, val type: String? = null, val method: String? = null,
    val description: String? = null, val category: String? = null, val notes: String? = null,
    val idempotencyKey: String, val startedAtEpochMillis: Long,
)

@Serializable data class PosCatalogItem(
    val id: String, val sku: String, val barcode: String? = null, val name: String,
    val category: String? = null, val salePrice: Double? = null, val currency: String? = null,
    val trackStock: Boolean, val available: Int, val warrantyDays: Int? = null,
)

@Serializable data class SaleLineRequest(
    val inventoryItemId: String? = null, val description: String? = null,
    val quantity: Int, val unitPrice: Double? = null, val discountAmount: Double = 0.0,
)

@Serializable data class SalePaymentRequest(val method: String, val amount: Double, val reference: String? = null)

@Serializable data class CreateSaleRequest(
    val lines: List<SaleLineRequest>, val payments: List<SalePaymentRequest>,
    val customerId: String? = null, val currency: String? = null,
    val discountAmount: Double = 0.0, val notes: String? = null,
)

@Serializable data class CreatedSale(
    val id: String, val code: String, val status: String, val currency: String, val total: Double,
)

@Serializable data class PosCartLine(val item: PosCatalogItem, val quantity: Int)

@Serializable data class PendingPosSale(
    val userId: String, val shopId: String, val body: CreateSaleRequest,
    val idempotencyKey: String, val startedAtEpochMillis: Long,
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
    val selectedExistingDeviceId: String? = null,
)

@Serializable data class RepairOrderCreateRequest(
    val customerId: String, val deviceId: String, val issueDescription: String, val notes: String? = null,
    val issueCategory: String? = null, val priority: String = "Normal", val assignedTechnicianId: String? = null,
    val promisedAtUtc: String? = null, val warrantyDays: Int? = null, val sendReceivedMessage: Boolean = false,
)

@Serializable data class RepairOrderUpdateRequest(
    val issueDescription: String,
    val notes: String? = null,
    val issueCategory: String? = null,
    val warrantyDays: Int? = null,
)

@Serializable data class WarrantyClaimRequest(val issueDescription: String, val notes: String? = null)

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

@Serializable data class QaChecklistRequest(
    val powersOn: Boolean? = null, val screenOk: Boolean? = null, val touchOk: Boolean? = null,
    val camerasOk: Boolean? = null, val audioOk: Boolean? = null, val microphoneOk: Boolean? = null,
    val buttonsOk: Boolean? = null, val chargingOk: Boolean? = null, val connectivityOk: Boolean? = null,
    val biometricsOk: Boolean? = null, val batteryHealthPercent: Int? = null,
    val notes: String? = null, val approve: Boolean = false,
)

@Serializable data class QaChecklistResponse(
    val id: String, val repairOrderId: String, val powersOn: Boolean? = null,
    val screenOk: Boolean? = null, val touchOk: Boolean? = null, val camerasOk: Boolean? = null,
    val audioOk: Boolean? = null, val microphoneOk: Boolean? = null, val buttonsOk: Boolean? = null,
    val chargingOk: Boolean? = null, val connectivityOk: Boolean? = null, val biometricsOk: Boolean? = null,
    val batteryHealthPercent: Int? = null, val notes: String? = null, val passed: Boolean,
    val checkedByUserId: String, val checkedAtUtc: String,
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

@Serializable data class InventoryAdjustment(
    val id: String, val inventoryItemId: String, val type: String, val deltaQuantity: Int,
    val reason: String? = null, val repairOrderId: String? = null, val createdByUserId: String,
    val createdAtUtc: String, val referenceType: String? = null, val referenceId: String? = null,
)

@Serializable data class CreateInventoryAdjustmentRequest(val type: String, val deltaQuantity: Int, val reason: String? = null)

@Serializable data class PendingInventoryAdjustment(
    val userId: String, val shopId: String, val itemId: String, val type: String,
    val deltaQuantity: Int, val reason: String?, val idempotencyKey: String,
    val startedAtEpochMillis: Long,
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

