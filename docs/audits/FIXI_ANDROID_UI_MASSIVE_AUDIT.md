# Auditoría masiva de UI/UX de Fixi Android

Fecha: 2026-11-07
Rama de trabajo: `codex/fixi-android-massive-ui-redesign`
Base inspeccionada: `7b62e58c09c679cc2b52e7a47e2c08a40441ff81`

## Arquitectura y alcance

La aplicación operativa es Android nativo con Kotlin, Jetpack Compose y Material 3. El módulo ejecutado es `:app`; `MainActivity` llama a `Fixi4VApp`, que recoge `FixiUiState` desde `FixiViewModel`. Ese ViewModel invoca `FixiClient` y los contratos REST de RepairShop. Las pantallas de taller están principalmente en `fixi/Fixi4VApp.kt` y `fixi/WorkshopExperience.kt`. No hay migración a Now in Android en esta ruta de ejecución. Se conserva esa separación y el trabajo se limita a presentación, navegación y preferencias visuales locales.

El sistema de diseño compartido está en `core/designsystem/`: `Theme.kt`, `Color.kt`, `ExtendedColors.kt`, `Spacing.kt` y `Type.kt`. Usa Material 3, tipografía Inter local, escala de espacio de 4/8/16/24/32 dp y formas Material. Antes de este cambio el esquema principal era violeta, y `FixoraTheme` solo exponía el modo oscuro del sistema. No se encontraron dependencias nuevas necesarias para la propuesta de UI.

## Inventario de las 19 capturas

Los PNG disponibles en `tmp/pdfs/render-01.png` a `render-19.png` se revisaron visualmente en conjunto y se cruzaron con los composables reales. La carpeta `tmp/` es material de referencia preexistente y permanece fuera del commit.

| # | Vista de referencia | Composable/archivo | Datos y acciones existentes | Problema visible / ajuste previsto | Riesgo de regresión |
|---|---|---|---|---|---|
| 1 | Inicio | `WorkshopOverview`, `WorkshopExperience.kt` | Resumen, órdenes, ingresos, stock y cambio de taller desde `FixiViewModel` | Métricas similares a bloques grandes; mejorar contraste y jerarquía conservando datos | Permisos de acceso a métricas y acciones |
| 2 | Lista de órdenes | `WorkshopOrders`, `WorkshopExperience.kt` | Búsqueda, paginación, refresh, lista y tablero | Tarjetas muestran texto operativo redundante y ocupan altura; compactarlas | Mantener paginación y evento de apertura |
| 3 | Resumen de orden | `OrderDetail` sección 0, `Fixi4VApp.kt` | Cliente, equipo, falla, saldo, técnico, comprobantes y edición autorizada | Resumen y acciones sin jerarquía clara | Edición requiere `orders.manage` |
| 4 | Trabajo y checklist | `OrderDetail` sección 1, `ChecklistChoice` | Diagnóstico, estado, técnico y checklist del contrato | Opciones con botones equivalentes no comunican triestado | Preservar `null` distinto de `false` |
| 5 | Cotizaciones y pagos | `OrderDetail` sección 2 | Operaciones existentes expuestas por ViewModel/RepairShop | Apartado fragmentado en pestaña horizontal | Mantener contratos, validaciones y permisos |
| 6 | Historial | `OrderDetail` sección 4 | Eventos de estado y autor/fecha si están presentes | Se oculta tras desplazamiento horizontal de tabs | Mantener carga del historial |
| 7 | Evidencias | `OrderDetail` sección 3 y `EvidencePreview.kt` | Carga y consulta protegida de archivos, cámara/selector | Acción y contenido compiten con navegación horizontal | No exponer URLs privadas ni datos de archivos |
| 8 | Catálogos | `CatalogsScreen`, `Fixi4VApp.kt` | Enlaces a clientes, inventario y áreas operativas | La superficie visual no diferencia bien grupos funcionales | Respetar permisos de cada destino |
| 9 | Clientes | `CustomersScreen`, `CustomerDetailScreen` | Consulta/búsqueda y operaciones de cliente disponibles | Listado y detalle con densidad visual dispar | Mantener búsqueda/selección real |
| 10 | Inventario | `InventoryScreen` | Inventario leído del backend | La información secundaria ocupa espacio similar al dato principal | Conservar alcance de solo lectura actual |
| 11 | Proveedores y compras | `MoreScreen` (`purchasingVisible`) | Compras expuestas por el ViewModel y API | Pantalla de operación con jerarquía uniforme | No ampliar la capacidad del backend |
| 12 | Punto de venta | `MoreScreen` (`posVisible`) | Catálogo/venta y reglas de caja del servidor | Estado de caja necesita una alerta visual legible | Cobros y reglas siguen del lado servidor |
| 13 | Reportes | `MoreScreen` (`reportsVisible`) | Reportes del taller y divisas del API | Acceso directo ocupa navegación primaria | Ubicar en menú secundario sin perder ruta |
| 14 | Avisos | `NotificationsScreen` | Cola, estado, reintento y cancelación permitida | Mensajes largos y metadatos con igual peso visual | Mantener estados/acciones y permisos reales |
| 15 | Configuración | `WorkshopSettingsScreen` | Datos de configuración y talleres autorizados | Ajustes del taller mezclados con preferencias de app | Separar preferencias locales de datos de API |
| 16 | Tablero por estado | `WorkshopOrders` en modo tablero | Columnas/status del backend y apertura de orden | Tarjetas tan densas como las de lista; compactar y conservar tablero alternativo | No cambiar agrupación de servidor |
| 17 | Recepción: cliente | `WorkshopReception`, paso 0 | Buscar/registrar cliente y selección | Progreso y jerarquía del formulario | Preservar tags, validaciones y callbacks |
| 18 | Recepción: equipo/falla | `WorkshopReception`, paso 1 | Equipo existente/nuevo, falla, notas y estado físico | Formulario extenso sin progreso visible y con scroll | No bloquear teclado ni selección existente |
| 19 | Caja | `MoreScreen` (`cashVisible`) | Apertura/cierre y resumen del servidor | Acciones sensibles requieren lectura clara | Mantener confirmaciones y reglas de caja |

## Hallazgos transversales

1. La paleta violeta era global; cambiar tokens puede afectar login y pantallas de clientes además del taller. Se preservan tonos semánticos de éxito, advertencia y error separados de las identidades de marca.
2. La barra inferior tenía seis destinos, incluido Reportes y Ajustes. El diseño solicitado admite cuatro destinos primarios, con esos dos dentro de “Más”; clientes e inventario siguen disponibles desde Catálogos.
3. El detalle de orden usaba cinco pestañas de desplazamiento horizontal. En teléfono compacto algunas secciones quedaban fuera de la primera vista.
4. La tarjeta de orden incluía falla y técnico junto con folio, equipo, cliente y saldo. Se puede mostrar el resumen decisivo y abrir el detalle para los campos completos.
5. El checklist ya modelaba tres estados (`null`, `true`, `false`), pero visualmente no distinguía de forma sólida “Sin revisar” de “No”.
6. Recepción ya conserva pasos, validación, etiquetas de prueba, controles de teclado y petición real. El indicador puede reforzarse sin tocar lógica de negocio.
7. Las pantallas reales usan `FixiViewModel`; las preferencias de tema son locales al dispositivo y no se presentan como configuración remota del taller.

## Plan de implementación

- Reutilizar `FixoraTheme`, tipografía, formas y tokens; incorporar tres marcas con tonos claro/oscuro y selector local persistente.
- Cambiar navegación inferior a Inicio, Órdenes, Catálogo y Avisos; conservar Reportes y Configuración en menú secundario y mantener los tags de navegación comprobables.
- Mejorar métricas del dashboard, tarjetas de lista/tablero, controles de checklist y progreso de recepción.
- Reemplazar tabs deslizables del detalle por accesos envueltos en dos filas, manteniendo las cinco secciones y sus índices de prueba.
- No cambiar endpoints, ViewModels, clientes HTTP ni modelos.

## Criterios de verificación

- `:app:assembleDebug`, `:app:testDebugUnitTest` y `:app:lintDebug`.
- Revisar cambios para confirmar que ningún PNG de `tmp/` o configuración sensible entra al commit.
- La prueba instrumentada existente usa RepairShop y requiere variables y entorno efímero; si no se ejecuta localmente, reportarla como pendiente en vez de inferir éxito por compilación.
- Validación visual en dispositivo/emulador solo se reporta si se ejecuta después del cambio.
