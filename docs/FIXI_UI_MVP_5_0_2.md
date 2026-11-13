# Fixi Android 5.0.2 — candidato de interfaz

Estado: implementación local. No publicado en producción, no instalado después de la instrucción de desconexión. La revisión visual final y el QA de este candidato siguen pendientes.

## Identidad y origen

- Color de marca: `#25D2D9`, conservado para superficies de acción. Los textos emplean la tinta accesible del tema.
- Logo: copia sin modificar de `apps/web-public/public/brand/fixi-logo.jpg` del checkout existente de la landing.
- SHA-256 del original y de la copia Android: `BB8C7785C5B2CD78920843BE2F860FE5CB1244F61ECAD503942D8EB4BAF7111C`.
- El manifiesto usa iconos adaptativos con el original; el encabezado, acceso y pie de Más usan el mismo recurso. Se eliminó la F genérica del encabezado.
- Se eliminaron los tonos petróleo añadidos al resumen y se alinearon los colores de arranque Android con la paleta Compose.

## Composición implementada

| Pantalla | Cambio respecto al código previo |
|---|---|
| Inicio | Marca, saludo sin encabezado duplicado del taller, resumen aqua, métricas horizontales con icono, órdenes antes de las acciones rápidas |
| Órdenes | Búsqueda antes del selector lista/tablero, botón circular de alta, márgenes compactos |
| Tablero | Columnas estrechas con superficies por estado, conservando estados e información de la API |
| Detalle | Hitos del flujo, fichas separadas de equipo y contacto, acciones de llamada/WhatsApp, técnico/prioridad/fecha y resumen financiero con importes reales |
| Recepción | Encabezado y pasos compactos; confirmación separada en cliente, equipo, falla y encendido; se mantienen campos, validaciones y callbacks existentes |
| Clientes | Lista compacta con iniciales y acción de alta en el encabezado |
| Catálogo | Acceso directo al inventario real, búsqueda, disponibilidad y precio cuando existe; accesos a clientes y compras |
| Reportes | Totales separados por moneda, movimientos en tarjetas, indicadores de reparaciones y cotizaciones respaldados por los contratos existentes |
| Más | Filas con icono y descripción breve, accesos operativos conservados, identidad y versión visible |
| Navegación | Inicio, Órdenes, Catálogo, Reportes, Más; Avisos accesible desde la campana de inicio |

## Límites que no se deben confundir con diseño terminado

- No se afirma igualdad visual con todas las referencias. Falta comparar este APK en pantallas reales antes de aceptar el diseño.
- No se agregaron fotografías, importes, conteos ni tendencias de ejemplo.
- No se inventó una gráfica global de órdenes ni una pantalla global de cobros a partir de datos parciales. Los reportes actuales conservan sus agregados reales.
- Se conservaron los módulos administrativos existentes; sus formularios avanzados no se consideran réplicas visuales de las referencias.
- Las preferencias de apariencia existentes no se sobrescriben. La referencia clara deberá revisarse en modo claro, además de comprobar el tema oscuro posteriormente.

## Verificación y restricciones vigentes

- Compilar el candidato no equivale a aprobar su apariencia ni funcionamiento.
- La suite de 11 escenarios aprobada antes de estos cambios no valida este candidato.
- La corrida posterior del rediseño fue interrumpida por petición del propietario; no se considera aprobada.
- No ejecutar nuevas pruebas hasta completar la revisión de la interfaz solicitada.
- ADB desconectado y servidor detenido. No volver a conectar, instalar ni operar el Redmi hasta indicación expresa.
- No hacer push que dispare workflows, ni actualizar la landing o publicar este APK como release validada mientras esos pasos sigan pendientes.

## Cierre pendiente

1. Comparar capturas del candidato con las referencias, con la densidad y escala de texto documentadas.
2. Corregir diferencias visuales detectadas antes de reanudar QA.
3. Reanudar pruebas funcionales cuando se cumpla la condición visual del propietario.
4. Generar release con la firma oficial y distribuir únicamente después de la validación correspondiente.
