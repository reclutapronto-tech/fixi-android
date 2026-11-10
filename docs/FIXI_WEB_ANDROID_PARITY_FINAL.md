# Fixi Web ↔ Android: evidencia de paridad operativa

Fecha: 2026-11-10. Backend fijado: `serviciosdigitalesmx/fixi-repairshop-v4@fe71cf4f11676a4548d0dbd368e3cba8af3684a5`.
Android comprobado: `169dba214fcea42dcc125a42517f4fe890864d5b`.

## Resultado comprobado

[RepairShop Integration and Android Emulator — run 42888770627](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42888770627): PASS.

- Checkout privado y contraste de 130 rutas con controllers reales: PASS. El acceso existente funciona; no fue necesario reconfigurar el token.
- Integración backend sobre PostgreSQL 16 efímero: **38 ejecutadas, 38 aprobadas, 0 fallidas** (`repairshop-integration.trx`).
- API RepairShop real iniciada y accesible desde el emulador mediante `http://10.0.2.2:8080/api/v1/`.
- APK de integración y APK instrumentado: compilados.
- Android 15 / API 35 / x86_64: **1 test instrumentado, 0 fallos, 0 errores, 0 omitidos**, 59.86 s de suite según XML JUnit.
- Test: `FixiApiWorkflowTest.signupLoginCustomerReceptionPersistenceAndShopIsolation`.

La app y el test usan RepairShop y PostgreSQL reales. No se introdujeron mocks, FakeApi, tests omitidos ni relajaciones de asserts. Los proveedores externos de correo/WhatsApp del entorno efímero permanecen configurados como Simulated; este E2E no acredita entrega externa de mensajes.

## Causa raíz y corrección

El [run 42844312838](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42844312838) arrancó correctamente el emulador y completó recepción, nota y foto autenticada. Falló después al esperar 30 segundos por el texto `Sin asignar` tras volver a la pestaña de detalle. La tarjeta de asignación pertenece a una `LazyColumn`; fuera del viewport su nodo todavía no está compuesto. Esperar más tiempo no desplaza la lista.

La corrección desplaza `order_detail_list` con `performScrollToNode(hasTestTag("order_technician_picker"))` y pulsa el selector por su tag existente. Conserva la elección del técnico y el assert que vuelve a leer `assignedTechnicianId` desde la API real. El mismo recorrido ahora termina con PASS.

El workflow publica XML, HTML y demás resultados completos, logcat sin filtro y cuatro capturas del flujo. Conserva el código de salida de Gradle durante la recogida de evidencia y no usa `continue-on-error` ni `|| true`.


### Segunda manifestación detectada en los checks del PR

El push del head documental pasó en el run 42891354755, pero el [run de PR 42891409246](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42891409246) detectó otra interacción con el mismo defecto: `FixiApiWorkflowTest.kt:115`, `performScrollTo()` no encontró `receive_order_submit`. El XML prueba que el CTA de confirmación aún no estaba compuesto; no fue un fallo de red ni de inicio del emulador.

Se corrigieron las interacciones restantes de recepción y foto para desplazar primero su LazyColumn mediante `performScrollToNode`; el helper devuelve el mismo nodo para ejecutar el click/input original. La transición a confirmación espera explícitamente `receptionStep == 2` y fin de busy. Se conserva `performScrollTo()` en login, cuyo contenedor no es lazy. Los asserts de habilitación, valores de borrador, persistencia, asignación y aislamiento no cambian. Los resultados del head final y del merge se consultan en los [checks del PR #4](https://github.com/serviciosdigitalesmx/fixi-android/pull/4/checks) y en [Actions de main](https://github.com/serviciosdigitalesmx/fixi-android/actions?query=branch%3Amain).

## Paridad ejercitada por este E2E

| Operación | Comprobación ejecutada | Alcance |
|---|---|---|
| Registro y login | Alta temporal real y login mediante Compose | Admin, taller temporal MX |
| Sesión restaurada | Nueva Activity/ViewModel restaura correo desde refresh cifrado | Sesión real |
| Inicio | Pantalla de órdenes abiertas después del login | Carga inicial |
| Avisos y configuración | Lectura del outbox sin error y nombre real del taller | Lectura, sin entrega de mensajes |
| Cliente | Alta por Compose y lectura posterior de API | Nombre persistido |
| Recepción | Cliente, dispositivo, falla y checklist desde Compose | Retroceso/avance conserva borrador |
| Persistencia | API confirma orden, cliente, dispositivo, shopId y powersOn | PostgreSQL real |
| Nota interna | Alta desde Compose y lectura posterior por API | Misma orden |
| Foto autenticada | Multipart por cliente Android real, listado, apertura en UI | Cuatro capturas de evidencia del flujo |
| Asignación | Selección desde Compose y lectura de assignedTechnicianId | Usuario Admin del taller |
| Reutilización de equipo | Segunda recepción con dispositivo existente | Sin duplicación de dispositivo; falla persistida |
| Cambio de sucursal | Alta de sucursal real, actualización y selección desde UI | Sucursal vacía; orden anterior ausente de UI |

Estas operaciones son `IMPLEMENTADO_Y_PROBADO` exclusivamente para el alcance descrito. La ausencia de la orden en la segunda sucursal no sustituye una prueba de denegación HTTP 403 entre tenants.

## Android CI y release

[Android CI — run 42888770416](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42888770416): PASS: **21/21 unit tests, 0 fallos, 0 errores, 0 omitidos**, lint, APK debug, rechazo del host productivo para debug y release firmada. `apksigner verify --verbose` terminó con `Verifies` y firma APK v2 válida.

La release se compila en la rama de cierre y en main con los secrets de firma existentes. `verifyReleaseApiTarget`, `assembleRelease` y `apksigner verify --verbose` deben aprobar antes de declarar válida la release. Ningún secreto ni keystore se publica como artefacto. El APK release apunta al endpoint HTTPS de producción; el E2E usa la variante integration y su API efímera. No se ejecutan escrituras contra producción para esta validación.

## Límites de la paridad demostrada

Los 15 grupos del inventario previo no equivalen a 15 recorridos E2E completos. El catálogo de 130 rutas tiene contraste estático; ese contraste no acredita persistencia, permisos efectivos ni experiencia nativa de cada acción.

Siguen sin cobertura funcional completa en este test:

- Tech, Reception y Cashier, sus acciones permitidas y las denegaciones HTTP 403.
- Edición/estados/historial completos, diagnóstico y QA, firmas, secretos de desbloqueo, garantías, partes y reservas.
- Cotizaciones, autorizaciones, pagos y comprobantes de recepción/cotización/garantía/pago.
- POS, caja, devoluciones, anulaciones y documentos comerciales mexicanos.
- Inventario, ajustes, proveedores, compras, transferencias e importación/exportación.
- Administración de usuarios/roles/accesos, auditoría y configuración/integraciones completas.
- Reportes y exportaciones, suscripción y fiscalidad por país.
- Reflejo visual simultáneo en Fixi Web; este run verifica el backend compartido y Android.

Varias operaciones avanzadas siguen expuestas mediante el editor compartido de `ParityCatalog.kt` / `ParityController.kt`, con campos JSON; faltan recorridos nativos específicos. No se declara paridad total ni cierre de todas las funciones para producción basándose únicamente en este E2E.

El seguimiento público, aprobaciones y pagos públicos, webhooks y recuperación/verificación públicas quedan fuera del alcance de la app interna. ARCA es condicional a Argentina; México utiliza documentos comerciales en MXN. No se reactivaron dependencias legacy de Firebase, Supabase, CameraX o Coil.

## Artefactos y trazabilidad

En el run de integración: `integration-test-reports` contiene TRX, XML JUnit, HTML, log de API, logcat y capturas `01-inicio`, `02-confirmar-recepcion`, `03-orden-creada`, `04-foto-autenticada`. El APK de integración está en `fixi-android-integration-ephemeral`. Android CI publica reportes unitarios/lint, APK debug y, al aprobar firma, `fixi-android-release`.

El índice Git del worktree local está fuera del workspace autorizado y no se pudo escribir. Los cambios revisados se publicaron mediante la API Git de GitHub con padre explícito y actualización no forzada; los archivos locales preexistentes se conservaron. Para crear main se usó la base remota `codex/fixi4v-android@02bebb4cbc3b5694fea3c785608687f8348288ed`, ancestro de esta rama; el remoto no tenía main. La integración se realiza mediante PR y se exige verificar los workflows del commit posterior al merge.

Release validada: [fixi-android-release](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42888770416/artifacts/13798127334). Reportes E2E: [integration-test-reports](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42888770627/artifacts/13797379715).
