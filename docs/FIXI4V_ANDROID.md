# Fixi 4V Android

## Estado

Fixora se mantiene como proyecto Android separado y su cliente visible fue sustituido por una aplicación de taller nativa conectada al API V4. El backend sigue siendo la única fuente de verdad; no se añadió servidor, almacenamiento de negocio ni autenticación alterna.

## Integración conectada

- Inicio/cierre de sesión Fixi, restauración con refresh token rotativo y renovación automática ante 401.
- JWT de acceso solo en memoria. La cookie `rs_refresh` se guarda con AndroidX Security Crypto (clave respaldada por Android Keystore); la app envía `X-RS-Refresh` en los endpoints que lo exigen.
- Identidad, rol, lista de talleres/sucursales accesibles y permisos salen de `/auth/me` y del token; el cambio de sucursal usa `/auth/switch-shop`.
- Dashboard real, lista y tablero de órdenes por columnas dinámicas, búsqueda, detalle, historial y transición de estado. Para `Tech`, la cola/tablero usan `mine=true` y el contador usa `myOpenOrders`.
- Directorio móvil de clientes con búsqueda y alta real mediante `GET /customers` y `POST /customers`; alta visible solo con `orders.manage`.
- Recepción de equipos: selecciona un cliente existente, crea dispositivo y orden con `Idempotency-Key`, y captura los nueve controles físicos, bloqueo en nube, batería y observaciones en el checklist real. Si el guardado inicial falla tras crear la orden, la orden se conserva y el error se informa; no se repite automáticamente la creación.
- Consulta y búsqueda real de inventario por nombre/SKU, con existencia disponible/reservada y señal de stock bajo. Sin movimientos ni edición hasta conectar y proteger las acciones de escritura.
- Detalle de orden carga técnicos asignables del taller y guarda la asignación real. Prioridad y fecha prometida se conservan; sus controles móviles siguen pendientes.
- Detalle de orden lista notas y adjuntos reales, permite agregar una nota interna y subir imágenes con el selector nativo, sujeto a `orders.work` y al límite de 16 MB del backend. No se ha probado contra una cuenta/API de integración.
- Las operaciones de estado se muestran según `orders.work`/`sales`; el backend mantiene la autorización final y el ámbito `shopId` del token.
- Tema Material 3 claro/oscuro del sistema y estados básicos de carga, vacío y error.

## Endpoints verificados en ASP.NET Core

El cliente Android release usa directamente `https://api-fixi.serviciosdigitalesmx.online/fixi4/api/v1/`, evitando una dependencia de resolución DNS del host del frontend. `frontend/vercel.json` también reescribe `/api/*` desde la web a `https://api-fixi.serviciosdigitalesmx.online/fixi4/api/*`. Los controladores declaran rutas `api/v1/...`.

| Método | Ruta | Uso |
|---|---|---|
| POST | `/auth/login` | Credenciales; devuelve access JWT y fija cookie HttpOnly rotativa |
| POST | `/auth/refresh` | Cookie + `X-RS-Refresh`; rota la sesión |
| POST | `/auth/logout` | Revoca refresh cookie + `X-RS-Refresh` |
| GET | `/auth/me` | Usuario, talleres y permisos actuales |
| POST | `/auth/switch-shop` | Cambia taller permitido; requiere cookie + encabezado CSRF |
| GET | `/dashboard/summary` | Indicadores operativos del taller |
| GET | `/orders?onlyOpen=true&skip=0&take=50` | Cola paginada; agrega `mine=true` para rol `Tech` |
| GET | `/orders/{id}` | Detalle de orden |
| GET | `/orders/{id}/history` | Trazabilidad de estados |
| POST | `/orders/{id}/status` | Avanza estado según la máquina de estados del backend |
| POST multipart | `/orders/{orderId}/attachments/upload` | API real identificada para evidencia; cliente listo, UI aún pendiente |

Las respuestas JSON se mapean desde `ApiResponse<T>.data`; errores usan Problem Details. No se consultó ni modificó el servicio desplegado durante este trabajo.

## Pendiente

| Módulo | Estado / dependencia |
|---|---|
| Clientes | Directorio y alta Android conectados; detalle 360, edición, duplicados, paginación y pruebas integradas pendientes |
| Recepción y dispositivos | Alta inicial cliente→equipo→orden y checklist de encendido conectados; editar/consultar equipos, checklist completo, asignación, fotos y firma pendientes |
| Diagnóstico, técnicos y asignación | Asignar/quitar responsable ya conectado; edición de prioridad/fecha y notas/diagnóstico pendientes, sin entidad separada de técnicos |
| Evidencia fotográfica | Carga desde galería y listado de archivos conectados; captura de cámara, vista previa/descarga y prueba con servicio real pendientes |
| Inventario/movimientos | Consulta Android real; alta/edición, ajustes idempotentes, historial y escaneo por código pendientes |
| Proveedores/compras | `PurchasingController` real, condicionado por permiso y módulo de suscripción; falta UI |
| Gastos | No se identificó controlador de gastos separado; no se simula |
| Documentos PDF | Rutas reales en `OrdersController`; falta descarga/compartir nativo |
| Reportes | `ReportsController`/dashboard; falta experiencia de informes |
| Usuarios, roles, sucursales/configuración | `UsersController` y `SettingsController`; falta UI administrativa completa |
| Notificaciones | Backend tiene `NotificationsController`/outbox; falta registro/recepción Android |
| Pago de clientes | No hay pago simulado en Android. Pagos de órdenes tienen endpoints reales; UI pendiente |

No hay módulo Android de registro público habilitado. La app requiere una cuenta de taller existente. El API de archivos devuelve recursos con bearer o URL firmada temporal; el cliente no ha implementado descarga todavía.

## Compilar

Requiere Android SDK 35 y JDK 17 o superior. En PowerShell:

```powershell
$env:ANDROID_HOME = 'D:\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat :app:assembleDebug
```

Para elegir otro host/proxy de API (URL pública, sin secretos):

```powershell
.\gradlew.bat :app:assembleDebug -PFIXI4V_API_BASE_URL=https://host-autorizado/api/v1/
```

El APK debug, si la compilación termina correctamente, queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Procedencia

- Fixora (`mr-kumuditha/fixora-mobile-app`) se distribuye con licencia MIT. Conservar su aviso de copyright en redistribuciones de partes sustanciales.
- Fixora usaba Firebase/Supabase, otro esquema de roles, portal cliente y un flujo de pago simulado. Esos flujos no son contratos de Fixi 4V.
- La configuración `google-services.json` de otro proyecto Firebase se quitó de este checkout y el plugin Google Services se retiró del build. El backend Fixi V4 no usa Firebase ni Supabase.
- El repositorio Fixi documenta autorización comercial del upstream RepairShop en `docs/UPSTREAM_AUTHORIZATION.md`, pero no declara una licencia pública del backend.
