package com.techfix.app.fixi

import okhttp3.MultipartBody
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
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): Response<ApiEnvelope<LoginResponse>>
    @Headers("X-RS-Refresh: 1") @POST("auth/refresh") suspend fun refresh(): Response<ApiEnvelope<LoginResponse>>
    @Headers("X-RS-Refresh: 1") @POST("auth/logout") suspend fun logout(): Response<Unit>
    @Headers("X-RS-Refresh: 1") @POST("auth/switch-shop") suspend fun switchShop(@Body body: SwitchShopRequest): Response<ApiEnvelope<LoginResponse>>
    @GET("auth/me") suspend fun me(): Response<ApiEnvelope<MeResponse>>
    @GET("dashboard/summary") suspend fun dashboard(): Response<ApiEnvelope<DashboardSummary>>
    @GET("customers") suspend fun customers(@Query("q") query: String? = null, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<Customer>>>
    @POST("customers") suspend fun createCustomer(@Body body: CustomerCreateRequest): Response<ApiEnvelope<Customer>>
    @GET("devices") suspend fun devices(@Query("customerId") customerId: String, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<Device>>>
    @POST("devices") suspend fun createDevice(@Body body: DeviceCreateRequest): Response<ApiEnvelope<Device>>
    @POST("orders") suspend fun createOrder(@Header("Idempotency-Key") idempotencyKey: String, @Body body: RepairOrderCreateRequest): Response<ApiEnvelope<RepairOrder>>
    @GET("orders/{id}/checklist") suspend fun receptionChecklist(@Path("id") id: String): Response<ApiEnvelope<ReceptionChecklistResponse?>>
    @retrofit2.http.PUT("orders/{id}/checklist") suspend fun saveReceptionChecklist(@Path("id") id: String, @Body body: ReceptionChecklistRequest): Response<ApiEnvelope<ReceptionChecklistResponse>>
    @GET("inventory") suspend fun inventory(@Query("q") query: String? = null, @Query("onlyLowStock") onlyLowStock: Boolean? = null, @Query("skip") skip: Int = 0, @Query("take") take: Int = 50): Response<ApiEnvelope<List<InventoryItem>>>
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
}

@kotlinx.serialization.Serializable data class OrderHistoryItem(val id: String, val fromStatus: String, val toStatus: String, val changedAtUtc: String, val changedByName: String? = null, val reason: String? = null)
@kotlinx.serialization.Serializable data class OrderAttachment(val id: String, val url: String? = null, val label: String? = null, val kind: String = "File", val fileId: String? = null, val fileName: String? = null, val contentType: String? = null, val sizeBytes: Long? = null)

