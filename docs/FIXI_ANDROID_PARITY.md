# Fixi 4V · Paridad Web / API / Android

> Actualización 2026-11-06: esta matriz conserva el diagnóstico histórico. Para el cruce visual observado en el Redmi y los cambios Android posteriores, consultar [FIXI_SAMII_UX_CROSSCHECK.md](FIXI_SAMII_UX_CROSSCHECK.md) y [FIXI_SAMII_PARITY_DELIVERY.md](FIXI_SAMII_PARITY_DELIVERY.md). Las ausencias históricas de esta tabla no describen por sí solas el estado del código actual. La paridad completa con Samii todavía no está certificada.

Auditoría estática de los repositorios locales. Fecha: 2026-11-03. No se hicieron solicitudes a producción ni mutaciones remotas. La web es evidencia de código; no se declara verificación funcional de navegador. `IMPLEMENTADO Y VERIFICADO` se reserva para flujos probados integralmente en entorno aislado; los flujos Android existentes no se pudieron probar contra una cuenta de integración.

## Evidencia y contexto

- Web: `D:\Projects\fixi-repairshop\frontend\src\App.tsx`, `components/layout/AppLayout.tsx`, `api/endpoints.ts` y `features/*`. Branch `codex/fixi-v4-ui-production`, commit observado en ese repositorio; árbol de trabajo con documentos UI locales sin tocar.
- API: `D:\Projects\fixi-repairshop\backend\src\RepairShop.Api\Controllers\*.cs`, contratos bajo `RepairShop.Application\Contracts`, reglas en `RepairShop.Api\Security` y `docs/state-machine.md`. ASP.NET Core 8; rutas del código `api/v1/...`; el proxy público/prefijo de despliegue se debe confirmar por configuración antes de distribuir.
- Android: `app/src/main/java/com/techfix/app/fixi/{FixiApi.kt,ApiModels.kt,FixiClient.kt,FixiViewModel.kt,Fixi4VApp.kt}`. Kotlin/Compose; aplicación y sesión Fixi dedicadas. Login, refresh/logout, cambio de taller, `me`, resumen, listado/detalle/historial/transición de órdenes; clientes list/create; flujo inicial de recepción cliente→equipo→orden→checklist físico, con DTOs reales.
- Samii: reporte visual y flujo manual previos de esta conversación, no inspección del código fuente. Se observaron navegación inferior por inicio/órdenes/clientes/inventario/más; tablero por estado; recepción guiada; historial, checklist/evidencia, venta/caja, proveedores/gastos/reportes/configuración. En esta tabla “Samii observado” describe la superficie visual inspeccionada, no certifica contratos o reglas internas de Samii.
- Android preexistente: modificaciones en `Fixi4VApp.kt` y `FixiViewModel.kt` y `artifacts/` ya estaban locales antes de esta extensión; preservados.

## Matriz por módulo y microacción

| Módulo / microacción | Web / evidencia de flujo | API real (prefijo `api/v1`) | Android actual | Samii observado | Permiso / frontera | Prioridad / estado y evidencia |
|---|---|---|---|---|---|---|
| Acceso: iniciar/cerrar sesión, restaurar, cambiar sucursal | `/login`, guardas `RequireAuth`, selector de sucursal y perfil | `POST auth/login`, `POST auth/refresh`, `POST auth/logout`, `POST auth/switch-shop`, `GET auth/me` | login/restauración/logout/cambio de taller implementados | contexto de taller y perfil | JWT + cookie refresh rotatoria; claims ShopId y permisos | Indispensable · IMPLEMENTADO NO VERIFICADO integralmente (FixiApi/FixiClient/ViewModel) |
| Dashboard: resumen de taller, atrasos, listas, citas/ventas | `/`; `DashboardPage` | `GET dashboard/summary`; `GET dashboard/revenue`, `GET dashboard/consolidated` con reports | resumen real y órdenes abiertas | tarjetas de órdenes/ventas/cierre | autenticado; reportes requieren Reports | Indispensable · IMPLEMENTADO NO VERIFICADO |
| Clientes: buscar, alta, detalle 360, editar, duplicados, eliminar/combinar, importar/exportar | `/customers`, `/customers/:id`; `CustomersPage` + formularios | `GET customers` (q/tag/fecha/orden/paginación), `GET customers/{id}`, `GET customers/{id}/summary`, `GET customers/duplicates`, `POST/PUT/DELETE customers/{id}`, `POST customers/{id}/merge`, `POST customers/import`, `GET customers/export` | listado y alta real conectados; sin detalle/edición/paginación completa | catálogo y elección de cliente en recepción/venta | consulta autenticada; escritura OrdersManage; acciones admin AdminOnly | Indispensable · PARCIAL: GET/POST reales; sin prueba integrada (Customer API + UI) |
| Equipos por cliente: buscar, ver, alta, editar, eliminar | Formularios de `NewOrderPage`, `CustomerDetailPage` | `GET devices`, `GET devices/{id}`, `POST/PUT/DELETE devices/{id}` | alta de dispositivo en recepción; consultas/edición/detalle separadas pendientes | selección/alta de equipo en recepción | escritura OrdersManage; eliminación AdminOnly | Indispensable · PARCIAL: POST desde recepción |
| Órdenes: buscar, filtros, detalle, edición, creación/recepción | `/orders`, `/orders/new`, `/orders/:id` | `GET/POST orders`, `GET/PUT/DELETE orders/{id}`; alta idempotente; `GET devices/customers` | listado/detalle/transición; recepción crea equipo+orden y checklist de encendido | recepción guiada dispositivo→cliente y wizard | OrdersManage para crear/editar; AdminOnly eliminar; aislamiento ShopId | Indispensable · PARCIAL: flujo inicial real; faltan edición/filtros completos/fotos/firmas/diagnóstico |
| Tablero y estados: columna, filtrar técnico, mover estado, trazabilidad | `/orders/board`, detalle | `GET orders/board`, `POST orders/{id}/status`, `GET orders/{id}/history` | tablero real por las columnas/estados que devuelve el backend; lista, transición permitida e historial | lanes agrupados; transiciones permitidas | OrdersWork o Sales para estado; API aplica máquina de estados y `mine=true` para Tech | Indispensable · PARCIAL: board/status/historial conectados; filtros avanzados pendientes |
| Asignar técnico/prioridad/fecha prometida | wizard y detalle | `GET users/assignable`, `PUT orders/{id}/plan` | detalle carga personal asignable del taller y permite asignar/quitar responsable; conserva prioridad/fecha existentes | asignación al recibir/orden | OrdersWork; usuarios del taller activo | Indispensable · PARCIAL: asignación real; edición de prioridad/fecha pendiente |
| Diagnóstico, notas internas/públicas, desbloqueo | detalle orden | `PUT orders/{id}`, `GET/POST orders/{id}/notes`, `PUT orders/{id}/unlock`, `POST orders/{id}/unlock/reveal` | lectura/alta de notas internas reales en detalle; edición de diagnóstico y desbloqueo pendientes | detalle, notas/historial observados parcialmente | OrdersWork/OrdersManage; unlock reveal auditado/no-store | Indispensable · PARCIAL: notas internas |
| Checklist de recepción / estado físico | wizard de recepción | `GET/PUT orders/{id}/checklist` | alta inicial y edición de los nueve controles físicos, bloqueo en nube, batería y observaciones desde detalle | checklist intake | OrdersManage; DTO checklist explícito | Indispensable · IMPLEMENTADO NO VERIFICADO contra API real |
| Fotos/evidencias y firma de recepción/entrega | detalle/recepción | `GET/POST/DELETE orders/{id}/attachments`, multipart `/attachments/upload`, `POST orders/{id}/signatures` | listado de adjuntos y carga de imagen desde selector nativo; sin firma ni borrado | fotos/evidencia y firma observadas | OrdersWork para cargar; archivos validados por backend; máximo 16 MB | Indispensable · PARCIAL: carga conectada, no probada con servicio/archivo real |
| Cotizaciones, aprobación/rechazo, precio acordado | detalle/flujo cliente | `/orders/{id}/quotes` GET/POST, quote id PUT, `/send`, `/approve`, `/reject`; `PUT orders/{id}/quote`; público `public/orders/{token}/quotes/{id}/approve|reject` | ausente | cotización en flujo observado | OrdersWork; link público tokenizado | Indispensable · PENDIENTE Android |
| Plan de reparación, refacciones y consumo | detalle técnico | `GET/POST orders/{id}/parts`, `GET orders/{id}/reservations`, `GET inventory` | ausente | checklist/partes en detalle observado | OrdersWork/InventoryManage | Mejora competitiva · PENDIENTE Android |
| QA y checklist final | detalle de reparación | `GET/PUT orders/{id}/qa` | ausente | checklist de servicio observado | OrdersWork; aprobación backend | Indispensable · PENDIENTE Android |
| Garantías: certificado y reclamación | detalle / documentos | `POST orders/{id}/warranty-claim`, `GET orders/{id}/documents/warranty`, `GET reports/warranty` | ausente | garantía/status observado | OrdersManage/Reports | Mejora competitiva · PENDIENTE Android |
| Mensajería/notificaciones al cliente | detalle y módulo `/messages` | preview/send/manual/list bajo `orders/{id}/messages`; outbox/notificaciones y `public/orders/{token}` | solo texto sugerido del cambio de estado, no envío | pantalla mensajes y plantilla; no envío en recorrido | OrdersWork; consentimiento; proveedor/configuración puede bloquear | Mejora competitiva · PENDIENTE Android; envío no verificado |
| Documentos y comprobantes: recepción, etiqueta, cotización, pago | detalle impresión | `GET orders/{id}/documents/{intake,label,quote,warranty,payments/{paymentId}}`; venta tickets/facturas; `GET files/{id}` | ausente | ticket y documentos observados | endpoints autenticados; PDF inline/no-store | Indispensable · PENDIENTE Android |
| Pagos/abonos/devoluciones/enlaces | detalle y ventas | `GET/POST orders/{id}/payments`, payment refund/link; sales `/sales`, `/refund`; cash | ausente | cobro/venta observado; no operación financiera ejecutada durante inspección | Sales; idempotencia; reembolso/cobro requieren autorización específica para probar | Indispensable · PENDIENTE Android |
| Inventario: catálogo, buscar, existencias, ajuste, compatibilidad | `/inventory` | `GET/POST/PUT inventory`, ajustes, compatibilidad, import/export | búsqueda/listado real de SKU/nombre/categoría, cantidades disponibles/reservadas y stock bajo; escritura pendiente | catálogo inventario observado | lectura autenticada; escritura InventoryManage | Indispensable · PARCIAL: lectura Android implementada |
| Proveedores, compras y recepción de mercancía | `/purchases` | `GET/POST/PUT suppliers`; `GET/POST/PUT purchase-orders`, ordered/cancel/receive | ausente | proveedores/compras observados | InventoryManage; recepción afecta stock del backend | Mejora competitiva · PENDIENTE Android |
| Transferencias entre sucursales | `/transfers` | `GET/POST transfers`, receive/cancel | ausente | no verificada claramente | InventoryManage; sucursal destino permitida | Mejora competitiva · PENDIENTE Android |
| Punto de venta, ventas, tickets y facturas | `/pos`, `/sales`, `/invoices` | `GET sales/catalog`, `GET/POST sales`, ticket, invoices; `/invoices` fiscal | ausente | venta/caja observadas | Sales; operaciones fiscales externas con credenciales | Mejora competitiva · PENDIENTE Android |
| Caja: abrir, movimientos, corte y reporte | `/cash` | `GET cash/current|sessions`, `POST cash/open|movements|close`, reporte | ausente | cierre día observado | Sales; cierre es irreversible/financiero, sin pruebas mutantes autorizadas | Indispensable · PENDIENTE Android |
| Gastos | categoría reportes/caja | no existe controlador/ruta de gastos independiente identificada; movimientos de caja no equivalen a módulo de gastos | ausente | sección gastos observada en Samii | no contrato Fixi confirmado | PENDIENTE / BLOQUEADO POR BACKEND (contrato ausente) |
| Reportes | `/reports` | reports revenue/margins/repair-times/quotes/top-issues/technicians/warranty/feedback/inventory/export | ausente | rango Hoy/Semana/Mes y categorías observado | Reports | Mejora competitiva · PENDIENTE Android |
| Usuarios, invitaciones, permisos, sucursales | `/settings`, `/profile` | users list/assignable/create/update/reset-link/shops; settings branches; auth switch-shop | Android soporta cambio de taller, no administración | usuarios y configuración observados | AdminOnly; permisos provienen de backend | Posterior · PENDIENTE Android |
| Configuración y plantillas | `/settings` | `GET/PUT settings`, branches, logo, integrations; `GET/POST/PUT/DELETE templates` | ausente | negocio/impuestos/políticas observados | AdminOnly; secretos de integraciones nunca se exponen al cliente | Posterior · PENDIENTE Android |
| Suscripción | `/billing` | billing plans/config/subscription/checkout/cancel | ausente | membresía observada | acciones admin y pago externo | EXCLUSIVO WEB JUSTIFICADO por checkout/web y seguridad; consulta podría ser móvil más adelante |
| Portal de seguimiento y feedback | `/t/:token` | `GET public/orders/{token}`, feedback, quote decisions, payment-link, PDFs | ausente (sin endpoint autenticado requerido) | no verificado | token público con alcance limitado | Posterior · PENDIENTE Android (compartir/abrir web viable) |
| Auditoría | sin item nav principal | `GET audit` | ausente | no observada | AdminOnly | Posterior · PENDIENTE Android |
| Gastos recurrentes / cierre contable | no ruta web clara para gastos separada | endpoint dedicado no localizado | no existe | gastos/cierre observado visualmente en Samii | backend pendiente para gastos; cash close sí existe | BLOQUEADO POR BACKEND para gastos; caja pendiente Android |
| Registro público, términos, privacidad, reset e invitación | rutas públicas `/registro`, `/terminos`, `/privacidad`, `/olvide`, `/restablecer`, `/invitacion` | auth signup/forgot/reset/accept/verify/resend; billing plans | no implementado | no es núcleo operativo SAMii | flujos públicos/políticas del backend | EXCLUSIVO WEB JUSTIFICADO inicialmente; Android puede delegar enlaces del sistema |

## Inventario de API y cruces

El inventario completo de las acciones de controladores (método/ruta/atributos de autorización, DTOs, parámetros y reglas observables) está en [FIXI_SAMII_API_ANDROID_MATRIX.md](FIXI_SAMII_API_ANDROID_MATRIX.md). No se infieren validaciones desde la UI: DataAnnotations, servicios y máquina de estados son la fuente de reglas. Las acciones de lectura de documentos pueden devolver binario y no `ApiResponse<T>`.

Contratos REST usados desde Android tras el cambio de esta rama:

| Método/ruta | Uso Android | Solicitud/respuesta | Autorización confirmada |
|---|---|---|---|
| `POST /api/v1/auth/login` | login | LoginRequest → LoginResponse | pública con validación de credenciales |
| `POST /api/v1/auth/refresh`, `/logout` | renovación/salida | cookie refresh `rs_refresh`, envelope en refresh | cookie HttpOnly/X-RS-Refresh |
| `POST /api/v1/auth/switch-shop`, `GET /auth/me` | tenant/taller/roles | SwitchShopRequest / MeResponse | sesión autenticada |
| `GET /api/v1/dashboard/summary` | panel real | DashboardSummary | autenticada/ShopId |
| `GET /api/v1/orders?q&onlyOpen&mine&skip&take` | lista de trabajo | RepairOrder list | autenticada; el servidor filtra por ShopId y `mine` |
| `GET /api/v1/orders/{id}` y `/history` | detalle/trazabilidad | RepairOrder / historial | autenticada; ShopId |
| `GET /api/v1/orders/board?q&technicianId&mine` | columnas del tablero; usa mine para rol Tech | OrderBoardResponse | autenticada; ShopId |
| `GET /api/v1/users/assignable` | personas asignables en detalle de orden | UserAdminResponse list | autenticada; limitado al taller actual |
| `PUT /api/v1/orders/{id}/plan` | asignar/quitar técnico conservando campos actuales | PlanOrderRequest → RepairOrderResponse | OrdersWork; validación de taller/usuario en backend |
| `GET /api/v1/orders/{id}/notes`, `GET /attachments` | detalle de notas internas y adjuntos | RepairOrderNoteResponse / RepairOrderAttachmentResponse list | autenticada y acotada al taller |
| `POST /api/v1/orders/{id}/notes` | guardar nota interna | CreateRepairOrderNoteRequest → RepairOrderNoteResponse | OrdersWork; Body >=2 caracteres |
| `POST /api/v1/orders/{id}/attachments/upload` | seleccionar/subir imagen y refrescar adjuntos | multipart `file`, `label` opcional → RepairOrderAttachmentResponse | OrdersWork; backend valida MIME/tamaño; límite controlador 16 MB |
| `POST /api/v1/orders/{id}/status` | transición de estado | ChangeOrderStatusRequest → resultado | OrdersWork o Sales en acción |
| `GET /api/v1/customers?q&skip&take` | directorio | lista Customer; X-Total-Count disponible | autenticada; ShopId |
| `POST /api/v1/customers` | alta cliente | CustomerCreateRequest → Customer | OrdersManage; FullName >=3, Phone >=6 según DTO |
| `GET /api/v1/devices?customerId&skip&take` | consulta de equipos de cliente (endpoint agregado para recepción; todavía no presentado como directorio) | lista Device; X-Total-Count | autenticada; ShopId |
| `POST /api/v1/devices` | crea equipo durante recepción | DeviceCreateRequest → Device | OrdersManage; CustomerId obligatorio, Brand/Model >=2 |
| `POST /api/v1/orders` | crea orden durante recepción | RepairOrderCreateRequest → RepairOrder; header `Idempotency-Key` | OrdersManage; IssueDescription >=5, misma sucursal/customer/device validado por servicio |
| `PUT /api/v1/orders/{id}/checklist` | guarda revisión física inicial | UpdateRepairOrderChecklistRequest → checklist | autenticada + OrdersManage; el backend valida sucursal/orden |
| `GET /api/v1/inventory?q&onlyLowStock&skip&take` | catálogo/búsqueda Android de inventario; presenta cantidad disponible, reservada y alerta bajo mínimo | InventoryItemResponse list; X-Total-Count | autenticada; respuesta filtrada por ShopId |

## Recomendación de secuencia

1. Completar recepción vertical móvil: seleccionar/crear cliente, seleccionar/crear equipo, crear orden con `Idempotency-Key`, guardar checklist de recepción y asignar (si el rol lo permite). Son endpoints actuales, sin cambios de backend.
2. Completar orden: tablero real, filtros, plan técnico, diagnóstico/notas, checklist QA, foto/cámara, timeline y documentos compartidos con Android.
3. Inventario + compras + proveedores; luego POS/caja y reportes. No habilitar móvil para cierre/cancelación/reembolso hasta definir salvaguardas UX y permiso de operación explícita.
4. Registrar gastos solo después de contrato API de backend; no reinterpretar movimientos de caja como gastos.
5. Administración, sucursales, mensajes/notificaciones y configuración después de que los flujos base estén cubiertos.

## Dependencias pendientes

- Credenciales de una cuenta/taller aislados de integración para probar login, permisos y operaciones de escritura; no se utilizaron credenciales previas ni se consultó producción.
- Prueba en dispositivo/ADB no ejecutada en esta fase; ADB no está conectado.
- Contrato API propio para alta/consulta/edición de gastos (si Fixi Web/negocio lo requiere como módulo distinto a movimientos de caja).
- Aclarar ruta pública efectiva de API entre deployment `/fixi4` y código del frontend, sin deducirla de URL de la web.

## Validación operativa con Samii y Fixi en Redmi — 2026-11-06

Rama `codex/fixi-android-ci-hardening`, commit `843444e2551d383a30943f37bda0d3eb0ce94fa8`.

- Android CI: [42288724800](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42288724800), aprobado. 10/10 pruebas unitarias; debug y release compilados; URL productiva rechazada para debug.
- Integración RepairShop + emulador Android 15: [42288724812](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42288724812), aprobado. Backend/PostgreSQL efímeros 31/31; caso instrumentado 1/1, 0 fallos y 0 omitidos.
- El flujo instrumentado comprobó login, sucursal activa, alta de cliente dentro de recepción, alta de equipo y orden, recuperación por API, checklist, nota, fotografía multipart/lectura autenticada, asignación técnica, segunda recepción con dispositivo reutilizado, filtro al cambiar de sucursal y restauración de sesión.
- La APK release 4.0.1/code 2 se instaló en el Redmi 13C mediante ADB. Inicio, Órdenes y tablero abrieron en el dispositivo. Se compactaron los rótulos de la barra inferior para mantener visibles los destinos y conservar sus nombres completos accesibles.
- Esto no certifica paridad completa ni valida cámara física, entrega de WhatsApp/push, todos los flujos financieros o administración completa. Consulte [`FIXI_SAMII_PARITY_DELIVERY.md`](FIXI_SAMII_PARITY_DELIVERY.md).

