# Matriz Fixi API × Samii × Android

## Alcance y evidencia

- Auditoría estática de `D:\Projects\fixi-repairshop\backend\src\RepairShop.Api\Controllers`, contratos y validadores ASP.NET; Android se inspeccionó en el checkout abierto. No se ejecutó la API ni se consultó producción.
- Se detectaron **189 acciones HTTP en controladores** (23 controladores), además de `/healthz` y `/readyz` en `Program.cs`. Backend inspeccionado: rama local `codex/fixi-v4-ui-production`, commit `2fbeb90e`. Los verbos/rutas vienen de atributos reales; los parámetros/modelos de firmas de acciones y DTO.
- Prefijo declarado por ASP.NET: `/api/v1`; el proxy de despliegue documentado lo expone bajo `/fixi4/api/v1`. No se llamó al host desplegado. `ApiResponse<T>` envuelve la salida en `data`; errores usan Problem Details. Hay validación FluentValidation registrada automáticamente y DataAnnotations. En endpoints sin validator dedicado, esta matriz no atribuye reglas no verificadas en servicio/dominio.
- El checkout Android tiene cambios locales previos en `Fixi4VApp.kt`/`FixiViewModel.kt` y un directorio `artifacts/`; se preservaron. Esta auditoría no modificó código.

## Seguridad transversal

- La política fallback `StaffOnly` exige usuario autenticado y claim de sucursal (`ShopId`). Los permisos se calculan del rol del token; el backend filtra por `shopId` del usuario.
- `AdminOnly`→`admin`; `OrdersManage`→`orders.manage`; `OrdersWork`→`orders.work`; `Sales`→`sales`; `InventoryManage`→`inventory.manage`; `Reports`→`reports`. Roles confirmados en `Permissions.For`: Admin tiene todas; Tech tiene orders.manage/work; Reception tiene orders.manage/work/sales; Cashier tiene sales.
- `Anonymous` no significa sin control: portal usa token opaco, archivos usan firma/expiración, webhooks verifican proveedor. Compras y transferencias además requieren módulo de suscripción (`Purchasing`/`Transfers`); reportes y auditoría también tienen módulos.

## Inventario completo de endpoints

`Parámetros` lista query/path/body/form observables en la firma. Cuando el método retorna `IActionResult`, se indica el tipo de archivo si se verificó; si no, no hay DTO uniforme. `Entrada → salida` nombra DTOs de API. Las reglas se expanden para validadores frecuentes y quedan como “revisar servicio/dominio” cuando la inspección no halló validator dedicado. `Android` indica implementación en el checkout actual, no disponibilidad general del backend.

| Método | Ruta | Parámetros | Auth / permiso / módulo | Entrada → salida | Validaciones encontradas | Android actual |
|---|---|---|---|---|---|---|
| GET | /audit | query entityType; query entityId; query action; query userId; query dateFrom; query dateTo; query skip=0; query take=50 | AdminOnly; módulo Audit | — → IReadOnlyList<AuditEventResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /auth/login | body LoginRequest (credenciales); login rate-limited | Anonymous | LoginResponse + cookie HttpOnly rs_refresh | DataAnnotations: Email: Required, Password: Required, MinLength(6); revisar invariantes del servicio. | Conectado: UI login |
| POST | /auth/refresh | cookie HttpOnly rs_refresh; header X-RS-Refresh | Anonymous | LoginResponse + rotación cookie HttpOnly rs_refresh | Cookie de refresh vigente; rotación/revocación server-side. | Conectado: sesión/renovación automática |
| POST | /auth/logout | cookie HttpOnly rs_refresh; header X-RS-Refresh | Anonymous | NoContent (204); limpia cookie | Revocación server-side de la sesión/cookie. | Conectado: UI cierre de sesión |
| POST | /auth/logout-all | sin parámetros explícitos | Fallback: JWT + shopId | NoContent (204); invalida sesiones globales del usuario | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /auth/switch-shop | body SwitchShopRequest; bearer JWT; cookie rs_refresh; header X-RS-Refresh (CSRF) | JWT + claim ShopId (StaffOnly); acceso al taller destino | SwitchShopRequest body → LoginResponse | DataAnnotations: ShopId: Required; revisar invariantes del servicio. | Conectado: selector de taller |
| GET | /auth/me | sin parámetros explícitos | Fallback: JWT + shopId | — → MeResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Conectado: restauración y contexto |
| POST | /auth/change-password | body/form ChangePasswordRequest body | Fallback: JWT + shopId | ChangePasswordRequest body → LoginResponse | DataAnnotations: CurrentPassword: Required, NewPassword: Required, MinLength(8); revisar invariantes del servicio. | Ausente |
| POST | /auth/forgot-password | body/form ForgotPasswordRequest body | Anonymous | ForgotPasswordRequest body → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | DataAnnotations: Email: Required; revisar invariantes del servicio. | Ausente |
| GET | /auth/token-info | query token | Anonymous | — → TokenInfoResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /auth/reset-password | body/form ResetPasswordRequest body | Anonymous | ResetPasswordRequest body → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | DataAnnotations: Token: Required, NewPassword: Required, MinLength(8); revisar invariantes del servicio. | Ausente |
| POST | /auth/signup | body/form SignupRequest body | Anonymous | SignupRequest body → LoginResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /auth/verify-email | body/form VerifyEmailRequest body | Anonymous | VerifyEmailRequest body → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /auth/resend-verification | sin parámetros explícitos | Fallback: JWT + shopId | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /auth/accept-invitation | body/form AcceptInvitationRequest body | Anonymous | AcceptInvitationRequest body → LoginResponse | DataAnnotations: Token: Required, Password: Required, MinLength(8); revisar invariantes del servicio. | Ausente |
| GET | /billing/plans | query country | Anonymous | — → PlansResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /billing/config | sin parámetros explícitos | Anonymous | — → BillingConfigResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /billing/subscription | sin parámetros explícitos | Fallback: JWT + shopId | — → SubscriptionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /billing/checkout | body/form CheckoutRequest body | AdminOnly | CheckoutRequest body → CheckoutResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /billing/cancel | sin parámetros explícitos | AdminOnly | — → SubscriptionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /billing/webhooks/mercadopago | sin parámetros explícitos | Anonymous | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /billing/webhooks/paddle | sin parámetros explícitos | Anonymous | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | Payload/signatura del proveedor; request ≤256 KiB. | Ausente |
| GET | /cash/current | sin parámetros explícitos | Sales | — → CashSessionResponse? | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /cash/sessions | query skip=0; query take=30 | Sales | — → IReadOnlyList<CashSessionResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /cash/sessions/{id} | path id | Sales | — → CashSessionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /cash/open | body/form OpenCashSessionRequest body | Sales | OpenCashSessionRequest body → CashSessionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /cash/close | body/form CloseCashSessionRequest body | Sales | CloseCashSessionRequest body → CashSessionResponse | DataAnnotations: CountedCash: Required; revisar invariantes del servicio. | Ausente |
| POST | /cash/movements | body/form CreateCashMovementRequest body | Sales | CreateCashMovementRequest body → CashMovementResponse | Type enum; Amount >0; Description 2–200. | Ausente |
| GET | /cash/sessions/{id}/report | path id | Sales | PDF de reporte de caja (archivo) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /customers | query q; query tag; query dateFrom; query dateTo; query sortBy; query sortDir; query skip=0; query take=50 | JWT + claim ShopId (StaffOnly) | — → IReadOnlyList<CustomerResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /customers/{id} | path id | JWT + claim ShopId (StaffOnly) | — → CustomerResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /customers/{id}/summary | path id | JWT + claim ShopId (StaffOnly) | — → CustomerSummaryResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /customers/duplicates | query phone; query excludeId | JWT + claim ShopId (StaffOnly) | — → List<DuplicateCustomerResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /customers | body/form CustomerCreateRequest body | OrdersManage | CustomerCreateRequest body → CustomerResponse | FullName requerido 3–120; Phone requerido 6–32 y ≥6 dígitos; Email opcional válido ≤180; Notes ≤1000; Address ≤250; Tags ≤300; enums DocumentType/TaxCondition. | Ausente |
| PUT | /customers/{id} | path id; body/form CustomerUpdateRequest body | OrdersManage | CustomerUpdateRequest body → CustomerResponse | Igual a CustomerCreateRequest. | Ausente |
| DELETE | /customers/{id} | path id | AdminOnly | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /customers/{id}/merge | path id; body/form MergeCustomersRequest body | AdminOnly | MergeCustomersRequest body → CustomerResponse | DataAnnotations: SourceCustomerId: Required; revisar invariantes del servicio. | Ausente |
| POST | /customers/import | multipart IFormFile file; query dryRun=true | AdminOnly | — → ImportResult | Request ≤10 MiB; import acepta XLSX/CSV; dryRun=true por defecto. | Ausente |
| GET | /customers/export | sin parámetros explícitos | AdminOnly | Excel XLSX (archivo) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /dashboard/summary | sin parámetros explícitos | JWT + claim ShopId (StaffOnly) | — → DashboardSummaryResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Conectado: dashboard |
| GET | /dashboard/revenue | query days=30 | Reports | — → List<RevenuePoint> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /dashboard/consolidated | sin parámetros explícitos | Reports | — → ConsolidatedDashboardResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /devices | query q; query customerId; query skip=0; query take=50 | JWT + claim ShopId (StaffOnly) | — → IReadOnlyList<DeviceResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /devices/{id} | path id | JWT + claim ShopId (StaffOnly) | — → DeviceResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /devices | body/form DeviceCreateRequest body | OrdersManage | DeviceCreateRequest body → DeviceResponse | CustomerId requerido; Brand 2–60; Model 2–80; Label ≤80; SerialNumber ≤80; Notes ≤1000. | Ausente |
| PUT | /devices/{id} | path id; body/form DeviceUpdateRequest body | OrdersManage | DeviceUpdateRequest body → DeviceResponse | Brand 2–60; Model 2–80; Label ≤80; SerialNumber ≤80; Notes ≤1000. | Ausente |
| DELETE | /devices/{id} | path id | AdminOnly | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /files/{id} | query exp; query sig; path id | Anonymous | Stream de archivo; content-type/file name | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /invoices | query dateFrom; query dateTo; query skip=0; query take=50 | Sales | — → IReadOnlyList<FiscalInvoiceResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /invoices/{id} | path id | Sales | — → FiscalInvoiceResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /invoices/{id}/pdf | path id | Sales | PDF fiscal | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /invoices/{id}/credit-note | path id | AdminOnly | — → FiscalInvoiceResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /exchange-rates | query take=30 | JWT + claim ShopId (StaffOnly) | — → List<ExchangeRateResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /exchange-rates | body/form SetExchangeRateRequest body | AdminOnly | SetExchangeRateRequest body → ExchangeRateResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /exchange-rates/refresh | sin parámetros explícitos | AdminOnly | — → int | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /inventory | query q; query includeInactive=false; query onlySellable=null; query onlyLowStock=null; query category=null; query brand=null; query model=null; query sortBy=null; query sortDir=null; query skip=0; query take=50 | JWT + claim ShopId (StaffOnly) | — → IReadOnlyList<InventoryItemResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /inventory/{id} | path id | JWT + claim ShopId (StaffOnly) | — → InventoryItemResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /inventory/by-code/{code} | path code | JWT + claim ShopId (StaffOnly) | — → InventoryItemResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /inventory | body/form CreateInventoryItemRequest body | InventoryManage | CreateInventoryItemRequest body → InventoryItemResponse | Sku y Name 2–64/200; InitialQuantity ≥0; UnitCost/SalePrice ≥0 si se informan; MinStock ≥0; Barcode ≤64. | Ausente |
| PUT | /inventory/{id} | path id; body/form UpdateInventoryItemRequest body | InventoryManage | UpdateInventoryItemRequest body → InventoryItemResponse | Name 2–200; UnitCost/SalePrice ≥0 si se informan; MinStock ≥0; Barcode ≤64. | Ausente |
| POST | /inventory/{id}/adjustments | path id; body/form CreateInventoryAdjustmentRequest body | InventoryManage | CreateInventoryAdjustmentRequest body → InventoryItemResponse | Type enum; DeltaQuantity ≠0; Reason ≤200. | Ausente |
| GET | /inventory/{id}/adjustments | query skip=0; query take=50; path id | JWT + claim ShopId (StaffOnly) | — → List<InventoryAdjustmentResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /inventory/{id}/compatibility | path id | JWT + claim ShopId (StaffOnly) | — → List<CompatibilityResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /inventory/{id}/compatibility | path id; body/form CompatibilityRequest body | InventoryManage | CompatibilityRequest body → CompatibilityResponse | DataAnnotations: Brand: Required, MinLength(2), Model: Required, MinLength(1); revisar invariantes del servicio. | Ausente |
| DELETE | /inventory/{id}/compatibility/{compatibilityId} | path id; path compatibilityId | InventoryManage | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /inventory/import | multipart IFormFile file; query dryRun=true; query updateExisting=false | InventoryManage | — → ImportResult | Request ≤10 MiB; import XLSX/CSV; dryRun=true y updateExisting=false por defecto. | Ausente |
| GET | /inventory/export | sin parámetros explícitos | InventoryManage | Excel XLSX (archivo) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /notifications | query status; query skip=0; query take=50 | OrdersWork | — → IReadOnlyList<NotificationResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /notifications/{id}/retry | path id | OrdersWork | — → NotificationResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /notifications/{id}/cancel | path id | OrdersWork | — → NotificationResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/financials | path orderId | JWT + claim ShopId (StaffOnly) | — → OrderFinancialsResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/payments | path orderId | JWT + claim ShopId (StaffOnly) | — → List<RepairOrderPaymentResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/payments | path orderId; body/form CreateRepairOrderPaymentRequest body | Sales | CreateRepairOrderPaymentRequest body → RepairOrderPaymentResponse | Amount >0; Currency 3 letras; Reference ≤120; Method enum. | Ausente |
| POST | /orders/{orderId}/payments/{paymentId}/refund | path orderId; path paymentId; body/form RefundOrderPaymentRequest body | Sales | RefundOrderPaymentRequest body → RepairOrderPaymentResponse | Amount >0; Method enum; Reason requerido 3–300. | Ausente |
| GET | /orders/{orderId}/payment-links | path orderId | JWT + claim ShopId (StaffOnly) | — → List<PaymentLinkResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/payment-links | path orderId | Sales | — → PaymentLinkResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/invoices | path orderId | JWT + claim ShopId (StaffOnly) | — → List<FiscalInvoiceResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/invoices | path orderId; body/form IssueInvoiceRequest body | Sales | IssueInvoiceRequest body → FiscalInvoiceResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/quotes | path orderId | JWT + claim ShopId (StaffOnly) | — → List<QuoteResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/quotes/{quoteId} | path orderId; path quoteId | JWT + claim ShopId (StaffOnly) | — → QuoteResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/quotes | path orderId; body/form SaveQuoteRequest body | OrdersWork | SaveQuoteRequest body → QuoteResponse | Currency 3; Items no vacío; cada item Kind enum, Description 2–200, Quantity >0, UnitPrice ≥0; DiscountAmount ≥0; Notes ≤1000. | Ausente |
| PUT | /orders/{orderId}/quotes/{quoteId} | path orderId; path quoteId; body/form SaveQuoteRequest body | OrdersWork | SaveQuoteRequest body → QuoteResponse | Currency 3; Items no vacío; cada item Kind enum, Description 2–200, Quantity >0, UnitPrice ≥0; DiscountAmount ≥0; Notes ≤1000. | Ausente |
| POST | /orders/{orderId}/quotes/{quoteId}/send | path orderId; path quoteId; body/form SendQuoteRequest body | OrdersWork | SendQuoteRequest body → QuoteActionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/quotes/{quoteId}/approve | path orderId; path quoteId; body/form DecideQuoteRequest body | OrdersWork | DecideQuoteRequest body → QuoteActionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/quotes/{quoteId}/reject | path orderId; path quoteId; body/form DecideQuoteRequest body | OrdersWork | DecideQuoteRequest body → QuoteActionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/notes | path orderId | JWT + claim ShopId (StaffOnly) | — → List<RepairOrderNoteResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/notes | path orderId; body/form CreateRepairOrderNoteRequest body | OrdersWork | CreateRepairOrderNoteRequest body → RepairOrderNoteResponse | Body requerido 2–2000. | Ausente |
| GET | /orders/{orderId}/attachments | path orderId | JWT + claim ShopId (StaffOnly) | — → List<RepairOrderAttachmentResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/attachments | path orderId; body/form CreateRepairOrderAttachmentRequest body | OrdersWork | CreateRepairOrderAttachmentRequest body → RepairOrderAttachmentResponse | DataAnnotations: Url: Required, MinLength(8); revisar invariantes del servicio. | Ausente |
| POST | /orders/{orderId}/attachments/upload | path orderId; multipart: IFormFile file + label | OrdersWork | multipart IFormFile + label → RepairOrderAttachmentResponse | Límite request 16 MiB; JPG/PNG/WEBP/HEIC/PDF y MIME comprobado por bytes. | HTTP cliente listo; UI pendiente (upload evidencia) |
| DELETE | /orders/{orderId}/attachments/{attachmentId} | path orderId; path attachmentId | OrdersWork | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/checklist | path orderId | JWT + claim ShopId (StaffOnly) | — → RepairOrderChecklistResponse? | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /orders/{orderId}/checklist | path orderId; body/form UpdateRepairOrderChecklistRequest body | OrdersManage | UpdateRepairOrderChecklistRequest body → RepairOrderChecklistResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/qa | path orderId | JWT + claim ShopId (StaffOnly) | — → QaChecklistResponse? | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /orders/{orderId}/qa | path orderId; body/form UpdateQaChecklistRequest body | OrdersWork | UpdateQaChecklistRequest body → QaChecklistResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/parts | path orderId | JWT + claim ShopId (StaffOnly) | — → List<RepairOrderPartUsageResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/parts | path orderId; body/form UsePartOnOrderRequest body | OrdersWork | UsePartOnOrderRequest body → List<RepairOrderPartUsageResponse> | InventoryItemId requerido; QuantityUsed >0; UnitPrice ≥0 si se informa. | Ausente |
| GET | /orders/{orderId}/reservations | path orderId | JWT + claim ShopId (StaffOnly) | — → List<ReservationResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{orderId}/messages/preview | query templateKey; path orderId | JWT + claim ShopId (StaffOnly) | — → MessagePreviewResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{orderId}/messages | path orderId; body/form SendOrderMessageRequest body | OrdersWork | SendOrderMessageRequest body → NotificationResult | DataAnnotations: TemplateKey: Required, MinLength(3); revisar invariantes del servicio. | Ausente |
| POST | /orders/{orderId}/messages/manual | path orderId; body/form LogManualMessageRequest body | OrdersWork | LogManualMessageRequest body → NotificationResponse | DataAnnotations: Channel: Required, Body: Required, MinLength(2); revisar invariantes del servicio. | Ausente |
| GET | /orders/{orderId}/messages | path orderId | JWT + claim ShopId (StaffOnly) | — → List<NotificationResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders | query q; query status; query statuses; query technicianId; query mine; query customerId; query deviceId; query onlyOpen; query onlyOverdue; query priority; query dateFrom; query dateTo; query sortBy; query sortDir; query skip=0; query take=50 | JWT + claim ShopId (StaffOnly) | — → IReadOnlyList<RepairOrderResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Conectado: lista y búsqueda |
| GET | /orders/board | query q; query technicianId; query mine | JWT + claim ShopId (StaffOnly) | — → OrderBoardResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{id} | path id | JWT + claim ShopId (StaffOnly) | — → RepairOrderResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Conectado: detalle |
| POST | /orders | body/form RepairOrderCreateRequest body | OrdersManage | RepairOrderCreateRequest body → RepairOrderResponse | CustomerId y DeviceId requeridos; IssueDescription 5–500; Notes ≤2000; IssueCategory ≤60; Priority enum; WarrantyDays 0–3650. | Ausente |
| PUT | /orders/{id} | path id; body/form RepairOrderUpdateRequest body | OrdersManage | RepairOrderUpdateRequest body → RepairOrderResponse | IssueDescription 5–500; Notes ≤2000; IssueCategory ≤60; WarrantyDays 0–3650. | Ausente |
| DELETE | /orders/{id} | path id | AdminOnly | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /orders/{id}/plan | path id; body/form PlanOrderRequest body | OrdersWork | PlanOrderRequest body → RepairOrderResponse | Priority enum. | Ausente |
| PUT | /orders/{id}/quote | path id; body/form SetOrderQuoteRequest body | OrdersWork | SetOrderQuoteRequest body → RepairOrderResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{id}/status | path id; body/form ChangeOrderStatusRequest body | JWT + claim ShopId (StaffOnly) | ChangeOrderStatusRequest body → ChangeOrderStatusResponse | Status enum; Channel enum si existe; Reason ≤500. | Conectado: transición de estado |
| GET | /orders/{id}/history | path id | JWT + claim ShopId (StaffOnly) | — → List<OrderStatusHistoryResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Conectado: historial |
| POST | /orders/{id}/warranty-claim | path id; body/form WarrantyClaimRequest body | OrdersManage | WarrantyClaimRequest body → RepairOrderResponse | DataAnnotations: IssueDescription: Required, MinLength(5); revisar invariantes del servicio. | Ausente |
| POST | /orders/{id}/tracking-token | path id | OrdersManage | — → RepairOrderResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /orders/{id}/unlock | path id; body/form SetUnlockSecretRequest body | OrdersManage | SetUnlockSecretRequest body → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | DataAnnotations: Method: Required; revisar invariantes del servicio. | Ausente |
| POST | /orders/{id}/unlock/reveal | path id | OrdersWork | — → UnlockSecretResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /orders/{id}/signatures | path id; body/form SaveSignatureRequest body | OrdersManage | SaveSignatureRequest body → RepairOrderResponse | SaveSignatureRequest: Kind enum; SignerName 2–120; ImageDataUrl requerido; request ≤2 MiB. | Ausente |
| GET | /orders/{id}/suggestions | query ai=false; path id | OrdersWork | — → RepairSuggestionResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{id}/documents/intake | path id | JWT + claim ShopId (StaffOnly) | PDF comprobante de recepción | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{id}/documents/label | path id | JWT + claim ShopId (StaffOnly) | PDF etiqueta | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{id}/documents/quote | query quoteId; path id | JWT + claim ShopId (StaffOnly) | PDF presupuesto | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{id}/documents/warranty | path id | JWT + claim ShopId (StaffOnly) | PDF garantía | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /orders/{id}/documents/payments/{paymentId} | path id; path paymentId | JWT + claim ShopId (StaffOnly) | PDF recibo de pago | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /public/orders/{token} | path token | Token público | — → PublicTrackingResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /public/orders/{token}/quotes/{quoteId}/approve | path token; path quoteId; body/form PublicDecisionRequest body | Token público | PublicDecisionRequest body → PublicTrackingResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /public/orders/{token}/quotes/{quoteId}/reject | path token; path quoteId; body/form PublicDecisionRequest body | Token público | PublicDecisionRequest body → PublicTrackingResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /public/orders/{token}/payment-link | path token | Token público | — → PublicPaymentLinkResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /public/orders/{token}/feedback | path token; body/form PublicFeedbackRequest body | Token público | PublicFeedbackRequest body → PublicFeedbackResponse | DataAnnotations: Score: Range(1, 5); revisar invariantes del servicio. | Ausente |
| GET | /public/orders/{token}/quote.pdf | path token | Token público | PDF presupuesto (portal token) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /public/orders/{token}/warranty.pdf | path token | Token público | PDF garantía (portal token) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /suppliers | query q; query includeInactive=false; query skip=0; query take=100 | InventoryManage; módulo Purchasing | — → IReadOnlyList<SupplierResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /suppliers | body/form SupplierRequest body | InventoryManage; módulo Purchasing | SupplierRequest body → SupplierResponse | DataAnnotations: Name: Required, MinLength(2); revisar invariantes del servicio. | Ausente |
| PUT | /suppliers/{id} | path id; body/form SupplierRequest body | InventoryManage; módulo Purchasing | SupplierRequest body → SupplierResponse | DataAnnotations: Name: Required, MinLength(2); revisar invariantes del servicio. | Ausente |
| GET | /purchase-orders | query status; query supplierId; query skip=0; query take=50 | InventoryManage; módulo Purchasing | — → IReadOnlyList<PurchaseOrderResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /purchase-orders/{id} | path id | InventoryManage; módulo Purchasing | — → PurchaseOrderResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /purchase-orders | body/form SavePurchaseOrderRequest body | InventoryManage; módulo Purchasing | SavePurchaseOrderRequest body → PurchaseOrderResponse | SupplierId requerido; Currency 3; Lines no vacío; cada item requerido, Quantity >0, UnitCost ≥0. | Ausente |
| PUT | /purchase-orders/{id} | path id; body/form SavePurchaseOrderRequest body | InventoryManage; módulo Purchasing | SavePurchaseOrderRequest body → PurchaseOrderResponse | SupplierId requerido; Currency 3; Lines no vacío; cada item requerido, Quantity >0, UnitCost ≥0. | Ausente |
| POST | /purchase-orders/{id}/ordered | path id | InventoryManage; módulo Purchasing | — → PurchaseOrderResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /purchase-orders/{id}/cancel | path id | InventoryManage; módulo Purchasing | — → PurchaseOrderResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /purchase-orders/{id}/receive | path id; body/form ReceivePurchaseOrderRequest body | InventoryManage; módulo Purchasing | ReceivePurchaseOrderRequest body → PurchaseOrderResponse | DataAnnotations: Lines: Required; revisar invariantes del servicio. | Ausente |
| GET | /reports/revenue | query from; query to; query groupBy="day" | Reports; módulo Reports | — → RevenueReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/margins | query from; query to | Reports; módulo Reports | — → MarginReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/repair-times | query from; query to | Reports; módulo Reports | — → RepairTimesReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/quotes | query from; query to | Reports; módulo Reports | — → QuoteStatsReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/top-issues | query from; query to | Reports; módulo Reports | — → TopIssuesReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/technicians | query from; query to | Reports; módulo Reports | — → TechniciansReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/warranty | query from; query to | Reports; módulo Reports | — → WarrantyReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/feedback | query from; query to | Reports; módulo Reports | — → FeedbackReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/inventory | sin parámetros explícitos | Reports; módulo Reports | — → InventoryReport | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /reports/{report}/export | query from; query to; query groupBy; path report | Reports; módulo Reports | Archivo Excel del reporte | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /sales/catalog | query q; query take=60 | Sales | — → List<PosCatalogItem> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /sales | query q; query status; query customerId; query cashSessionId; query dateFrom; query dateTo; query skip=0; query take=50 | Sales | — → IReadOnlyList<SaleResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /sales/{id} | path id | Sales | — → SaleResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /sales | body/form CreateSaleRequest body | Sales | CreateSaleRequest body → SaleResponse | Lines y Payments no vacíos; cantidades >0; precios/descuentos no negativos; DiscountPercent 0–100; item sin InventoryItemId requiere Description; pagos Method enum y Amount >0; Notes ≤500. | Ausente |
| POST | /sales/{id}/refund | path id; body/form RefundSaleRequest body | Sales | RefundSaleRequest body → SaleResponse | DataAnnotations: Lines: Required, Method: Required; revisar invariantes del servicio. | Ausente |
| POST | /sales/{id}/void | path id; body/form VoidSaleRequest body | AdminOnly | VoidSaleRequest body → SaleResponse | DataAnnotations: Reason: Required, MinLength(3); revisar invariantes del servicio. | Ausente |
| GET | /sales/{id}/ticket | path id | Sales | PDF ticket 80 mm (archivo) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /sales/{id}/invoices | path id | Sales | — → List<FiscalInvoiceResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /sales/{id}/invoices | path id; body/form IssueInvoiceRequest body | Sales | IssueInvoiceRequest body → FiscalInvoiceResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /settings | sin parámetros explícitos | JWT + claim ShopId (StaffOnly) | — → ShopSettingsResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /settings | body/form UpdateShopSettingsRequest body | AdminOnly | UpdateShopSettingsRequest body → ShopSettingsResponse | DataAnnotations: Name: Required, MinLength(2), DefaultCurrency: Required, ReportingCurrency: Required, PhoneCountryCode: Required, TimeZone: Required; revisar invariantes del servicio. | Ausente |
| POST | /settings/logo | multipart IFormFile file | AdminOnly | — → ShopSettingsResponse | Request ≤6 MiB; FileService con imagesOnly=true. | Ausente |
| DELETE | /settings/logo | sin parámetros explícitos | AdminOnly | — → ShopSettingsResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /settings/integrations | sin parámetros explícitos | AdminOnly | — → IntegrationsStatusResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /settings/integrations/mercadopago | body/form UpdateMercadoPagoRequest body | AdminOnly | UpdateMercadoPagoRequest body → IntegrationsStatusResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| PUT | /settings/integrations/fiscal | body/form UpdateFiscalRequest body | AdminOnly | UpdateFiscalRequest body → IntegrationsStatusResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /settings/branches | sin parámetros explícitos | JWT + claim ShopId (StaffOnly) | — → List<BranchResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /settings/branches | body/form CreateBranchRequest body | AdminOnly | CreateBranchRequest body → BranchResponse | DataAnnotations: Name: Required, MinLength(2); revisar invariantes del servicio. | Ausente |
| POST | /settings/branches/{id}/active | query value; path id | AdminOnly | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /templates | query includeInactive=false | JWT + claim ShopId (StaffOnly) | — → List<MessageTemplateResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /templates/{id} | path id | JWT + claim ShopId (StaffOnly) | — → MessageTemplateResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /templates/by-key/{key} | path key | JWT + claim ShopId (StaffOnly) | — → MessageTemplateResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /templates | body/form CreateMessageTemplateRequest body | AdminOnly | CreateMessageTemplateRequest body → MessageTemplateResponse | DataAnnotations: Key: Required, MinLength(3), Title: Required, MinLength(2), Body: Required, MinLength(2); revisar invariantes del servicio. | Ausente |
| PUT | /templates/{id} | path id; body/form UpdateMessageTemplateRequest body | AdminOnly | UpdateMessageTemplateRequest body → MessageTemplateResponse | DataAnnotations: Title: Required, MinLength(2), Body: Required, MinLength(2); revisar invariantes del servicio. | Ausente |
| DELETE | /templates/{id} | path id | AdminOnly | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /templates/tokens | sin parámetros explícitos | JWT + claim ShopId (StaffOnly) | — → IReadOnlyList<TemplateTokenResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /templates/{id}/restore-default | path id | AdminOnly | — → MessageTemplateResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /transfers | query status; query skip=0; query take=50 | InventoryManage; módulo Transfers | — → IReadOnlyList<TransferResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /transfers | body/form CreateTransferRequest body | InventoryManage; módulo Transfers | CreateTransferRequest body → TransferResponse | DataAnnotations: ToShopId: Required, Lines: Required; revisar invariantes del servicio. | Ausente |
| POST | /transfers/{id}/receive | path id | InventoryManage; módulo Transfers | — → TransferResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /transfers/{id}/cancel | path id | InventoryManage; módulo Transfers | — → TransferResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /users | sin parámetros explícitos | AdminOnly | — → List<UserAdminResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| GET | /users/assignable | sin parámetros explícitos | JWT + claim ShopId (StaffOnly) | — → List<UserAdminResponse> | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /users | body/form CreateUserRequest body | AdminOnly | CreateUserRequest body → UserLinkResponse | DataAnnotations: Email: Required, DisplayName: Required, MinLength(2), Role: Required; revisar invariantes del servicio. | Ausente |
| PUT | /users/{id} | path id; body/form UpdateUserRequest body | AdminOnly | UpdateUserRequest body → UserAdminResponse | DataAnnotations: DisplayName: Required, MinLength(2), Role: Required; revisar invariantes del servicio. | Ausente |
| POST | /users/{id}/reset-link | path id | AdminOnly | — → UserLinkResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /users/{id}/shops | path id; body/form GrantShopAccessRequest body | AdminOnly | GrantShopAccessRequest body → UserAdminResponse | DataAnnotations: ShopId: Required, Role: Required; revisar invariantes del servicio. | Ausente |
| DELETE | /users/{id}/shops/{shopId} | path id; path shopId | AdminOnly | — → UserAdminResponse | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |
| POST | /webhooks/mercadopago/{shopId} | path shopId | Firma del proveedor | — → IActionResult (sin DTO ApiResponse; puede ser archivo o respuesta vacía según acción) | No se localizó validator DTO específico; verificar validación del servicio/dominio. | Ausente |

## Funcionalidades observadas en Samii cruzadas con API y Fixi Android

| Función vista en Samii | Backend RepairShop local | Fixi Android actual | Estado comparativo | Evidencia / nota |
|---|---|---|---|---|
| Inicio/dashboard | Disponible: `/dashboard/summary`, `/dashboard/revenue`, `/dashboard/consolidated` | Summary conectado; navegación/contadores básicos | Parcial | Samii muestra estados, ventas y finalizados; Fixi consume summary real. |
| Reportes | Disponible: `/reports/*`, `/dashboard/revenue`, export XLSX | Solo dashboard summary | Parcial | Samii revisado por rango y categorías; Fixi sin pantallas de reportes. |
| Tablero de órdenes por estados | Disponible: `GET /orders`, `GET /orders/board` | Lista abierta/búsqueda, no board por estados | Parcial | Samii muestra 9 carriles; Android no usa endpoint board. |
| Recepción de equipo / alta de orden | Disponible: `/orders` POST/PUT, `/devices` CRUD, `/orders/{id}/checklist` | No tiene UI de creación ni checklist | Parcial | Contrato API respalda captura, falta flujo Android. |
| Clientes | CRUD `/customers`, summary, duplicate, import/export | Pestaña placeholder sin llamadas | Parcial | Vista observada en Samii; Android ausente aunque API existe. |
| Técnicos/asignación | `GET /users/assignable`, `PUT /orders/{id}/plan`, report `/reports/technicians` | No integrado | Parcial | API ofrece usuarios asignables/plan; no entidad técnico separada confirmada. |
| Diagnóstico/notas | Plan `/orders/{id}/plan` y notas `/orders/{id}/notes`; no se localizó un endpoint/entidad de diagnóstico dedicada | Detalle básico de orden, sin notas/diagnóstico/quotes | Parcial | Samii permite capturar descripción y revisar historial; no inferir un módulo diagnóstico separado. |
| Checklist de recepción y QA | GET/PUT `/orders/{id}/checklist`, GET/PUT `/orders/{id}/qa` | No integrado | Parcial | Backend separa checklist de recepción y QA de salida. |
| Fotos/evidencias | GET/POST/upload/DELETE `/orders/{orderId}/attachments*`, GET `/files/{id}` | Retrofit multipart declarado; sin UI ni descarga | Parcial | API upload valida formato/tamaño; cliente solo declara llamada. |
| Historial/trazabilidad | `GET /orders/{id}/history`, audit `/audit` | Historial de estado conectado; auditoría no integrada | Parcial | Android no muestra otros eventos de auditoría. |
| Inventario/barcode/movimientos | `/inventory` CRUD, by-code, adjustments, compatibility, import/export | Pestaña placeholder | Parcial | API permite lookup código y ajustes con permiso. |
| Proveedores/compras | `/suppliers`, `/purchase-orders`; módulo Purchasing | Ausente | Parcial | Backend requiere inventory.manage y módulo activo. |
| Gastos | No se encontró controller/contrato de gastos dedicado; cash movement sí existe | Ausente | Ausente en API dedicada | No equiparar `POST /cash/movements` con gasto: el contrato es movimiento de caja, no catálogo de gastos. |
| Ventas/POS | `/sales` catálogo, alta, reembolso, void/ticket/invoices | Ausente | Parcial | Alta de venta requiere líneas y pagos; reglas validadas en backend. |
| Pagos, caja y cierre del día | `/orders/{id}/payments*`, `/cash/current`, sessions/open/close/movements/report | Ausente | Parcial | Backend cubre caja; cierre es efecto contable irreversible y exige confirmación/product rules. |
| Documentos/tickets | Orden intake/label/quote/warranty/payment PDFs; sale ticket; invoice PDF | Ausente | Parcial | Samii permite vista/imprimir ticket; Android sin descarga/compartir. |
| Garantías | Warranty claim y documentos; `/reports/warranty`; status workflow | Sin UI/endpoint declarado | Parcial | Samii mostró carril y configuración de estados; flujo de garantía no fue completado en la exploración. |
| Usuarios/roles/permisos | `/users`, assignable, invite/update, reset-link, shops access | Ausente | Parcial | Backend restringe administración a AdminOnly. |
| Sucursales | `GET/POST /settings/branches`, active, `/auth/switch-shop` | Cambio de taller de sesión; administración sucursal ausente | Parcial | Backend limita acceso al claim y rol. |
| Notificaciones | `/notifications` outbox, retry/cancel; mensajes órdenes y templates | Ausente | Parcial | No se identificó registro de push token/FCM; outbox REST no equivale a push. |
| Configuración del negocio | `/settings`, logo, integrations, `/templates` | Ausente | Parcial | Samii expone negocio/impuestos/políticas/seguridad; backend Settings/Template no representa necesariamente cada pantalla. |
| Impuestos/fiscal | `/invoices`, `/exchange-rates`, settings fiscal integration | Ausente | Parcial | Requiere Sales/Admin según acción y configuración fiscal externa. |
| Checklist de servicio/config de estados Samii | No se identificó API de configuración de estados/checklists dinámicos en controladores revisados | Ausente | No verificado / probable gap | Backend tiene checklist de recepción y QA con campos tipados; no hay CRUD observado para definir estados del tablero. |
| Membership/planes | `/billing/plans`, config, subscription, checkout/cancel | Ausente | Parcial | Samii mostró membresía; implementar solo si entra al alcance móvil. Checkout/cancel tiene impacto comercial. |
| Invitación y correo/notificación cliente | `/users` invite; order message preview/send/manual; templates | Ausente | Parcial | Algunas acciones producen enlace WhatsApp/outbox/correo; requiere consentimiento/permiso y UX explícita. |
| Venta directa de mostrador | Flujo observado en Samii; API `POST /sales` real | Ausente | Parcial | No se probó checkout Samii; Fixi backend sí exige por lo menos línea y pago. |
| Cierre/cobro y reportes de caja | Samii solo mostró botón cerrar día, no se ejecutó | API real cash close + report | Ausente | Funcionalidad backend presente; no validada en Samii ni Android. |

## Recomendaciones para decidir alcance

### Indispensable

1. Dashboard y board/lista de órdenes con búsqueda, filtro por estado y detalle; consumir `/orders/board` si su contrato cubre lo necesario y conservar reglas del servidor.
2. Recepción nativa: seleccionar/crear cliente y equipo, descripción, prioridad y fecha; checklist de ingreso, firma y fotos; guardar con `OrdersManage` y respetar validaciones del API.
3. Trabajo técnico: plan/asignación, notas, checklist de QA, transiciones permitidas, historial, cotización/aceptación. Mostrar acciones según `/auth/me.permissions`; backend siempre autoriza.
4. Clientes CRUD y ficha resumen; inventario lectura/búsqueda por SKU/barcode y trazabilidad. Empezar con lecturas y escribir solo donde el rol tenga permiso.
5. Documentos de recepción, presupuesto, garantía y recibos con descarga/compartir nativo; Android aún no tiene cliente de archivos.

### Mejora competitiva

- Captura de fotos desde cámara/galería con preview, etiquetas y carga al endpoint existente; compresión antes del límite de 16 MiB y descarga autenticada/URL firmada según contrato.
- Flujo móvil de inventario con lector de código, lookup exacto `/inventory/by-code/{code}`, stock disponible/reservado y advertencia de concurrencia antes de ajuste/consumo.
- Atajos desde detalle para cotización, autorización/WhatsApp preview, pieza usada, pago y ticket, siempre como acciones distintas y con confirmación de consecuencias.
- Centro de notificaciones basado en outbox REST (estado/reintento/cancelación); no ofrecer push hasta verificar infraestructura/token endpoint.
- Dashboard/reportes adaptables a móvil con filtros de fechas solo donde las consultas reales los acepten.

### Posterior

- Administración avanzada de usuarios, permisos, sucursales, plantillas, integraciones fiscales/pagos, transferencias, import/export y auditoría; existen APIs, pero son tareas administrativas y de mayor riesgo.
- POS, reembolsos, facturación, cierre de caja, billing/checkout/cancelación: backend los soporta en parte, pero implican dinero, fiscalidad o cierre contable; requieren flujos y pruebas dedicados antes de liberarse.
- Gastos como módulo independiente: no proponer como conectado hasta que exista contrato explícito. `cash/movements` no acredita gastos del negocio.
- Estados y checklists configurables como en Samii: marcar dependencia de API; hoy solo se localizaron estados de dominio y checklist tipado, no CRUD de configuración.

## Límites / decisiones pendientes

- El reporte de Samii describe pantallas observadas, no acceso a sus contratos de API ni prueba de cada guardado. No se debe copiar semántica que no esté en Fixi.
- “Parcial” significa que hay una ruta backend o parte de UI, pero no un flujo Android equivalente comprobado. “Ausente en API” solo se afirma cuando no se encontró controlador/contrato dedicado en este árbol; no descarta un servicio externo no inspeccionado.
- Los controles de rol indicados son policies/permissions de servidor; las restricciones por organización/sucursal, módulo de plan, límites de archivo, reglas de inventario y transiciones deben mantenerse server-side.
- No se consultó producción, no se ejecutaron migraciones, builds ni pruebas y no se usaron credenciales. No hay cambios de código realizados para esta auditoría.

## Fuentes revisadas

- Backend: `backend/src/RepairShop.Api/Controllers/*.cs`, `Program.cs`, `Security/Policies.cs`, `Billing/SubscriptionGate.cs`, `Validation/*.cs` y `backend/src/RepairShop.Application/Contracts/*.cs` en `D:\Projects\fixi-repairshop`.
- Android: `app/src/main/java/com/techfix/app/fixi/FixiApi.kt`, `FixiClient.kt`, `FixiViewModel.kt`, `Fixi4VApp.kt`, `ApiModels.kt` y `docs/FIXI4V_ANDROID.md` en este checkout.
- Samii: reporte de recorrido de la sesión compartida en esta conversaci