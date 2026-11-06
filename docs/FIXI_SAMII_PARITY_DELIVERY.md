# Paridad de operación con Samii — entrega incremental

Fecha: 2026-11-06. Rama: `codex/fixi-android-ci-hardening`.

## Alcance real

El objetivo es paridad de recorridos y capacidades, además de presentación. Esta entrega no certifica paridad completa. La referencia visual directa está en `FIXI_SAMII_UX_CROSSCHECK.md`; corresponde al Samii instalado en el Redmi, sin suponer que todas sus acciones de guardado fueron probadas.

Código de esta entrega: desde `ed9e466` hasta `843444e2551d383a30943f37bda0d3eb0ce94fa8`. Versión Android: 4.0.1, versionCode 2. Conserva la firma de publicación configurada anteriormente.

## Cambios implementados

- Acceso desplazable y adaptable al teclado, teclado de correo, acción IME y mostrar/ocultar contraseña.
- Inicio con recepción visible, métricas reales operables, trabajo activo, ingresos de hoy por moneda cuando vienen en el contrato y accesos por permiso a venta/caja.
- Tablero con carriles horizontales por estados reales del backend; listas por carril y tarjetas con cliente, equipo, técnico, saldo y atraso. Se conserva vista de lista y carga adicional.
- Recepción Cliente → Equipo → Confirmar. Búsqueda de clientes contra API, alta de cliente dentro del flujo y selección automática tras guardar.
- Selección de equipos existentes del cliente o alta de uno nuevo. Reutilizar equipo conserva su ID; no debe enviar otra creación de dispositivo.
- Borrador cifrado al avanzar/retroceder; se conservan controles existentes de recepción parcial, incertidumbre e idempotencia. Se bloquea cambio de cliente/equipo cuando comienza un envío vinculado al dispositivo.
- Detalle separado en Resumen, Trabajo, Cobros, Fotos e Historial. Asignación técnica cerca del resumen; notas/checklist/QA en Trabajo; cotizaciones/pagos en Cobros.
- Vista previa fotográfica y apertura en diálogo. Descarga por `GET /api/v1/files/{id}` con el cliente autenticado existente; el servidor aplica pertenencia al taller. No se reutilizan URLs públicas ni se reenvía el token a hosts de adjuntos externos. Lectura limitada a 16 MiB y decodificación reducida a 1600 píxeles; sin caché persistente de imágenes.
- Entradas directas a compras, POS y caja en Catálogos, sujetas a permisos reales.
- Reportes de últimas 24 horas, 7 y 30 días mediante parámetros reales `from`/`to`. Son ventanas móviles, no cierres contables ni días calendario del taller.

## Contratos empleados

Se reutilizan contratos declarados en `FixiApi.kt`: autenticación/contexto, dashboard, clientes, dispositivos, órdenes/tablero/checklist/plan/notas, cotizaciones/pagos/documentos, inventario, compras, caja, POS, reportes y configuración de lectura. El único método REST nuevo en esta entrega es `storedFile`, basado en `backend/src/RepairShop.Api/Controllers/FilesController.cs`.

Para reutilización: `GET devices?customerId=...` → elegir ID real → `POST orders` con ese ID y la clave de idempotencia existente. Para equipo nuevo se conserva `POST devices` antes de `POST orders`. No se cambiaron controladores, servicios, contratos ni esquema del backend.

## Verificación preparada

La prueba `FixiApiWorkflowTest.signupLoginCustomerReceptionPersistenceAndShopIsolation` ahora recorre:

1. Alta temporal mediante backend real y login Compose.
2. Consulta de inicio, notificaciones y configuración.
3. Alta de cliente desde la propia recepción y consulta posterior por API.
4. Equipo/falla/revisión; retroceso y avance conservando captura.
5. Pulsación de confirmación por `performClick`, creación y recuperación de equipo/orden/checklist reales.
6. Nota interna y consulta por API.
7. Carga multipart de imagen de prueba y descarga/visualización autenticada.
8. Asignación técnica y recuperación del estado persistido.
9. Segunda recepción con equipo existente, consulta de nueva orden y verificación de que no aumentó el número de equipos.
10. Cambio de taller y restauración de sesión.

La imagen creada para la prueba es un archivo de entrada de prueba en el entorno efímero, no una sustitución de la API ni un archivo comercial. PostgreSQL y RepairShop son reales; la mensajería externa del entorno continúa deshabilitada/simulada por su configuración previa, por lo que no se acredita entrega de mensajes.

El emulador Android 15 se configura a 720×1600 y densidad 320; esto no reproduce todo el hardware o HyperOS del Redmi. Capturas de etapas reales se publican dentro de `integration-test-reports/ui-evidence`. No se capturan contraseñas.

Se descubrieron diez pruebas unitarias en los reportes actuales (cinco en `ApiContractTest` y cinco en `SessionAndTenantSafetyTest`). La prueba de limpieza de taller también exige vaciar búsqueda/editor/paso de recepción. Una prueba E2E larga contiene múltiples comprobaciones; no se debe contar cada comprobación como una prueba independiente.

## Trabajo restante para paridad completa

| Área | Estado de esta entrega | Falta |
|---|---|---|
| Acceso, inicio, tablero, recepción y detalle | Cambios implementados, validación CI en curso | Revisar capturas, corregir fallos y contrastar tareas en Redmi. |
| Clientes y equipos | Consulta/alta/edición existentes; alta integrada y reutilización añadidas | Completar búsquedas/paginación y casos de duplicados de cliente, importación/administración según alcance móvil. |
| Fotos | Preview autenticado añadido; carga existente | Selección/cámara física, rotación, imágenes grandes y errores de descarga; la prueba de multipart no acredita el selector físico. |
| Cotizaciones, pagos, POS y caja | Operaciones existentes conservadas y reubicadas | Pruebas E2E dedicadas de cobro, permisos, cierre, comprobantes y fallas. No se declaran aprobadas por compilar. |
| Inventario/proveedores/compras | Consulta y operaciones parciales existentes; accesos mejorados | CRUD administrativo y flujos de compra que el cliente aún no expone; validación de mercancía/stock. |
| Reportes | Períodos móviles y reportes existentes | Ampliar categorías y comparar resultados por moneda/zonas horarias, exportaciones y permisos. |
| Usuarios/permisos/sucursales | Cambio de taller existente | Administración Android completa: contratos backend existen, pantallas/pruebas pendientes. |
| Configuración/plantillas | Lectura de configuración existente | Edición administrativa y plantillas, respaldadas por contratos pero todavía pendientes en Android. |
| Gastos dedicados/servicios/estados y checklist configurables | Sin contrato equivalente verificado | Definir capacidades de backend faltantes antes de implementar UI; no equiparar movimiento de caja con gasto ni inventario con catálogo de servicios. |
| Notificaciones | Outbox REST existente | No acredita notificaciones push. No hay infraestructura push compatible verificada en esta revisión. |
| Garantías/documentos | Código existente conservado | Completar E2E de reingreso, límites de garantía, consulta/compartición y permisos. |

La correspondencia de estados y permisos viene de RepairShop. No se deben copiar reglas internas ni nombres de estados de Samii como reglas de negocio de Fixi.

## Resultados

Primera ejecución completa, commit `1ce8076`:

- [Android CI 42277246476](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42277246476): aprobado; diez pruebas unitarias, cero fallos/errores/omisiones y APK firmada generado.
- [Integración 42277246257](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42277246257): 31/31 pruebas de backend aprobadas; una prueba instrumentada ejecutada y fallida. Falló al localizar «Sí» fuera del área compuesta de la lista, antes del envío de recepción. Se corrigió la búsqueda desplazando el contenedor LazyColumn hasta el nodo; se conservan la interacción y todas las comprobaciones de persistencia.
- La captura al terminar mostraba el launcher porque Gradle ya había desinstalado la app. La nueva recogida conserva capturas por etapa en una carpeta del runner que sobrevive a la desinstalación.

Segunda ejecución, commit `bb0e07a`:

- [Android CI 42279147456](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42279147456): aprobado, 10/10 unitarias, APK firmada generado.
- [Integración 42279147443](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42279147443): 31/31 de backend; una prueba Android fallida antes del formulario de recepción. La prueba intentaba buscar el editor mientras la consulta de clientes todavía estaba en curso; ahora espera `receivingOrder` y comprueba que se abrió. También se separaron los comandos de `UiAutomation.executeShellCommand`, que no interpreta `&&` como un shell interactivo.

Ejecuciones históricas antes de la corrección final:

- [Android CI 42280941105](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42280941105).
- [Integración 42280941119](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42280941119).

Las ejecuciones canceladas por sustitución no se cuentan como aprobadas. Los detalles de los fallos de prueba anteriores se conservaron en sus reportes: el último de ellos mostró que “Resumen” quedaba desplazado fuera del carrusel horizontal después de abrir Fotos.

## Validación final

Commit verificado: `843444e2551d383a30943f37bda0d3eb0ce94fa8`, rama `codex/fixi-android-ci-hardening`.

- [Android CI 42288724800](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42288724800): exitoso. Compiló APK debug y release firmada, aprobó las 10 pruebas unitarias y rechazó la URL de producción para debug.
- [RepairShop Integration and Android Emulator 42288724812](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42288724812): exitoso. RepairShop real con PostgreSQL efímero: 31/31 pruebas. Android 15 instrumentado: 1/1 prueba larga aprobada, 0 fallidas y 0 omitidas (54.599 s de caso de prueba).
- La prueba instrumentada creó el usuario de integración y autenticó desde Compose; creó cliente (`POST /customers` 201), dispositivo (`POST /devices` 201), orden (`POST /orders` 201), y recuperó la orden y checklist por API. Registró y recuperó nota; cargó fotografía multipart y leyó evidencias; asignó técnico con `PUT /orders/{id}/plan` 200 y recuperó la orden. La segunda recepción reutilizó el mismo dispositivo y creó otra orden; la cantidad de dispositivos permaneció igual. Cambió a otra sucursal, verificó que la orden previa no aparecía y relanzó la Activity para comprobar restauración de sesión.
- Los registros del backend temporal muestran los códigos HTTP de creación y consulta; las aserciones también comparan IDs, cliente, taller/sucursal y estado persistido. Esto es prueba de integración del backend temporal, no escritura en producción.
- El emulador generó capturas en `integration-test-reports/ui-evidence`: inicio, confirmación de recepción, orden creada y fotografía autenticada.
- APK firmada descargada del artefacto `fixi-android-release` de Android CI. SHA-256: `59505F1DD8C84BF328864A34B2AC5C062F49B8B45704B99CD2499F701E39BA27`. Se instaló con `adb install -r` en el Redmi 13C conectado (`versionName 4.0.1`, `versionCode 2`); abrió Inicio y se revisaron Órdenes y el tablero. La instalación conservó el almacenamiento previo. La prueba del emulador y la verificación física se reportan por separado.
- Los textos de la navegación inferior se compactaron para que los seis destinos sean legibles en el Redmi; las descripciones accesibles conservan los nombres completos.

Los enlaces de Actions contienen los artefactos `fixi-android-release`, `fixi-android-debug-local-api`, `integration-test-reports` y `backend-integration-test-results`. No se publicó una release de Android ni se hizo merge a principal. Tras la autorización del usuario, el commit web `13621171b1567213b193757018361be62ec135e4` se publicó en `codex/fixi-repairshop`; Vercel deployment `dpl_Hcdy4SaDX6kjLeeqpfW6jTgPC8Nz` terminó `READY` en producción. El dominio público `https://fixi-monolith-web.vercel.app/login` incluye el botón de descarga. `GET /downloads/fixi-android.apk` respondió 200 con tipo `application/vnd.android.package-archive`, 15,252,945 bytes y `Content-Disposition: attachment`. El archivo descargado coincide con el artefacto Android release (SHA-256 arriba). No se modificó el backend ni la base de datos.

La paridad total con Samii sigue pendiente. Continúan pendientes los módulos y alcances enumerados en “Trabajo restante para paridad completa”, incluyendo administración/edición completa, notificaciones push, gastos dedicados y recorridos E2E financieros adicionales. La validación final no demuestra flujos físicos de cámara, mensajería externa ni todos los módulos administrativos.
