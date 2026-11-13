# FIXI Android V5 — entrega del rediseño de interfaz

**Origen:** volcado textual `Texto pegado(20261113-040325).txt` suministrado por el usuario, no un checkout Git verificado.
**Alcance real:** diseño centralizado y rediseño de las interfaces Compose del flujo operativo FIXI, además de adaptar las superficies heredadas de cliente y personal. Todo el código de dominio y conectividad permanece en su lugar.

## Sistemas intervenidos

- Login / splash y dashboard de operaciones
- Lista y tablero de órdenes, detalle, recepción en tres pasos
- Clientes, expedientes, inventario, catálogos, notificaciones y preferencias
- Punto de venta, caja, compras, reportes y módulos de paridad: estructura de páginas, identidad y encabezados; los formularios y contratos permanecen funcionalmente iguales
- Pantallas secundarias de cliente (catálogo, reserva, seguimiento, cobro, historial y perfil) y personal (órdenes, reportes, técnicos, inventario) a través de tokens, encabezados y superficies compartidos

## No incluido / por verificar

- **Sin compilación del APK:** el volcado no incluye el binario `gradle-wrapper.jar`, imágenes, tipografías ni otros recursos `res/` y tampoco es una rama Git comprobada.
- Se requieren un proyecto completo y dependencias Gradle para pruebas y captura de pantallas reales.
- El paquete es código fuente para integrar y revisar, no evidencia de una app visualmente terminada en un emulador o Redmi.
- No se cambió backend, esquemas, reglas de acceso, permisos ni producción.

## Integración sin rediseñar

1. Identificar repo y SHA activo y **comparar** con los archivos incluidos.
2. Aplicar el parche sólo en rutas compatibles; resolver conflictos de versiones conservando lógica actual. No sobreescribir un archivo moderno automáticamente.
3. Compilar en Android SDK con las tareas CI existentes.
4. Ejecutar pruebas del flujo real (incluidas pruebas de interfaz y paridad), corregir regresiones y tomar capturas claras/oscuras de todas las rutas.
5. Entregar cambios para revisión y no desplegar producción sin aprobación.

## Tokens

Paleta de la landing: primario `#25D2D9`, fondo `#F8FAFC`, texto `#0F172A`, secundario `#475569`, borde `#E2E8F0`.
