# Fixi Web ↔ Android: matriz de paridad

Fecha de revisión: 2026-11-10
Fuentes: Fixi Web y RepairShop en `serviciosdigitalesmx/fixi-repairshop-v4@fe71cf4f11676a4548d0dbd368e3cba8af3684a5` (verificado también contra `D:\Projects\fixi-repairshop-v4-migration`); Android en este repositorio.

## Criterio

`IMPLEMENTADO` exige una pantalla Compose que invoque lógica del ViewModel y un contrato real de RepairShop. No se cuenta un método Retrofit por sí solo. La comprobación de código no sustituye una ejecución E2E. Los flujos de recepción cubiertos por la prueba instrumentada de integración son evidencia funcional; los demás requieren el E2E por rol indicado más abajo.

## Permisos efectivos por rol

La API es la autoridad. Android filtra acciones con los permisos devueltos por la sesión y la API vuelve a autorizar cada solicitud. El contexto de taller se cambia mediante `auth/switch-shop` y al hacerlo se invalida el estado anterior.

| Rol | Capacidades visibles desde sesión | Restricciones relevantes |
|---|---|---|
| Admin | Operación y administración que autorice RepairShop | Eliminar órdenes, notas de crédito fiscal, usuarios y configuración quedan bajo permisos administrativos reales. |
| Tech | `orders.manage`, `orders.work` | Sin caja, ventas ni administración. |
| Reception | `orders.manage`, `orders.work`, `sales` | Puede recibir y operar órdenes y ventas/caja según permisos del servidor. |
| Cashier | `sales` y lecturas operativas autorizadas | Sin edición de reparación; puede cambiar estados únicamente cuando la política de RepairShop lo permite. |

## Flujos con implementación Android conectada

| Módulo / operación | Contratos RepairShop | Permiso | Web | Android | Estado |
|---|---|---|---|---|---|
| Sesión, restauración y cambio de taller | `POST auth/login`, `POST auth/refresh`, `POST auth/logout`, `POST auth/switch-shop`, `GET auth/me` | Autenticado | `frontend/src/auth/session.tsx` | `FixiClient.kt`, `FixiViewModel.kt`, `Fixi4VApp.kt` | IMPLEMENTADO |
| Dashboard y órdenes activas | `GET dashboard/summary`, `GET orders`, `GET orders/board` | Sesión y reglas por técnico | `features/dashboard/DashboardPage.tsx`, `features/orders/BoardPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Recepción completa | `GET/POST customers`, `GET/POST devices`, `POST orders`, `GET/PUT orders/{id}/checklist` | `orders.manage` | `features/orders/NewOrderPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Cliente y equipo | `GET/POST/PUT customers`, `GET customers/{id}/summary`, `GET/POST/PUT devices` | `orders.manage` para escrituras; lectura según sesión | `features/customers/CustomersPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Detalle, edición, estado, asignación e historial | `GET/PUT orders/{id}`, `POST orders/{id}/status`, `PUT orders/{id}/plan`, `GET orders/{id}/history`, `GET users/assignable` | `orders.manage`, `orders.work` o `sales` según acción | `features/orders/OrderDetailPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Diagnóstico, checklist, QA y notas | `PUT orders/{id}`, `GET/PUT orders/{id}/checklist`, `GET/PUT orders/{id}/qa`, `GET/POST orders/{id}/notes` | `orders.manage` / `orders.work` | `features/orders/panels/*` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Evidencia fotográfica e historial | `POST orders/{id}/attachments/upload`, `GET orders/{id}/attachments`, `GET orders/{id}/history` | `orders.work` | `features/orders/panels/RecordsPanels.tsx` | `FixiViewModel.kt`, `EvidencePreview.kt` | IMPLEMENTADO |
| Cotización, autorización y pago de orden | `GET/POST orders/{id}/quotes`, `POST .../send|approve|reject`, `GET/POST orders/{id}/payments`, `GET orders/{id}/financials` | `orders.work`; pago conforme a `sales` | `features/orders/panels/*` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Comprobantes de recepción, cotización, garantía y pago | `GET orders/{id}/documents/{intake|quote|warranty|payments/{paymentId}}` | Sesión de taller | `features/orders/panels/*` | `FixiViewModel.kt`, `Fixi4VApp.kt` | IMPLEMENTADO |
| POS y ticket | `GET sales/catalog`, `POST sales`, `GET sales/{id}/ticket` | `sales` | `features/pos/PosPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Caja | `GET cash/current`, `POST cash/open`, `POST cash/movements`, `POST cash/close` | `sales` | `features/cash/CashPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Inventario operativo y ajustes | `GET inventory`, `GET inventory/{id}`, `GET/POST inventory/{id}/adjustments` | Lectura según sesión; escrituras `inventory.manage` | `features/inventory/InventoryPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Compra: proveedores, órdenes y recepción | `GET suppliers`, `GET purchase-orders`, `POST purchase-orders/{id}/ordered|receive` | `inventory.manage` para cambios | `features/inventory/PurchasesPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Avisos operativos | `GET notifications`, `POST notifications/{id}/retry|cancel` | Sesión de taller | `features/messages/MessagesPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |
| Reportes operativos existentes | `GET reports/revenue`, `GET reports/repair-times`, `GET reports/quotes` | `reports` | `features/reports/ReportsPage.tsx` | `WorkshopExperience.kt`, `FixiViewModel.kt` | IMPLEMENTADO |

## Capacidades fuera del flujo interno

| Capacidad | Evidencia Web/backend | Estado |
|---|---|---|
| Seguimiento público, aprobación pública de cotización, enlace de pago público y PDFs públicos | `frontend/src/features/portal/TrackingPage.tsx`, `PublicController.cs` | NO APLICA APP INTERNA |
| Webhooks de Mercado Pago/Paddle y callbacks de proveedor | `BillingController.cs`, `WebhooksController.cs` | NO APLICA APP INTERNA |
| Registro público, recuperación/restablecimiento y verificación de correo | `frontend/src/features/public/*`, `frontend/src/features/auth/AuthPages.tsx` | NO APLICA APP INTERNA |
| Facturación fiscal ARCA y tipos de cambio argentinos | `FiscalController.cs`, `InvoicesPage.tsx`; endpoints ocultos fuera de Argentina | CONDICIONAL POR PAÍS |

## Brechas que impiden declarar paridad operativa completa

El catálogo avanzado actual permite invocar 130 acciones reales agrupadas por módulo y filtra permisos; sus rutas HTTP se contrastaron con los controladores de RepairShop. Eso no convierte por sí solo cada acción en una experiencia operativa de dominio: la pantalla comparte un editor de campos, varias operaciones de partidas requieren JSON y las acciones no tienen recorridos completos con selección guiada, validaciones de negocio y confirmaciones específicas.

Por ese criterio, todavía no se declara `IMPLEMENTADO` para estas áreas aunque haya contratos y acciones en `ParityCatalog.kt` / `ParityController.kt`:

- Administración: ciclo completo de usuarios, cambios de rol/accesos por sucursal, auditoría, sucursales y configuración/integraciones.
- Ventas: historial detallado, devoluciones, anulaciones, documentos comerciales mexicanos y reemisión/cancelación administrativa.
- Inventario/abastecimiento: altas/ediciones, compatibilidades, importación/exportación, compras completas y transferencias con recepción.
- Órdenes avanzadas: firmas, secretos de desbloqueo, garantías, partes/reservas y comunicación.
- Reportes completos y exportaciones.
- Suscripción y documentos fiscales por país.

La factura fiscal ahora cuenta con consulta y descarga PDF en Android, condicionadas al país y a `sales`; México debe seguir usando `commercial-documents` en MXN y no ARCA/CFDI.

## Validación necesaria para cerrar

- Ejecutar E2E Android 15 por Admin, Tech, Reception y Cashier sobre RepairShop efímero, comprobando tanto acciones permitidas como denegaciones 403.
- Para cada capacidad marcada `IMPLEMENTADO`, verificar persistencia/lectura posterior en API y, cuando sea aplicable, reflejo en Fixi Web.
- Reemplazar el editor compartido de operaciones avanzadas con recorridos nativos específicos por módulo, especialmente compras, devoluciones, transferencias, administración y documentos comerciales.

## Recuento de la matriz

- IMPLEMENTADO: 15 grupos de funciones conectadas a flujos Compose y llamadas a RepairShop.
- NO APLICA APP INTERNA: 3 grupos.
- CONDICIONAL POR PAÍS: 1 grupo.
- Paridad operativa total: **no alcanzada**; las brechas anteriores siguen abiertas.
