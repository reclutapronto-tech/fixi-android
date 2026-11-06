# Verificación técnica integral de Fixi V4 Android

> Seguimiento 2026-11-06: el informe siguiente corresponde al commit histórico indicado. La entrega Android 4.0.1 y sus ejecuciones CI/E2E están documentadas en [FIXI_SAMII_PARITY_DELIVERY.md](FIXI_SAMII_PARITY_DELIVERY.md). En las ejecuciones actuales se descubren diez pruebas unitarias. No se debe interpretar este informe histórico como certificación del código posterior ni de paridad completa con Samii.

**Fecha:** 2026-11-03
**Alcance:** inspección del commit `964bc22a8f1bf44325ccec0149cc602c71394392`, compilación/tests locales, lectura estática del backend Fixi 4V y consulta de GitHub Actions. No se hizo ningún cambio funcional, solicitud a la API de producción, escritura de datos, migración, despliegue ni prueba en dispositivo.

## A. Resumen ejecutivo

El repositorio Android de Fixi es [`serviciosdigitalesmx/fixi-android`](https://github.com/serviciosdigitalesmx/fixi-android), checkout local en la rama `codex/fixi-parity-implementation`. La rama remota apunta exactamente al commit revisado `964bc22a...`.

El proyecto compila como APK debug. La ejecución forzada local terminó con `BUILD SUCCESSFUL`; las tres pruebas unitarias pasaron. Android CI también terminó `success` en ese SHA y generó un artefacto debug. Esto prueba compilación y tres contratos JSON estáticos, no login real, persistencia, creación de registros, permisos, aislamiento, sincronización web ni experiencia en teléfono.

La app es Kotlin + Jetpack Compose + Material 3 y tiene un cliente Retrofit/OkHttp para los endpoints usados. El alcance operativo conectado en código es todavía parcial: sesión, dashboard, órdenes, recepción básica, clientes, asignación, checklist, notas, evidencia e inventario de lectura. **No hay funcionalidades de API real o dispositivo comprobadas en esta revisión.** No hay suficientes pruebas para afirmar paridad funcional con Fixi Web o Samii.

Hay dos riesgos prioritarios antes de probar escrituras: el APK debug usa por omisión una URL que reescribe a la API desplegada, y la recepción hace primero un `POST devices` sin idempotencia y luego un `POST orders` con una clave que vive solo en memoria. También se pierde la sesión ante cualquier error transitorio al restaurarla y no se limpian todos los datos al cambiar de taller.

## B. Arquitectura: Fixora frente a Now in Android

### Evidencia y decisión

- Los remotos locales incluyen el upstream [`mr-kumuditha/fixora-mobile-app`](https://github.com/mr-kumuditha/fixora-mobile-app) como `origin` y el repo de Fixi como `fixi`.
- El historial empieza en `f0f14b9` con `Initial Fixora Android project setup`. `settings.gradle.kts` conserva `rootProject.name = "Fixora"` e incluye solamente `:app`.
- No existe remoto, módulo, paquete ni dependencia identificable de Now in Android. Por tanto, **NIA integrado: ninguno**.
- El código de Fixi agrega `com.techfix.app.fixi` (API, DTO, cliente, ViewModel y app Compose) y mantiene el tema compartido `FixoraTheme` y su design system. El Gradle excluye del compile app los paquetes antiguos Fixora `core/data`, `core/navigation`, `core/util`, `domain`, `ui` y `FixoraApp.kt`; no excluye `core/designsystem`.
- La app activa es nativa: `MainActivity` crea `FixoraTheme { Fixi4VApp() }`; no se encontró WebView. La configuración activa usa Kotlin, Compose, Material 3, Retrofit, OkHttp, Coroutines/Flow y AndroidX Security Crypto.
- Es una app de un módulo y un paquete funcional principal. `FixiViewModel` instancia directamente `FixiClient`, guarda el estado en `StateFlow` y realiza llamadas Retrofit. La navegación es una `when` sobre sección/pantalla y `NavigationBar` propia; no usa Navigation Compose ni back stack. No hay Hilt, Room ni repositorios/casos de uso separados.
- La dependencia activa es el design system de Fixora. Los fuentes heredados todavía están en el árbol, incluidos antiguos adaptadores Firebase/Supabase y tests de Fixora; el Gradle excluye las carpetas legacy indicadas del código app. Firebase/Supabase no aparecen en las dependencias activas de esta app.
- El repositorio Fixora contiene licencia MIT; uso comercial está permitido bajo sus términos, conservando aviso de copyright/licencia. Revisar el archivo LICENSE en distribuciones derivadas.

### Evaluación

La arquitectura **es suficiente para continuar incrementalmente** y no justifica una migración completa a NIA. La base real es Fixora adaptada a Fixi, no una combinación arquitectónica con NIA. Riesgos: un ViewModel/archivo Compose grande, responsabilidades UI-red mezcladas, navegación sin back stack, manejo de concurrencia/cancelación frágil y pruebas contractuales insuficientes. Antes de ampliar módulos conviene extraer capa `data` con repositorios, dividir UI por feature, añadir navegación tipada/lifecycle-aware y pruebas, sin rehacer el cliente ni migrar automáticamente toda la estructura a NIA.

## C. Evidencia Git, APK y CI

| Comprobación | Resultado |
|---|---|
| Repositorio Fixi | [`fixi-android`](https://github.com/serviciosdigitalesmx/fixi-android) |
| Rama | [`codex/fixi-parity-implementation`](https://github.com/serviciosdigitalesmx/fixi-android/tree/codex/fixi-parity-implementation) |
| Commit | [`964bc22a8f1bf44325ccec0149cc602c71394392`](https://github.com/serviciosdigitalesmx/fixi-android/commit/964bc22a8f1bf44325ccec0149cc602c71394392) — `fix(android): accept absent reception checklist` |
| Remoto | `fixi` apunta al SHA exacto solicitado; `origin` es el upstream Fixora |
| Cambios locales | Ningún archivo tracked modificado. `artifacts/` está sin seguimiento y se preservó; no forma parte del commit |
| GitHub Actions | [`Android CI`, run 41619993006](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/41619993006): push, `completed / success`, SHA exacto |
| Artefacto CI | `fixi-android-debug`, 20,554,385 bytes, disponible al consultar; retención del workflow 7 días |
| APK local | `app/build/outputs/apk/debug/app-debug.apk`, paquete `mx.serviciosdigitalesmx.fixi`, versión `4.0.0`, compile/target SDK 35 |
| APK local tras rebuild | 21,079,861 bytes; SHA-256 `D9F38B367B436BA28087D397C87A7B4C57CB100350EFED13B764946CDBA52749` |

El workflow `.github/workflows/android-ci.yml` ejecuta `:app:assembleDebug` y `:app:testDebugUnitTest`, y sube el APK. El APK local se reconstruyó desde el SHA indicado. El artefacto de Actions está ligado a ese mismo SHA por el run. No se instaló el APK en Redmi.

## D. Funcionalidades Android

Interpretación: **Implementada** significa que existe un flujo/código Android; **Compila** que está incluida en la compilación debug; **API real** y **dispositivo** requieren una prueba observable contra esos entornos. En esta verificación todas las filas de flujo están sin prueba API real ni teléfono.

| Función | Implementada | Compila | API real | Dispositivo | Alcance/estado |
|---|---:|---:|---:|---:|---|
| Login, logout y restauración | Sí | Sí | No | No | Cliente JWT y refresh cookie; recuperación maneja mal errores transitorios (ver seguridad) |
| Cambio de taller | Sí | Sí | No | No | Solicita `auth/switch-shop`; limpieza/cambio de aislamiento pendiente de comprobar y corregir |
| Dashboard | Sí | Sí | No | No | `GET dashboard/summary`; cargas secuenciales |
| Órdenes: lista/tablero/detalle/historial/estado | Sí | Sí | No | No | Endpoints reales, tablero dinámico y transiciones ofrecidas por API; sin prueba runtime |
| Consulta y alta de clientes | Sí | Sí | No | No | `GET/POST customers`; solo primera página de 50 en las llamadas actuales |
| Registro de dispositivo | Parcial | Sí | No | No | `POST devices` dentro de recepción; no es un módulo CRUD independiente |
| Recepción / creación de orden | Parcial | Sí | No | No | Cliente + dispositivo + orden + checklist inicial; tres pasos de escritura separados |
| Protección contra duplicados | Parcial | Sí | No | No | `Idempotency-Key` para orden mientras la pantalla/proceso conserva UUID; `POST devices` sin clave |
| Checklist físico | Sí | Sí | No | No | GET/PUT y pantalla detalle; recepción inicial intenta guardar `powersOn` |
| Asignación de técnico | Sí | Sí | No | No | `GET users/assignable`, `PUT orders/{id}/plan`; conserva prioridad/fecha actuales |
| Notas internas | Sí | Sí | No | No | GET/POST notes, creación de nota desde detalle |
| Evidencia fotográfica | Parcial | Sí | No | No | Picker del sistema y multipart upload; sin cámara nativa, preview o descarga comprobados |
| Inventario | Parcial | Sí | No | No | Consulta/búsqueda de cantidades; sin movimiento/edición |

Endpoints declarados por Android (base `.../api/v1/`): `POST auth/login`, `auth/refresh`, `auth/logout`, `auth/switch-shop`, `GET auth/me`, `GET dashboard/summary`, `GET/POST customers`, `GET/POST devices`, `GET orders`, `GET orders/board`, `GET orders/{id}`, `GET orders/{id}/history`, `POST orders/{id}/status`, `PUT orders/{id}/plan`, `GET/PUT orders/{id}/checklist`, `GET/POST orders/{id}/notes`, `GET orders/{id}/attachments`, `POST orders/{id}/attachments/upload`, `GET inventory`, `GET users/assignable`.

Los contratos y rutas coinciden estáticamente con los controladores actuales de `D:\Projects\fixi-repairshop\backend\src\RepairShop.Api\Controllers` y `frontend/vercel.json`; esto **no** demuestra que el servidor desplegado esté accesible, que acepte una cuenta, ni que una escritura persista.

## E. Backend e integración

### URL, autenticación y contratos

- Gradle acepta la propiedad `FIXI4V_API_BASE_URL`, pero si no se pasa usa `https://fixi-monolith-web.vercel.app/api/v1/` (`app/build.gradle.kts`). `frontend/vercel.json` reescribe `/api/:path*` al API `https://api-fixi.serviciosdigitalesmx.online/fixi4/api/:path*`. Con el default, el APK apunta al despliegue productivo, no a un ambiente de integración.
- El backend tiene `[Route("api/v1/auth")]`, endpoints `login`, `refresh`, `logout`, `switch-shop` y `me`. El token de acceso vive en memoria y la refresh cookie `rs_refresh` se almacena en `EncryptedSharedPreferences`; el cliente envía `X-RS-Refresh: 1` para rutas con lectura de cookie/CSRF. OkHttp `Authenticator` intenta refrescar tras 401.
- Permisos servidor declarados: `StaffOnly`, `AdminOnly`, `OrdersManage`, `OrdersWork`, `Sales`, `InventoryManage`, `Reports`; las policies exigen usuario autenticado, claim `ShopId` y permiso derivado del rol. Controladores toman taller del contexto autenticado; Android no manda un `shopId` libre en cada consulta. La arquitectura del backend soporta aislamiento, pero no se probó fuga entre talleres.
- JSON usa envelope `data`, `ignoreUnknownKeys`; mapeos de request/response son compatibles a simple lectura estática para endpoints usados. El cliente de error solo parsea `ProblemDetails.detail` y pierde `errors` por campo.
- El filtro de idempotencia server-side conserva una respuesta 24 h por usuario/taller/método/ruta/clave, rechaza clave con body distinto y concurrencia. Es efectivo solo cuando se manda la cabecera: el filtro omite deduplicación si no está presente. El endpoint de órdenes tiene `[Idempotent]`; `DevicesController.POST` no.
- No se llamó a producción ni a DB. No existe URL/cuenta Fixi de integración acreditada en este entorno. Por ello no hay evidencia runtime de JWT/refresh, DTOs desplegados, permisos, persistencia, sincronización con Web, transacciones, idempotencia efectiva ni carga de archivos.

### Consistencia de estados

`RepairOrderStatus` actual enumera `Received`, `Diagnosing`, `InProgress`, `Ready`, `Delivered`, `Cancelled`, `WaitingParts`, `Testing`. La prueba Android de orden usa `Diagnosis`, `WaitingForParts`, `Repairing`; por ello esa prueba no demuestra contrato de estados vigente. La UI sí obtiene `allowedNextStatuses` del backend, lo que evita codificar transiciones en pantalla, pero el mapeo de enum/etiquetas merece test con un payload generado por contrato real.

## F. Seguridad, integridad y confiabilidad

| Severidad | Hallazgo y evidencia | Consecuencia |
|---|---|---|
| **Alta (P1)** | `FIXI4V_API_BASE_URL` cae por omisión a la URL web de producción; CI no pasa propiedad ni flavor de staging | APK debug permite dirigir login y escrituras a producción. No usar para pruebas de escritura hasta configurar backend de integración aislado y establecer una separación build variant/URL validada |
| **Alta (P1)** | `restoreSession()` atrapa `Throwable` y borra sesión; ver `FixiViewModel.kt` alrededor de líneas 239–252 | Timeout, falta de red o cancelación al abrir puede borrar refresh cookie y forzar nuevo login; borrar solo ante rechazo definitivo de sesión |
| **Alta (P1)** | `switchShop()` actualiza cuenta y limpia `selectedOrder`, pero mantiene órdenes, board, clientes, inventario, notas/checklist/evidencia en el estado | Datos del taller anterior pueden quedar visibles durante carga o error del taller nuevo. Limpiar estado tenant-scoped atómicamente al cambiar contexto y comprobar en dispositivo |
| **Alta (P1)** | Recepción llama `POST devices` y después `POST orders`; la clave de idempotencia de orden está en memoria. No hay idempotencia en DevicesController | Timeout tras guardar el equipo puede crear equipo duplicado al reintentar; fallo/cierre entre llamadas puede dejar equipo sin orden; reinicio puede crear nueva orden tras resultado ambiguo |
| **Media (P2)** | `android:allowBackup="true"` en manifest | La cookie está cifrada con Keystore, pero restaurar preferencias sin la clave del dispositivo puede dar fallo/inconsistencia; excluir datos de sesión del backup o deshabilitarlo |
| **Media (P2)** | `execute` y restore capturan `Throwable`; incluye `CancellationException` | Cancela trabajo de corrutina de forma incorrecta y puede presentar cancelación como error normal |
| **Media (P2)** | Clientes/órdenes/inventario se solicitan con `take=50`; no hay paginación UI/uso de `X-Total-Count`; recepción elige entre esos 50 clientes | Registros fuera de la primera página no son accesibles de manera confiable |
| **Media (P2)** | `openOrder` ejecuta detalle, historial, notas, evidencia, checklist y técnicos en secuencia | Latencia potencial es suma de hasta seis viajes de red; no medida |
| **Media (P2)** | Foto enviada como bytes del URI sin compresión previa visible; backend limita 16 MiB | Memoria y transferencia pueden ser altas; sin test con archivos/tamaños ni medición |
| **Media (P2)** | El error parsea `ProblemDetails.detail`, no `errors` de validación | Errores de formulario pueden quedar genéricos y dificultar corrección del usuario |

**No se encontró** credencial/tokens hardcodeados en los archivos activos inspeccionados; URL base sí está hardcodeada como default no secreto. La app no tiene permiso de cámara actualmente; selección de contenido usa picker del sistema. No se encontró evidencia de que servidor permita saltarse su autorización; no se verificó dinámicamente.

## G. Pruebas, Actions y ADB

### Resultado Gradle

Comando ejecutado (rebuild de tareas, con SDK configurado solo en el proceso):

```powershell
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
./gradlew.bat --no-daemon --rerun-tasks :app:assembleDebug :app:testDebugUnitTest
```

Resultado: **BUILD SUCCESSFUL**, 2m20s, 43 tareas ejecutadas. Advertencias Kotlin por `Icons.Rounded.Logout` y `Icons.Rounded.ListAlt` obsoletos; Android build-tools indicó que no pudo strippear `libandroidx.graphics.path.so` y la empaquetó.

JUnit XML reportó **3 pruebas, 3 aprobadas, 0 fallidas, 0 errores, 0 omitidas**. Las tres prueban deserialización de snippets escritos a mano para login/permisos, resumen dashboard y orden/transiciones, no HTTP, backend ni persistencia. La muestra de estados en test es inconsistente con el enum backend arriba documentado. No hay pruebas instrumentadas/UI/API de estos flujos ni medición de cobertura; cobertura **no medida**.

GitHub Actions para el SHA exacto: **aprobó**. CI es build + unit tests; no ejecuta emulador, login real, dispositivos, staging, aislamiento multi-tenant ni pruebas web.

### ADB / Redmi 13C

`adb` está instalado; `adb devices -l` devuelve solo el encabezado `List of devices attached`: no hay dispositivo autorizado conectado. Ninguna prueba en Redmi 13C, Android 15/HyperOS 2 se ejecutó. En este momento pueden repetirse compilación/tests; la validación de app necesita volver a conectar el teléfono y definir API/cuenta de integración.

Pasos para una nueva conexión (usa los valores **actuales mostrados por el teléfono**, no valores previos):

1. Conecta teléfono y PC a la misma red Wi‑Fi.
2. En Redmi, activa Opciones de desarrollador desde Ajustes > Acerca del teléfono > versión de SO/MIUI (Xiaomi documenta tocar repetidamente; en HyperOS, siete veces), luego Ajustes adicionales > Opciones de desarrollador > Depuración inalámbrica.
3. Activa “Depuración inalámbrica” y entra a “Vincular dispositivo con código”. En PowerShell ejecuta `adb pair <IP>:<PUERTO_DE_VINCULACIÓN>` e ingresa el código temporal que muestra el diálogo.
4. En la pantalla principal de depuración inalámbrica toma el puerto de conexión vigente y ejecuta `adb connect <IP>:<PUERTO_DE_CONEXIÓN>`; luego `adb devices -l`. El puerto de vinculación puede diferir del de conexión.
5. Instalar el APK debug en el dispositivo autorizado solo después de configurar una URL de integración segura: `adb install -r "app\build\outputs\apk\debug\app-debug.apk"`.

Referencias oficiales: [Android Debug Bridge](https://developer.android.com/tools/adb), [Xiaomi: opciones de desarrollador](https://www.mi.com/global/support/faq/details/KA-168765/), [Xiaomi: HyperOS](https://www.mi.com/global/support/faq/details/KA-503358/).

### Plan de validación Redmi y disponibilidad

| Paso | ¿Se puede hoy? | Precondición/evidencia esperada |
|---|---|---|
| Instalar/abrir e iniciar sesión | No en Redmi: desconectado | Reemparejar; API de integración y cuenta Fixi de prueba |
| Dashboard y órdenes | No contra servicio | Login; validar response real del taller de prueba |
| Crear cliente | No | Cuenta autorizada, taller de prueba y datos desechables aprobados |
| Crear dispositivo/orden | No | Idem; primero resolver ambiente productivo default y estrategia contra duplicados |
| Asignar técnico/checklist | No | Usuarios de prueba con roles/permisos adecuados |
| Cargar foto | No | API integración, orden de prueba, archivo inofensivo; verificar retorno y tamaño |
| Ver misma orden en Fixi Web | No | Backend común y sesión web de mismo taller; comparar código/estado/cliente |
| Cambiar taller/aislamiento | No | Cuenta con dos talleres de prueba y fixtures de datos diferenciables; comprobar que estado previo se limpia |

## H. Paridad funcional frente a Fixi Web y Samii

La web se contrastó desde `frontend/src/App.tsx`, rutas/componentes y `frontend/src/api/endpoints.ts`; los controladores son evidencia de contrato servidor. Para Samii se conserva el alcance visual previamente observado en el documento de paridad; no se inspeccionó aquí el APK/código Samii. **Existencia de endpoint no se cuenta como módulo Android.**

| Módulo | Fixi Web/backend | Android actual |
|---|---|---|
| Dashboard | Resumen, ingresos y reportes disponibles | Resumen básico conectado en código; sin prueba API |
| Clientes y equipos | Búsqueda, detalle, duplicados, CRUD, import/export; dispositivos CRUD | Cliente list/create y device create desde recepción solamente |
| Órdenes / recepción | CRUD, filtros, tablero, estados, historial, recepción | Lista, board, detalle, estados, historial y recepción básica; no verificado runtime |
| Diagnóstico / QA | Edición de orden, checklist QA y reglas backend | Descripción inicial y notas; diagnóstico editable y QA ausentes |
| Checklist/evidencias | Checklist, upload, adjuntos, firmas | Checklist físico y upload/listado metadata; sin firma, borrado, preview/descarga |
| Técnico y planificación | Asignables y plan de orden | Asignación; sin edición de prioridad/fecha en UI |
| Cotizaciones/autorizaciones | Contratos de cotización y decisión | Ausente |
| Llamadas/WhatsApp | No se constató contrato Android de llamada; backend tiene preview/envío/log de mensajes, provider depende de configuración | Ausente (sin enlaces de llamada ni mensajería) |
| Inventario | CRUD, ajustes, compatibilidad, import/export | Solo lectura |
| Proveedores/compras/transferencias | Controladores Purchasing/Transfers y UI web | Ausente |
| Gastos | No se localizó controller dedicado a gastos; caja/movimientos existe y no equivale a gastos | Ausente; requiere definir contrato de backend si producto exige gastos independientes |
| Ventas/POS, pagos, saldos, caja | APIs sales, payments, cash, invoice/fiscal, UI web | Ausente |
| Reportes | `ReportsController`, endpoints revenue/margins/repair-times/quotes/top-issues/technicians/warranty/feedback/inventory | Ausente; algunas métricas agregadas del dashboard solamente |
| Tickets/comprobantes/documentos | PDFs de recepción/etiqueta/cotización/garantía/pagos y factura | Ausente |
| Garantías | reclamaciones y reportes/documento de warranty | Ausente |
| Usuarios/roles | usuarios/settings/invitaciones/permisos en API/web | No hay administración; solo usa permisos de sesión y cambio de taller |
| Sucursales/configuración | `settings/branches`, settings, integraciones, plantillas | Solo puede cambiar al taller permitido por sesión; administración ausente |
| Notificaciones | Outbox/API de notifications y mensajes; entrega externa puede depender de provider | Ausente; no se verificó push ni infraestructura Android |
| Cierre del día | API de caja incluye sesión actual, cierre y reporte | Ausente |

Así, paridad con Fixi Web está lejos: Android cubre una fracción del flujo de órdenes e inventario, y no cubre flujo financiero/administrativo. La cobertura competitiva observada de Samii requiere al menos terminar recepción/diagnóstico/QA/cotización/autorización, mensajería, POS/caja, compras y reportes con contratos existentes, y acordar con backend el módulo de gastos si es requisito.

## I. Rendimiento

No se ejecutó benchmark, profiling ni medición de memoria/red. No reporto métricas. Riesgos estáticos confirmados: llamadas seriales al abrir orden, recorte de resultados a 50 sin paginación visible, carga de bytes de archivo sin compresión visible, y un único archivo de UI principal con múltiples pantallas/estados. Son hipótesis de costo/latencia que deben medirse en emulador y Redmi antes de llamarlas defectos observados. No se encontró operación de red explícita sobre hilo principal (Retrofit suspend en llamadas desde corrutinas); no se midió inicio, recomposición, navegación ni memoria.

## J. Plan concreto para continuar

1. **Cerrar primero el bloque de seguridad/ambiente y agregar pruebas:** flavors/debug config separada para test, eliminar default de producción o exigir propiedad; probar URL HTTPS y validar el build config. Cambiar restauración para preservar cookie en errores de red y limpiar estado tenant-scoped de forma atómica al cambiar taller. Asegurar cancelación de coroutines y política de backup de sesión. Criterio: tests unitarios para errores 401 vs timeout, cambio entre dos talleres sin datos residuales, y build no productivo rechazado si no tiene URL explícita.
2. **Garantizar integridad de recepción:** usar API de integración y cuentas de prueba; persistir clave de orden hasta resolución inequívoca; resolver paso de creación de dispositivo (idempotencia backend o endpoint atómico si se autoriza cambio futuro), reanudar operación ambigua y mostrar estado parcial recuperable. Criterio: timeout simulado entre device/order y retry no duplica equipo ni orden, y mismo registro aparece en web del taller de prueba.
3. **Prueba de extremo a extremo en Redmi:** login/refresh, dashboard, alta cliente, recepción con checklist, técnico, nota, foto, consulta en web, cambio de sucursal; capturar IDs/códigos y corroborar responses y UI sin usar producción.
4. **Completar ciclo de reparación:** diagnóstico editable, QA, piezas/reservas, cotización, autorización, transiciones, firma/documentos. Contratos de backend identificados; mapear DTO/permissions y agregar prueba contract/API por caso.
5. **Finanzas y administración:** pagos/saldos/POS/caja/cierre, tickets/facturas, compras/proveedores/transferencias, reportes, garantías, usuarios/sucursales/config/notificaciones. No inventar endpoints; priorizar por decisión de producto y usar contratos existentes. Gastos independientes requiere contrato real o confirmación de que movimiento de caja satisface la regla.
6. **Mantenibilidad y rendimiento:** extraer repositorios por feature y UI a archivos, navegación con back stack, carga paralela de lecturas independientes con cancelación correcta, paginación, compresión/resolución de evidencia. Añadir test de UI/API, luego medir startup/scroll/latencia/memoria en emulador y Redmi.

### Criterios mínimos para afirmar recepción funcional probada

Con build variant contra API de integración y dos identidades/tenants de prueba: login con refresh válido; crear cliente, equipo y orden; guardar checklist y asignación; verificar respuesta/IDs y estado; abrir Fixi Web con el mismo taller y confirmar la orden persistida; repetir retry ante timeout y comprobar ausencia de duplicados; cambiar taller y comprobar que listas, detalle, evidencia e inventario anteriores ya no se muestran. Nada de esto se ejecutó en esta revisión.

## Respuestas obligatorias

1. **¿Fixora, NIA o combinación?** Fixora como base inicial y design system heredado; app adaptada a Fixi. NIA no está integrado.
2. **¿Arquitectura adecuada sin reconstrucción?** Sí, para continuar; requiere refactor incremental de fronteras de datos/UI, navegación y tests. No recomiendo reescribir a NIA.
3. **¿Qué está terminado y verificado?** Verificado: compilación APK y tres tests JSON estáticos, más CI verde del commit. Funcionalidad API/device terminada y comprobada: ninguna. Los flujos enumerados están implementados en código y compilan, con alcance parcial indicado.
4. **¿Recepción hoy y verla en Fixi Web?** No se ha probado. Está implementado el flujo Android, pero el ambiente default es producción, no hay cuenta/entorno de integración Fixi confirmados ni dispositivo conectado. No afirmar que la operación completa funciona.
5. **¿Riesgos principales?** APK debug a producción por default; restauración borra sesión ante error transitorio; cambio de taller conserva estado de otro tenant; device/order no es una unidad idempotente; backup habilitado; tests no validan estados actuales; paginación/latencia/foto con riesgos estáticos no medidos.
6. **¿Qué falta para paridad?** CRUD completo de clientes/equipos, diagnóstico, QA, piezas, cotizaciones/autorizaciones, mensajes/WhatsApp, fotos completas/firmas/documentos, inventario de escritura, proveedores/compras/transferencias, POS/pagos/saldos/caja/cierre, reportes, garantías, usuarios/permisos, configuración/sucursales y notificaciones. Gastos no tiene controller independiente localizado.
7. **¿Siguiente bloque y pruebas?** Primero seguridad de sesión/tenant y configuración de ambiente; luego integridad de recepción. Probar con API de integración y dos talleres de prueba: unit tests de errores/cancelación, test de cambio de tenant, idempotencia/timeout device-order, API end-to-end y evidencia cruzada en Fixi Web; finalmente instalación y recorrido en Redmi por ADB. Requiere URL y cuentas de prueba, más volver a emparejar el Redmi.

## Addendum: hardening y CI de integración (2026-11-03)

Este addendum registra el trabajo posterior en `codex/fixi-android-ci-hardening`; las secciones anteriores describen fielmente el commit auditado `964bc22` y no deben leerse como estado del código nuevo.

- Se separó la URL del APK `debug` (fallback local `http://10.0.2.2:8080/api/v1/`), la variante `integration` (propiedad `FIXI4V_INTEGRATION_API_BASE_URL`) y `release` (propiedad `FIXI4V_PRODUCTION_API_BASE_URL`, preserva el host productivo anterior). Gradle valida el prefijo de ruta, HTTPS remoto y rechaza los hosts productivos de Fixi en variantes no productivas.
- En la verificación local, `:app:verifyDebugApiTarget`, `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:verifyIntegrationApiTarget`, `:app:assembleIntegration`, `:app:assembleIntegrationAndroidTest` y `:app:compileIntegrationAndroidTestKotlin` terminaron correctamente. Los reportes XML contienen **8 pruebas unitarias aprobadas, 0 fallidas**. Se comprobó además que apuntar debug a `fixi-monolith-web.vercel.app` provoca el fallo explícito esperado.
- APK local: `app/build/outputs/apk/debug/app-debug.apk`; SHA-256 `80C278E655249B6AF985B557216BECCC702389460250460ED1F8126A91B12773`. Es un APK debug para API local; no se instaló en dispositivo físico.
- Se corrigió la restauración para conservar la cookie cifrada ante IOException, timeout y HTTP distinto de 401. El rechazo definitivo HTTP 401 limpia la sesión. La prueba unitaria cubre la clasificación; la restauración tras recrear Activity está en el test instrumentado y aún requiere ejecutar CI.
- El cambio de sucursal cancela solicitudes anteriores, avanza un epoch, limpia estado tenant-scoped antes de la petición y descarta resultados viejos. Nuevas pruebas unitarias cubren el epoch, el borrado de estado, errores de refresh y decisiones seguras de reintento.
- La recepción persiste el borrador en preferencias cifradas, reutiliza la clave backend de idempotencia de órdenes durante las 24 horas contractuales y evita repetir el POST de dispositivo cuando el resultado es incierto. RepairShop no aplica idempotencia a `POST /devices`; una respuesta perdida deja el flujo bloqueado para reconciliación. **No existe garantía de idempotencia extremo a extremo todavía.** No se modificó RepairShop ni su esquema.
- Se añadieron workflows de CI Android y de integración efímera. El segundo fija RepairShop en `2fbeb90ef0c7dd613307b54dd94b7f37af47a841`, ejecuta su suite existente contra PostgreSQL temporal, levanta el API ASP.NET real en otra base temporal y prepara una prueba Compose en emulador API 35. La prueba cubre cuenta de test, cliente, dispositivo, orden, checklist, nota, foto, asignación, sucursal y restauración. Mientras el job no termine exitosamente, está **implementado y compilado**, pero no probado contra API real ni emulador.
- URL de Actions, SHA publicado y resultado de los workflows: pendientes de publicación/ejecución al escribir este addendum. No se probó Fixi Web en navegador; persistencia compartida y visualización web siguen sin confirmación.
# Actualización de entrega Android · 2026-11-06

Esta actualización complementa la auditoría fechada 2026-11-03; los resultados previos no deben tratarse como el estado actual.

- Rama Android: `codex/fixi-android-ci-hardening`; último commit al actualizar esta nota: `1169976` (verificar el SHA completo en GitHub).
- Debug usa el destino local del emulador por defecto; la variante `integration` también usa el servicio efímero local de CI. Release conserva el API HTTPS de producción y ahora exige firma antes de compilarse.
- CI construye el APK release firmado únicamente en pushes a la rama confiable. El almacén y contraseñas están en GitHub Actions Secrets; no forman parte del repositorio. Certificado SHA-256: `7F:6B:96:8C:1B:A1:1C:A9:65:62:EE:51:38:90:CD:BB:00:09:5A:47:C2:D9:F7:DE:E0:6A:EE:B8:89:AE:AC:C8`.
- Android adopta la organización de seis destinos observada en SAMI (Inicio, Reportes, Órdenes, Catálogos, Notificaciones y Configuración). Notificaciones y lectura de configuración se conectan a contratos verificados de RepairShop. Esto describe implementación; la comprobación funcional instrumentada corre en GitHub Actions.
- Verificación local: `:app:verifyDebugApiTarget`, `:app:assembleDebug`, `:app:testDebugUnitTest` y compilación de pruebas instrumentadas completaron correctamente. Las pruebas unitarias disponibles son 10/10 (5 de contratos JSON y 5 de sesión/aislamiento). No equivalen a una prueba de recepción.
- En Android 15, la ejecución `42243918660` invocó el `OnClick` nativo de Compose; RepairShop registró `POST /devices` **201**, `POST /orders` **201**, `GET /orders/{id}` **200** y `GET /orders/{id}/checklist` **200**. La prueba corroboró el pedido por cliente, sucursal y dispositivo y la orden seleccionada en la UI. Por ello, **recepción quedó verificada contra el API efímero**. El test integral siguió y falló después porque “Agregar nota interna” estaba en una fila todavía no compuesta de `LazyColumn`; se agregó etiqueta de lista y desplazamiento dirigido para continuar notas/evidencias/asignación.
- Esa ejecución también aprobó **31/31** pruebas de RepairShop. La ruta de toque físico `performClick()` de este emulador sigue sin disparar el callback aunque el nodo expone `OnClick`; la acción semántica real sí entra al callback, persiste y recupera la orden. No se afirma prueba física.
- La ejecución `42246488020` avanzó además con `POST /orders/{id}/notes` **200**, `POST /orders/{id}/attachments/upload` **200** y `GET /orders/{id}/attachments` **200**. Se detuvo luego porque la consulta `Órdenes` encontraba dos nodos (título de pantalla y pestaña inferior), no por una respuesta de Fixi. Se añadieron etiquetas estables a las seis pestañas y el test ahora selecciona el destino por etiqueta. Asignación de técnico y cambio/aislamiento de sucursal aún no están verificados por esa corrida.
- La inspección del APK público y publicación en la web quedan condicionadas a tener un release firmado generado por CI. No se debe distribuir el APK debug.

## Addendum — verificación final 843444e (2026-11-06)

Esta ejecución posterior sustituye los pendientes anteriores sobre CI e integración. Rama `codex/fixi-android-ci-hardening`, commit `843444e2551d383a30943f37bda0d3eb0ce94fa8`.

- [Android CI 42288724800](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42288724800): exitoso. Debug y release compilados; 10/10 pruebas unitarias; validación de rechazo del endpoint productivo en debug.
- [RepairShop Integration and Android Emulator 42288724812](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42288724812): exitoso. RepairShop/PostgreSQL efímeros 31/31; test instrumentado Android 15 1/1, cero fallos y omisiones.
- Recepción real probada: cliente, dispositivo, orden y recuperación HTTP 201/200; checklist, nota y foto guardados y leídos; `PUT /orders/{id}/plan` guardó técnico y la API devolvió la orden actualizada. La segunda orden reutilizó el dispositivo. El cambio de sucursal no mostró órdenes de la sucursal anterior; relanzar Activity restauró sesión cifrada.
- APK release de CI (4.0.1, code 2) instalada mediante `adb install -r` en Redmi 13C. Se abrieron Inicio, Órdenes y tablero. SHA-256: `59505F1DD8C84BF328864A34B2AC5C062F49B8B45704B99CD2499F701E39BA27`.
- El E2E usa RepairShop real sobre PostgreSQL efímero, no producción. La instalación física comprueba arranque y navegación; no valida cámara física, mensajería externa ni todos los módulos administrativos/financieros.
