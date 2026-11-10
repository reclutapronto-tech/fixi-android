package com.techfix.app.fixi

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

interface FixiApi {
    @retrofit2.http.Streaming @GET("files/{id}") suspend fun storedFile(@Path("id") id: String): Response<ResponseBody>
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<LoginResponse>>
    @Headers("X-RS-Refresh: 1") @POST("auth/refresh") suspend fun refresh(): Response<ApiEnvelope<LoginResponse>>
    @Headers("X-RS-Refresh: 1") @POST("auth/logout") suspend fun logout(): Response<Unit>
    @Headers("X-RS-Refresh: 1") @POST("auth/switch-shop") suspend fun switchShop(@Body body: SwitchShopRequest): Response<ApiEnvelope<LoginResponse>>
    @GET("auth/me") suspend fun me(): Response<ApiEnvelope<MeResponse>>
    @GET("settings") suspend fun shopSettings(): Response<ApiEnvelope<ShopSettings>>
    @GET("notifications") suspend fun notifications(@Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<ShopNotification>>>
    @POST("notifications/{id}/retry") suspend fun retryNotification(@Path("id") id: String): Response<ApiEnvelope<ShopNotification>>
    @POST("notifications/{id}/cancel") suspend fun cancelNotification(@Path("id") id: String): Response<ApiEnvelope<ShopNotification>>
    @GET("dashboard/summary") suspend fun dashboard(): Response<ApiEnvelope<DashboardSummary>>
    @GET("customers") suspend fun customers(@Query("q") query: String? = null, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<Customer>>>
    @POST("customers") suspend fun createCustomer(@Body body: CustomerCreateRequest): Response<ApiEnvelope<Customer>>
    @GET("customers/{id}") suspend fun customer(@Path("id") id: String): Response<ApiEnvelope<Customer>>
    @GET("customers/{id}/summary") suspend fun customerSummary(@Path("id") id: String): Response<ApiEnvelope<CustomerSummary>>
    @retrofit2.http.PUT("customers/{id}") suspend fun updateCustomer(@Path("id") id: String, @Body body: CustomerUpdateRequest): Response<ApiEnvelope<Customer>>
    @GET("devices") suspend fun devices(@Query("customerId") customerId: String, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<Device>>>
    @POST("devices") suspend fun createDevice(@Body body: DeviceCreateRequest): Response<ApiEnvelope<Device>>
    @retrofit2.http.PUT("devices/{id}") suspend fun updateDevice(@Path("id") id: String, @Body body: DeviceUpdateRequest): Response<ApiEnvelope<Device>>
    @POST("orders") suspend fun createOrder(@Header("Idempotency-Key") idempotencyKey: String, @Body body: RepairOrderCreateRequest): Response<ApiEnvelope<RepairOrder>>
    @retrofit2.http.PUT("orders/{id}") suspend fun updateOrder(@Path("id") id: String, @Body body: RepairOrderUpdateRequest): Response<ApiEnvelope<RepairOrder>>
    @POST("orders/{id}/warranty-claim") suspend fun createWarrantyClaim(@Path("id") id: String, @Body body: WarrantyClaimRequest): Response<ApiEnvelope<RepairOrder>>
    @GET("orders/{id}/checklist") suspend fun receptionChecklist(@Path("id") id: String): Response<ApiEnvelope<ReceptionChecklistResponse?>>
    @retrofit2.http.PUT("orders/{id}/checklist") suspend fun saveReceptionChecklist(@Path("id") id: String, @Body body: ReceptionChecklistRequest): Response<ApiEnvelope<ReceptionChecklistResponse>>
    @GET("orders/{id}/qa") suspend fun qaChecklist(@Path("id") id: String): Response<ApiEnvelope<QaChecklistResponse?>>
    @retrofit2.http.PUT("orders/{id}/qa") suspend fun saveQaChecklist(@Path("id") id: String, @Body body: QaChecklistRequest): Response<ApiEnvelope<QaChecklistResponse>>
    @GET("inventory") suspend fun inventory(@Query("q") query: String? = null, @Query("onlyLowStock") onlyLowStock: Boolean? = null, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<InventoryItem>>>
    @GET("inventory/{id}") suspend fun inventoryItem(@Path("id") id: String): Response<ApiEnvelope<InventoryItem>>
    @GET("inventory/{id}/adjustments") suspend fun inventoryAdjustments(@Path("id") id: String, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<InventoryAdjustment>>>
    @POST("inventory/{id}/adjustments") suspend fun adjustInventory(@Path("id") id: String, @Header("Idempotency-Key") idempotencyKey: String, @Body body: CreateInventoryAdjustmentRequest): Response<ApiEnvelope<InventoryItem>>
    @GET("orders") suspend fun orders(@Query("q") query: String? = null, @Query("onlyOpen") onlyOpen: Boolean? = true, @Query("mine") mine: Boolean? = null, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<RepairOrder>>>
    @GET("orders/board") suspend fun orderBoard(@Query("q") query: String? = null, @Query("mine") mine: Boolean? = null): Response<ApiEnvelope<OrderBoard>>
    @GET("users/assignable") suspend fun assignableTechnicians(): Response<ApiEnvelope<List<AssignableTechnician>>>
    @GET("orders/{id}") suspend fun order(@Path("id") id: String): Response<ApiEnvelope<RepairOrder>>
    @GET("orders/{id}/history") suspend fun orderHistory(@Path("id") id: String): Response<ApiEnvelope<List<OrderHistoryItem>>>
    @POST("orders/{id}/status") suspend fun changeStatus(@Path("id") id: String, @Body body: ChangeOrderStatusRequest): Response<ApiEnvelope<ChangeOrderStatusResponse>>
    @retrofit2.http.PUT("orders/{id}/plan") suspend fun planOrder(@Path("id") id: String, @Body body: PlanOrderRequest): Response<ApiEnvelope<RepairOrder>>
    @Multipart @POST("orders/{orderId}/attachments/upload") suspend fun uploadOrderEvidence(@Path("orderId") id: String, @Part file: MultipartBody.Part, @Part("label") label: okhttp3.RequestBody? = null): Response<ApiEnvelope<OrderAttachment>>
    @GET("orders/{id}/notes") suspend fun orderNotes(@Path("id") id: String): Response<ApiEnvelope<List<RepairOrderNote>>>
    @POST("orders/{id}/notes") suspend fun addOrderNote(@Path("id") id: String, @Body body: AddOrderNoteRequest): Response<ApiEnvelope<RepairOrderNote>>
    @GET("orders/{id}/attachments") suspend fun orderEvidence(@Path("id") id: String): Response<ApiEnvelope<List<OrderEvidence>>>
    @GET("orders/{id}/quotes") suspend fun quotes(@Path("id") id: String): Response<ApiEnvelope<List<RepairQuote>>>
    @POST("orders/{id}/quotes") suspend fun createQuote(@Path("id") id: String, @Body body: SaveQuoteRequest): Response<ApiEnvelope<RepairQuote>>
    @POST("orders/{id}/quotes/{quoteId}/send") suspend fun sendQuote(@Path("id") id: String, @Path("quoteId") quoteId: String, @Body body: SendQuoteRequest): Response<ApiEnvelope<QuoteActionResponse>>
    @POST("orders/{id}/quotes/{quoteId}/approve") suspend fun approveQuote(@Path("id") id: String, @Path("quoteId") quoteId: String, @Body body: DecideQuoteRequest): Response<ApiEnvelope<QuoteActionResponse>>
    @POST("orders/{id}/quotes/{quoteId}/reject") suspend fun rejectQuote(@Path("id") id: String, @Path("quoteId") quoteId: String, @Body body: DecideQuoteRequest): Response<ApiEnvelope<QuoteActionResponse>>
    @GET("orders/{id}/financials") suspend fun orderFinancials(@Path("id") id: String): Response<ApiEnvelope<OrderFinancials>>
    @GET("orders/{id}/payments") suspend fun orderPayments(@Path("id") id: String): Response<ApiEnvelope<List<OrderPayment>>>
    @POST("orders/{id}/payments") suspend fun addOrderPayment(@Path("id") id: String, @Header("Idempotency-Key") idempotencyKey: String, @Body body: AddOrderPaymentRequest): Response<ApiEnvelope<OrderPayment>>
    @GET("orders/{id}/documents/intake") suspend fun intakeReceiptPdf(@Path("id") id: String): Response<ResponseBody>
    @GET("orders/{id}/documents/quote") suspend fun quotePdf(@Path("id") id: String, @Query("quoteId") quoteId: String? = null): Response<ResponseBody>
    @GET("orders/{id}/documents/warranty") suspend fun warrantyPdf(@Path("id") id: String): Response<ResponseBody>
    @GET("orders/{id}/documents/payments/{paymentId}") suspend fun paymentReceiptPdf(@Path("id") id: String, @Path("paymentId") paymentId: String): Response<ResponseBody>
    @GET("reports/revenue") suspend fun revenueReport(@Query("from") from: String, @Query("to") to: String, @Query("groupBy") groupBy: String = "day"): Response<ApiEnvelope<RevenueReport>>
    @GET("reports/repair-times") suspend fun repairTimesReport(@Query("from") from: String, @Query("to") to: String): Response<ApiEnvelope<RepairTimesReport>>
    @GET("reports/quotes") suspend fun quoteStatsReport(@Query("from") from: String, @Query("to") to: String): Response<ApiEnvelope<QuoteStatsReport>>
    @GET("suppliers") suspend fun suppliers(@Query("q") query: String? = null, @Query("includeInactive") includeInactive: Boolean = false, @Query("skip") skip: Int = 0, @Query("take") take: Int = 100): Response<ApiEnvelope<List<Supplier>>>
    @GET("purchase-orders") suspend fun purchaseOrders(@Query("status") status: String? = null, @Query("supplierId") supplierId: String? = null, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<PurchaseOrder>>>
    @POST("purchase-orders/{id}/ordered") suspend fun markPurchaseOrderOrdered(@Path("id") id: String): Response<ApiEnvelope<PurchaseOrder>>
    @POST("purchase-orders/{id}/receive") suspend fun receivePurchaseOrder(@Path("id") id: String, @Header("Idempotency-Key") idempotencyKey: String, @Body body: ReceivePurchaseOrderRequest): Response<ApiEnvelope<PurchaseOrder>>
    @GET("cash/current") suspend fun currentCashSession(): Response<ApiEnvelope<CashSession?>>
    @POST("cash/open") suspend fun openCashSession(@Header("Idempotency-Key") idempotencyKey: String, @Body body: OpenCashSessionRequest): Response<ApiEnvelope<CashSession>>
    @POST("cash/movements") suspend fun addCashMovement(@Header("Idempotency-Key") idempotencyKey: String, @Body body: AddCashMovementRequest): Response<ApiEnvelope<CashMovement>>
    @POST("cash/close") suspend fun closeCashSession(@Header("Idempotency-Key") idempotencyKey: String, @Body body: CloseCashSessionRequest): Response<ApiEnvelope<CashSession>>
    @GET("sales/catalog") suspend fun salesCatalog(@Query("q") query: String? = null, @Query("take") take: Int = 60): Response<ApiEnvelope<List<PosCatalogItem>>>
    @POST("sales") suspend fun createSale(@Header("Idempotency-Key") idempotencyKey: String, @Body body: CreateSaleRequest): Response<ApiEnvelope<CreatedSale>>
    @GET("sales/{id}/ticket") suspend fun saleTicketPdf(@Path("id") id: String): Response<ResponseBody>
}

@kotlinx.serialization.Serializable data class OrderHistoryItem(val id: String, val fromStatus: String, val toStatus: String, val changedAtUtc: String, val changedByName: String? = null, val reason: String? = null)
@kotlinx.serialization.Serializable data class OrderAttachment(val id: String, val url: String? = null, val label: String? = null, val kind: String = "File", val fileId: String? = null, val fileName: String? = null, val contentType: String? = null, val sizeBytes: Long? = null)

