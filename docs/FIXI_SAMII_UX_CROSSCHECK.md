# Cruce de experiencia Android: Fixi y Samii

Fecha: 2026-11-06. Fixi inspeccionado: `3f821e87cf959926dfda3752f77de633c819b8e5`, rama `codex/fixi-android-ci-hardening`.

## Conclusión

La entrega actual no alcanza la experiencia operativa observada en Samii. Fixi dispone de código para numerosas operaciones, pero las presenta mediante formularios y listas con poca jerarquía y recorridos interrumpidos. La similitud de las seis entradas de navegación no demuestra equivalencia de producto.

El problema requiere reorganizar la presentación y los recorridos existentes. Este cruce no justifica cambiar el backend ni migrar la arquitectura a NIA.

## Evidencia y límites

- Redmi conectado por ADB, modelo `23100RN82L`. Paquetes instalados: `com.samiimobile` y `mx.serviciosdigitalesmx.fixi`.
- Se recorrió Samii en la sesión existente: Inicio, Órdenes, detalle de una orden existente, selector de creación, primer paso de Nueva Orden, Catálogos, Reportes y Configuración. No se guardaron registros ni se enviaron mensajes, pagos o cierres.
- En Fixi se verificó visualmente el acceso instalado. Sus pantallas posteriores se contrastaron con el código activo, sin autenticar una cuenta durante este recorrido. Las observaciones estáticas se indican como tales.
- Las capturas y jerarquías nuevas están en `artifacts/`, con sufijos `-live`. No se incluyen en Git automáticamente porque contienen información de la sesión.
- Varias capturas antiguas (`samii-ordenes.png`, `samii-catalogos.png`, `samii-configuracion.png`) muestran Inicio pese a sus nombres. No sirven como evidencia de esas secciones. La matriz histórica también describe una implementación Android anterior; no se usa para afirmar ausencias actuales.
- Ver una pantalla de Samii no demuestra que su operación de guardado funcione. No se midieron tiempos de tarea, rendimiento ni tasas de error.

## Comparación específica

| Área | Samii observado en Redmi | Fixi actual | Consecuencia y corrección recomendada |
|---|---|---|---|
| Acceso | No se revisó su login: ya tenía sesión. | Captura actual: teclado abierto, botón de acceso fuera del área visible. `FixiLogin` usa `Column` centrada sin scroll. | Resolver adaptación a teclado/pantallas pequeñas, tipos de teclado, acciones IME, mostrar contraseña y errores junto al campo. No atribuir superioridad al login de Samii sin verlo. |
| Inicio | Nombre del negocio, fecha, saludo; estados Por asignar/En proceso/Por entregar; ventas, finalizados y Cerrar Día. | Código: saludo, métricas de órdenes/atrasadas/listas/cotizaciones/stock; búsqueda y hasta cinco órdenes. Métricas sin acción de filtro; sin CTA de recepción en Inicio. | Dar prioridad al trabajo pendiente y a Recibir equipo. Hacer operables los indicadores y conservar las métricas reales de RepairShop. No equiparar sus estados con los de Samii sin validar la correspondencia. |
| Navegación | Seis destinos: Inicio, Reportes, Órdenes, Catálogos, Notificaciones y Configuración. | Ya usa los mismos seis destinos. Pantallas se seleccionan mediante condiciones de estado en `Fixi4VApp`. | Copiar nombres no resolvió los recorridos. Revisar jerarquía, retorno, conservación de contexto y anchura de etiquetas. La barra de Samii también trunca etiquetas; no conviene reproducir ese defecto. |
| Tablero | Carriles horizontales por estado, contador, filtro; tarjetas con folio, cliente, modelo, técnico, importe, selector de estado y Ver; botón flotante +. | Código: lista predeterminada y opción Tablero; las columnas del backend se apilan verticalmente. Crear se representa con una llave inglesa en la barra superior. | Tablero móvil con estados accesibles, tarjetas consistentes y CTA explícito de recepción. Conservar transiciones y permisos del servidor. |
| Crear | + abre opciones Orden de Reparación/Nueva Venta. Nueva Orden muestra pasos Dispositivo, Cliente y Confirmar, búsqueda de modelo y Agregar nuevo dispositivo. Solo se inspeccionó el primer paso. | `ReceiveOrderScreen` lista los clientes cargados antes de marca/modelo/falla/notas. Sin buscador local en esa pantalla ni alta de cliente dentro del flujo. Si no hay clientes, pide salir a Clientes. | Recepción guiada, buscar/crear cliente dentro del recorrido, selección de equipo, revisión final y confirmación persistida. No inferir soporte de múltiples dispositivos por orden en RepairShop a partir de Samii. |
| Detalle | Cabecera con folio/fecha, tarjeta de estado con progreso, equipo, cliente y acciones Llamar/WhatsApp, detalles; acción Cambiar Estado fija abajo. | Código: texto inicial y una sola `LazyColumn` para edición, garantías, cotizaciones, pagos, estados, recepción, QA, evidencias, notas, asignación e historial. | Resumen visible y secciones accesibles por pestañas o entradas: trabajo técnico, finanzas, evidencias e historial. Acción principal contextual, sin desplegar todos los formularios de entrada. |
| Técnico | En el detalle aparece dentro de Detalles, antes del resumen financiero. | En código, asignación aparece después de evidencias/notas, debajo del encabezado Historial. | Reubicar en el resumen operativo. Actualmente la organización dificulta encontrarla. |
| Fotos | No se abrió su sección fotográfica en este recorrido. | Código: tomar/elegir foto; adjuntos mostrados como tarjetas de texto con nombre/fecha, sin imagen previa ni acción de apertura en esa lista. | Galería con miniaturas y apertura protegida. Diferencia demostrada de Fixi; comparación fotográfica de Samii pendiente. |
| Catálogos | Entradas visibles: Inventario, Proveedores, Servicios, Usuarios y Permisos, Gastos y Clientes. | Código: Clientes, Inventario y una entrada conjunta Ventas, caja y compras. | Dar entradas claras a operaciones ya existentes. Servicios, gastos y administración requieren verificar implementación/contratos antes de ofrecer acciones. |
| Reportes | Hoy/Semana/Mes; ingresos totales, órdenes completadas y ticket promedio; secciones Resumen/Ingresos/Gastos. | Código: últimos 30 días fijos; importes y movimientos en texto, tiempos de reparación y estadísticas de cotizaciones. | Filtros de período, tarjetas legibles y presentación apropiada para cada dato. Fixi ya tiene reportes; sería incorrecto declararlos ausentes. |
| Configuración | Mi Negocio, Impuestos, Políticas y plantillas; formulario visible y acceso a membresía. No se guardó ningún cambio. | Código: lectura de datos/monedas/zona/garantía/mensajería, cambio de taller y logout; indica que edición administrativa completa no está disponible. | Agrupar configuración por tareas y añadir edición solo donde exista contrato y permiso real. |

## Archivos que explican la diferencia

`app/src/main/java/com/techfix/app/fixi/Fixi4VApp.kt`:

- Líneas 67–84: selección de pantallas por estado.
- Línea 88: `FixiLogin`, formulario centrado sin scroll.
- Línea 115: `WorkshopHome`.
- Línea 175: `OrdersScreen`, tablero vertical y CTA por icono.
- Línea 218: `ReceiveOrderScreen`, clientes y formulario en una lista.
- Línea 259: `MoreScreen`, combina POS/caja/compras/reportes por banderas.
- Línea 713: `CatalogsScreen`.
- Línea 786: `WorkshopSettingsScreen`, configuración de lectura.
- Línea 824: `FixiBottomBar`, seis destinos.
- Líneas 866–1130: `OrderDetail`, acumulación de áreas operativas.

Capturas nuevas, revisadas visualmente: `artifacts/samii-orders-live.png`, `samii-detail-live.png`, `samii-reception-form-live.png`, `fixi-comparison-live.png`. Jerarquías adicionales contrastadas: `samii-catalogs-live.xml`, `samii-reports-live.xml`, `samii-settings-live.xml`. La captura `samii-comparison-live.png` incluye una superposición transitoria del sistema; para el contenido de Inicio se contrastó también su XML y la captura histórica `samii-home-final.png`.

## Orden de corrección

### Indispensable

1. Acceso usable con teclado y tamaño del Redmi. Aceptación: campos, error y acción de acceso alcanzables al escribir; captura y prueba en dispositivo.
2. Inicio y Órdenes: recepción visible, estados reconocibles y filtros; tarjetas con jerarquía consistente. Aceptación: abrir una orden por estado, volver conservando contexto y comenzar recepción desde un acceso explícito.
3. Recepción guiada, alta/búsqueda de cliente dentro del flujo, resumen y confirmación recuperable. Aceptación: crear cliente/equipo/orden contra integración, recuperar asociaciones por API y mostrar el folio en Android; comprobar interrupciones sin duplicación. La mejora visual no resuelve por sí sola las limitaciones de idempotencia del backend.
4. Detalle por áreas, técnico cerca del estado y acción principal persistente. Aceptación: encontrar asignación, checklist, fotos y pagos sin recorrer formularios ajenos; permisos y persistencia comprobados.

### Mejora competitiva

5. Evidencias visuales protegidas; reportes por períodos; accesos individuales a caja, POS y compras; formularios con teclados y validación adecuados.
6. Consistencia visual de componentes, espacios, tipografía, colores semánticos, formatos de moneda/fecha y acciones. Verificar claro/oscuro, tamaño de fuente y controles táctiles en el Redmi.

### Posterior o condicionado

7. Administración completa, servicios, gastos dedicados, estados configurables y capacidades adicionales: completar cruce de contratos antes de exponerlas. No inventar funciones ni asumir que los modelos de Samii y RepairShop son equivalentes.

## Resultado de esta revisión

Se produjo un cruce real de organización y experiencia, con navegación de lectura en Samii y revisión del código vigente de Fixi. No se cambió código funcional, no se publicó otra APK y no se ejecutaron pruebas de integración nuevas. La aplicación instalada sigue siendo la misma. La prioridad es corregir los recorridos de acceso, órdenes, recepción y detalle antes de ampliar módulos.
