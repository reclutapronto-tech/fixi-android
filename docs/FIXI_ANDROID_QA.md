# QA automatizado de Fixi Android

## Ejecutar sin teléfono

Desde la raíz del repositorio, con Python 3.10+ y `gh auth login` configurado:

```powershell
python scripts/run_android_qa.py --ref main
```

Un comando lanza los dos workflows existentes, espera hasta 65 minutos y descarga
sus reportes. Genera `artifacts/qa-<fecha-UTC>/summary.md`, `summary.json`, `runs.json`
y las evidencias originales. Retorna 0 si ambos workflows terminaron correctamente
y existen resultados Android y backend; 1 ante fallos o evidencia incompleta; 2 ante
un bloqueo de herramientas, red o timeout. No hace commit, push, instalación ni despliegue.

Para retomar ejecuciones sin duplicarlas:

```powershell
python scripts/run_android_qa.py --runs <id-android-ci> <id-integracion>
```

Se verifica que ambos runs correspondan al mismo commit y a los workflows esperados.
El código local sin publicar no forma parte de las pruebas remotas. `--ref` permite
seleccionar una rama publicada. Los artefactos pueden caducar según la retención de CI.

## Qué verifica cada nivel

| Nivel | Comprobación | Evidencia |
|---|---|---|
| Android CI | Unitarias del cliente Fixi, lint, compilación y rechazo de producción en debug | JUnit, lint y APK debug |
| RepairShop | Suite de integración real con PostgreSQL temporal | TRX |
| Android 15 | Recorrido Compose contra la API temporal: login, dashboard, avisos, configuración, cliente, recepción, dispositivo, checklist, recuperación de orden, nota, evidencia, técnico, reutilización de dispositivo, cambio de taller y restauración | JUnit instrumentado, capturas y Logcat |
| Regresión local nueva | Patrón de parámetros de rutas ejecutado en el motor regex de Android | `ParityPathAndroidTest`, al publicar y ejecutar la rama que lo contiene |

El recorrido existente es un test instrumentado con varias verificaciones, no una
prueba independiente por cada módulo. La subida de evidencia usa el cliente Android;
no demuestra por sí sola todo el selector de fotografías del sistema.

## Aislamiento

La integración usa el backend RepairShop verdadero y PostgreSQL efímero. La variante
`.integration` apunta a `10.0.2.2:8080/api/v1/` dentro del emulador. Los workflows validan
el host y rechazan producción para debug/integration. No se usan cuentas comerciales.
Las notificaciones externas están simuladas solo como auxiliares del entorno temporal;
esto no acredita envío real de WhatsApp o correo. Los artefactos se conservan localmente
y no deben publicarse como una release comercial.

## Suite operativa ampliada

`FixiOperationsQaTest` usa cuentas independientes por caso y controles Compose reales.
Los datos iniciales se preparan por API; las acciones bajo prueba se ejecutan en la UI.
Cada escritura se comprueba con una consulta independiente al backend.

| Caso | Recorrido |
|---|---|
| customerAndDeviceEditsPersistCancellationDoesNotAndOwnedRecordsCanBeDeleted | Edición/cancelación de cliente, edición de equipo y eliminación de registros propios sin órdenes |
| inventorySupplierAndPurchaseLifecyclePersistsStock | Alta/edición de artículo, compatibilidad, proveedor, compra, recepción y cancelación con existencias comprobadas |
| nativeCashAndPosSaleRefundDocumentAndClosing | Apertura, ingreso, gasto, venta desde POS, devolución, comprobante PDF y cierre |
| usersBranchesSettingsAndTemplatesPersistAndCancelSafely | Sucursal, personal, rol/accesos, edición de configuración y plantilla, cancelación de confirmación |
| everyParameterlessReadAndSpreadsheetExportUsesTheRealUi | Consultas autorizadas sin parámetros obligatorios del catálogo y exportaciones XLSX |
| quotePaymentQualityDeliveryAndWarrantyDocuments | Cotización, aprobación, reparación, QA, pago, entrega y documentos de garantía |
| transfersMoveStockBetweenAuthorizedBranchesAndCancellationRestoresIt | Envío, cancelación y recepción de stock en sucursal destino con cambio de contexto real |
| lightAndDarkAppearanceRemainReadableAndNavigationAccessible | Preferencias claro/oscuro, captura y tamaño de objetivos táctiles de navegación |
| requiredFieldsAndCrossTenantAccessAreRejected | Rechazo de formulario vacío, acceso cruzado y permisos de técnico en servidor |

Un caso añadido o compilado no está aprobado hasta que aparezca como `passed` en el
JUnit del run correspondiente. `qa-operations.jsonl` identifica las operaciones
recorridas sin incluir payloads ni credenciales. El reporte solo las marca aprobadas
si el escenario completo también aprobó.

## Límites y dependencias externas

Capturas y verificaciones de tamaño no equivalen a comparación visual automática
contra un diseño aprobado. No se ha medido porcentaje de cobertura. La consulta de un
endpoint no acredita todos sus estados, roles ni operaciones de escritura.

Cobros externos de Mercado Pago, facturación fiscal con certificados, entrega real
de WhatsApp/correo y notificaciones push requieren entornos sandbox e infraestructura
compatibles. No se ejecutan usando producción ni se sustituyen por mocks para darles
un resultado aprobado. Los providers simulados auxiliares del backend temporal solo
permiten verificar almacenamiento de la intención de envío.

El Redmi físico es complementario: no participa en este comando. La regresión del
motor regex sí fue ejecutada y aprobada en Android 15 en el commit `322286b`.
Ese resultado no acredita automáticamente las ampliaciones posteriores.

## Comprobaciones locales del código sin publicar

```powershell
$env:ANDROID_HOME = 'D:\Android\Sdk'
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleIntegrationAndroidTest
```

Esto no ejecuta la API ni las pruebas instrumentadas. Los resultados locales y remotos
deben informarse por separado cuando el árbol local contenga cambios.
