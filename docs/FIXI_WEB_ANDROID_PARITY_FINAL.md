# Fixi Web ↔ Android: matriz de paridad

Fecha de revisión: 2026-11-10
Fuentes: Fixi Web y RepairShop en `serviciosdigitalesmx/fixi-repairshop-v4@fe71cf4f11676a4548d0dbd368e3cba8af3684a5` (verificado también contra `D:\Projects\fixi-repairshop-v4-migration`); Android en este repositorio.

## Criterio

`IMPLEMENTADO_Y_PROBADO` exige que una prueba ejecutada en la rama actual complete la operación con RepairShop real y verifique respuesta o persistencia. Unit tests, compilación, lint y coincidencia estática de rutas no califican como prueba funcional. La integración de esta rama no pudo descargar el repositorio privado; por ello no hay grupos operativos que cumplan ese criterio.

La tabla siguiente es inventario de contratos e implementación observada, no declaración de funcionalidad comprobada. `—` indica que no se asigna uno de los tres estados válidos por falta de prueba funcional actual.


## Permisos efectivos por rol

La API es la autoridad. Android filtra acciones con los permisos devueltos por la sesión y la API vuelve a autorizar cada solicitud. El contexto de taller se cambia mediante `auth/switch-shop` y al hacerlo se invalida el estado anterior.

| Rol | Capacidades visibles desde sesión | Restricciones relevantes |
|---|---|---|
| Admin | Operación y administración que autorice RepairShop | Eliminar órdenes, notas de crédito fiscal, usuarios y configuración quedan bajo permisos administrativos reales. |
| Tech | `orders.manage`, `orders.work` | Sin caja, ventas ni administración. |
| Reception | `orders.manage`, `orders.work`, `sales` | Puede recibir y operar órdenes y ventas/caja según permisos del servidor. |
| Cashier | `sales` y lecturas operativas autorizadas | Sin edición de reparación; puede cambiar estados únicamente cuando la política de RepairShop lo permite. |

## Inventario de capacidades y evidencia

| Módulo / operación | Contratos RepairShop | Controller(s) | Permiso | Web | Android | Test/evidencia actual | Estado |
|---|---|---|---|---|---|---|---|
| Sesión, restauración y cambio de taller | `POST auth/login`, `POST auth/refresh`, `POST auth/logout`, `POST auth/switch-shop`, `GET auth/me` | AuthController | Autenticado | `frontend/src/auth/session.tsx` | `FixiClient.kt`, `FixiViewModel.kt`, `Fixi4VApp.kt` | ApiContractTest, SessionAndTenantSafetyTest (unitarios; sin API real) | — |
| Dashboard y órdenes activas | `GET dashboard/summary`, `GET orders`, `GET orders/board` | DashboardController, OrdersController | Sesión y reglas por técnico | `features/dashboard/DashboardPage.tsx`, `features/orders/BoardPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Recepción completa | `GET/POST customers`, `GET/POST devices`, `POST orders`, `GET/PUT orders/{id}/checklist` | CustomersController, DevicesController, OrdersController, OrderRecordsController | `orders.manage` | `features/orders/NewOrderPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Cliente y equipo | `GET/POST/PUT customers`, `GET customers/{id}/summary`, `GET/POST/PUT devices` | CustomersController, DevicesController | `orders.manage` para escrituras; lectura según sesión | `features/customers/CustomersPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Detalle, edición, estado, asignación e historial | `GET/PUT orders/{id}`, `POST orders/{id}/status`, `PUT orders/{id}/plan`, `GET orders/{id}/history`, `GET users/assignable` | OrdersController, OrderRecordsController, UsersController | `orders.manage`, `orders.work` o `sales` según acción | `features/orders/OrderDetailPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Diagnóstico, checklist, QA y notas | `PUT orders/{id}`, `GET/PUT orders/{id}/checklist`, `GET/PUT orders/{id}/qa`, `GET/POST orders/{id}/notes` | OrdersController, OrderRecordsController | `orders.manage` / `orders.work` | `features/orders/panels/*` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Evidencia fotográfica e historial | `POST orders/{id}/attachments/upload`, `GET orders/{id}/attachments`, `GET orders/{id}/history` | OrderRecordsController, FilesController | `orders.work` | `features/orders/panels/RecordsPanels.tsx` | `FixiViewModel.kt`, `EvidencePreview.kt` | Sin E2E ejecutado en esta rama | — |
| Cotización, autorización y pago de orden | `GET/POST orders/{id}/quotes`, `POST .../send\|approve\|reject`, `GET/POST orders/{id}/payments`, `GET orders/{id}/financials` | OrderQuotesController, OrderPaymentsController | `orders.work`; pago conforme a `sales` | `features/orders/panels/*` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Comprobantes de recepción, cotización, garantía y pago | `GET orders/{id}/documents/{intake\|quote\|warranty\|payments/{paymentId}}` | OrdersController, OrderPaymentsController | Sesión de taller | `features/orders/panels/*` | `FixiViewModel.kt`, `Fixi4VApp.kt` | Sin E2E ejecutado en esta rama | — |
| POS y ticket | `GET sales/catalog`, `POST sales`, `GET sales/{id}/ticket` | SalesController | `sales` | `features/pos/PosPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Caja | `GET cash/current`, `POST cash/open`, `POST cash/movements`, `POST cash/close` | CashController | `sales` | `features/cash/CashPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Inventario operativo y ajustes | `GET inventory`, `GET inventory/{id}`, `GET/POST inventory/{id}/adjustments` | InventoryController | Lectura según sesión; escrituras `inventory.manage` | `features/inventory/InventoryPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Compra: proveedores, órdenes y recepción | `GET suppliers`, `GET purchase-orders`, `POST purchase-orders/{id}/ordered\|receive` | PurchasingController | `inventory.manage` para cambios | `features/inventory/PurchasesPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Avisos operativos | `GET notifications`, `POST notifications/{id}/retry\|cancel` | NotificationsController | Sesión de taller | `features/messages/MessagesPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |
| Reportes operativos existentes | `GET reports/revenue`, `GET reports/repair-times`, `GET reports/quotes` | ReportsController | `reports` | `features/reports/ReportsPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | Sin E2E ejecutado en esta rama | — |

## Capacidades fuera del flujo interno

| Capacidad | Evidencia Web/backend | Estado |
|---|---|---|
| Seguimiento público, aprobación pública de cotización, enlace de pago público y PDFs públicos | `frontend/src/features/portal/TrackingPage.tsx`, `PublicController.cs` | NO APLICA APP INTERNA |
| Webhooks de Mercado Pago/Paddle y callbacks de proveedor | `BillingController.cs`, `WebhooksController.cs` | NO APLICA APP INTERNA |
| Registro público, recuperación/restablecimiento y verificación de correo | `frontend/src/features/public/*`, `frontend/src/features/auth/AuthPages.tsx` | NO APLICA APP INTERNA |
| Facturación fiscal ARCA y tipos de cambio argentinos | `FiscalController.cs`, `InvoicesPage.tsx`; endpoints ocultos fuera de Argentina | CONDICIONAL POR PAÍS |

## Pendientes reales (sin prueba funcional actual)

El catálogo avanzado describe 130 rutas contrastadas estáticamente contra controladores de RepairShop y filtra acciones por permiso en la UI. Esa coincidencia no prueba autorización efectiva del servidor, persistencia ni UX de extremo a extremo. Además, la pantalla comparte un editor de campos, varias operaciones requieren JSON y aún faltan recorridos específicos de dominio.

Ninguno de los 15 grupos operativos de la matriz tiene E2E ejecutado en el commit actual. Estas áreas tienen además brechas de UX de dominio aunque existan contratos y acciones en `ParityCatalog.kt` / `ParityController.kt`:

- Administración: ciclo completo de usuarios, cambios de rol/accesos por sucursal, auditoría, sucursales y configuración/integraciones.
- Ventas: historial detallado, devoluciones, anulaciones, documentos comerciales mexicanos y reemisión/cancelación administrativa.
- Inventario/abastecimiento: altas/ediciones, compatibilidades, importación/exportación, compras completas y transferencias con recepción.
- Órdenes avanzadas: firmas, secretos de desbloqueo, garantías, partes/reservas y comunicación.
- Reportes completos y exportaciones.
- Suscripción y documentos fiscales por país.

La factura fiscal ahora cuenta con consulta y descarga PDF en Android, condicionadas al país y a `sales`; México debe seguir usando `commercial-documents` en MXN y no ARCA/CFDI.

## Validación necesaria para cerrar

- Configurar `REPAIRSHOP_READ_TOKEN` con acceso de solo lectura al backend privado fijado en `fe71cf4f11676a4548d0dbd368e3cba8af3684a5`.
- Ejecutar E2E Android 15 por Admin, Tech, Reception y Cashier sobre RepairShop efímero, comprobando acciones permitidas y denegaciones 403 del servidor.
- Para cada capacidad que se quiera clasificar como `IMPLEMENTADO_Y_PROBADO`, verificar persistencia/lectura posterior en API y, cuando aplique, reflejo en Fixi Web.
- Reemplazar el editor compartido de operaciones avanzadas con recorridos nativos específicos por módulo, especialmente compras, devoluciones, transferencias, administración y documentos comerciales.

## Recuento de la matriz

- IMPLEMENTADO_Y_PROBADO: 0 grupos operativos comprobados por E2E en el commit actual.
- Pendientes de prueba real: 15 grupos operativos; existencia de pantallas/rutas no se eleva a paridad funcional.
- NO APLICA APP INTERNA: 3 grupos.
- CONDICIONAL POR PAÍS: 1 grupo.
- Verificación estática: 130 rutas del catálogo contrastadas con código backend local fijado; no es prueba de ejecución.
- Paridad operativa total: **no alcanzada**; las brechas anteriores siguen abiertas.
