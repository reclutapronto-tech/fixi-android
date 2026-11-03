# Fixi Android: CI, integración y emulador

## Arquitectura de entornos

El backend es RepairShop; la aplicación sigue consumiendo el mismo API `api/v1`. Android no crea una base de datos ni servicio alterno.

| Variante Android | Configuración | Uso |
|---|---|---|
| `debug` | Gradle property/environment `FIXI4V_API_BASE_URL`; fallback local `http://10.0.2.2:8080/api/v1/` | Desarrollo local/emulador. No contiene fallback al host productivo. Se permite cleartext solo en manifest debug para el servidor local |
| `integration` | `FIXI4V_INTEGRATION_API_BASE_URL`; por omisión apunta al API local del emulador `http://10.0.2.2:8080/api/v1/` | APK distinto (`.integration`) para el servicio temporal de Actions. Cleartext permitido solo en esta variante |
| `release` | `FIXI4V_PRODUCTION_API_BASE_URL`; fallback preserva URL pública anterior | Configuración productiva existente, HTTPS requerido; no se compila ni despliega en estos workflows |

`verify<Variant>ApiTarget` valida la URL antes de compilar. Debug/integration fallan si reciben los hosts productivos de Fixi y solo aceptan HTTP en loopback/emulador; otras URLs no productivas requieren HTTPS. Release requiere HTTPS. La prueba de CI pasa deliberadamente el host productivo a `verifyDebugApiTarget` y espera que el build lo rechace.

URLs no son secretos; JWT, cookies, usuarios y passwords no se pasan por Gradle ni se empaquetan en BuildConfig. La prueba de interfaz crea un usuario temporal con un password aleatorio en runtime y lo retiene solamente en memoria del test.

## Workflows

### Android CI (`.github/workflows/android-ci.yml`)

Pull requests, pushes y `workflow_dispatch`: JDK 17, Android SDK, Gradle cache, validación del target seguro, build debug y unit tests. Publica XML de unit tests y APK debug para API local con retención de siete días. Permiso de token: `contents: read`; no consume Secrets.

### Backend y emulador (`.github/workflows/integration-tests.yml`)

- PostgreSQL 16 temporal del servicio del job, con `trust` limitado al runner/servicio y sin publicar credencial de DB.
- Checkout público de RepairShop fijado al commit `2fbeb90ef0c7dd613307b54dd94b7f37af47a841` (rama verificada `codex/fixi-v4-ui-production` al implementar). El pin evita probar silenciosamente contra código backend distinto.
- Ejecuta el proyecto existente `backend/tests/RepairShop.Api.IntegrationTests`; `REPAIRSHOP_TEST_CONNECTION` hace que sus `IntegrationFact` creen bases PostgreSQL de prueba, apliquen las migraciones mediante `WebApplicationFactory` y eliminen únicamente esas bases efímeras. Esa suite ya incluye autenticación/cookie refresh, permisos, aislamiento de sucursal, validación y replay de idempotencia de órdenes.
- Después inicia el ASP.NET Core API real en el runner contra otra base (`repairshop`) del mismo PostgreSQL temporal. RepairShop aplica migraciones al arrancar. Seed de usuarios habilitado solo en Development y `Seed__DemoData=false`; las notificaciones externas quedan configuradas como simuladas y no son parte de la afirmación de integración.
- El build type `integration` usa `http://10.0.2.2:8080/api/v1/`: el emulador Android llega al host runner por `10.0.2.2`; API escucha en `0.0.0.0:8080`.
- Un Android 15 API 35 x86_64 ejecuta el test Compose sobre el API y PostgreSQL reales. El test crea cuenta/taller/cliente/dispositivo/orden/checklist/nota, consulta persistencia en el API, cambia a una sucursal vacía y comprueba que la orden anterior no aparece; crea una Activity nueva y comprueba restauración con refresh cookie cifrada.
- Publica los resultados TRX/JUnit y, solo si el flujo pasa, los APKs efímeros. Retención 1 día para APK de integración, 7 para logs/reportes. Sin secretos de Actions ni conexiones con producción.

El test de emulador no usa un mock del API. Las peticiones auxiliares del test para signup y aserciones de persistencia usan contratos HTTP reales. El backend completo y PostgreSQL viven únicamente durante el job.

## Riesgos corregidos en Android

- El build `debug` ya no usa el sitio Vercel de Fixi como fallback; el target seguro es local y se valida explícitamente. La URL pública solo queda en el build type `release` por compatibilidad con la configuración existente.
- Refresh solo elimina la sesión ante HTTP 401 del endpoint refresh (rechazo definitivo según `AuthController`). IOException, timeout y respuestas 403/429/5xx conservan cookie cifrada. Cancelación de coroutine se propaga.
- El proceso de cambio de sucursal invalida scope/epoch de peticiones en curso, borra datos tenant-scoped antes del request y no acepta respuesta de una generación anterior.
- `allowBackup` queda apagado para evitar respaldar preferencias de sesión.
- La recepción guarda su operación y clave de orden en `EncryptedSharedPreferences`. Tras confirmación de dispositivo, reintenta orden con la misma clave. Si el request de dispositivo pudo persistir pero la respuesta se perdió, se bloquea el POST duplicado y se muestra instrucción de recuperación.

## Límites de idempotencia de recepción

Contrato verificado en RepairShop: `POST /api/v1/orders` lleva `[Idempotent]`; si se envía `Idempotency-Key`, el backend persiste el resultado durante 24 horas y reproduce la misma orden ante retry. Sin cabecera, el filtro ejecuta la acción sin deduplicar.

`POST /api/v1/devices` no tiene `[Idempotent]`, ni existe endpoint atómico que cree device+order. El cliente evita un reenvío automático cuando el resultado del device es incierto y permite reusar el `deviceId` cifrado si sí recibió respuesta. Esto previene duplicar a ciegas, pero deja una recepción ambigua bloqueada hasta reconciliarla. Para idempotencia extremo a extremo, cambio mínimo futuro en RepairShop: aplicar el filtro `[Idempotent]` a Devices POST (usa el store DB existente) y añadir prueba de replay/clave con body distinto; alternativamente, un comando transaccional idempotente de recepción. No se modificó backend ni esquema.

## Ejecución local

Requiere JDK 17, Android SDK y Gradle wrapper. En PowerShell:

```powershell
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
./gradlew.bat :app:verifyDebugApiTarget :app:testDebugUnitTest :app:assembleDebug
./gradlew.bat -PFIXI4V_INTEGRATION_API_BASE_URL=http://10.0.2.2:8080/api/v1/ :app:verifyIntegrationApiTarget :app:assembleIntegration :app:connectedIntegrationAndroidTest
```

El segundo comando requiere API RepairShop y PostgreSQL de prueba accesibles desde el emulador en `10.0.2.2:8080`; no debe usarse una URL productiva. Para ejecutar la suite de backend localmente, configura `REPAIRSHOP_TEST_CONNECTION` a una instancia PostgreSQL descartable y sigue los controles del `AGENTS.md` de RepairShop; el proyecto RepairShop de esta tarea declara GitHub Actions como entorno autoritativo.

## Estado de verificación y evidencia

**Verificación local (2026-11-03, rama de trabajo antes de publicar):** `:app:testDebugUnitTest`, `:app:assembleDebug`, `:app:assembleIntegration`, `:app:assembleIntegrationAndroidTest` y `:app:compileIntegrationAndroidTestKotlin` terminaron correctamente. El XML local registra 8 unit tests aprobados (3 de contratos JSON y 5 de sesión/aislamiento/recepción), 0 fallidos. La prueba instrumentada compila, pero no se ejecutó localmente: no hay emulador ni RepairShop temporal local en esta sesión. El intento negativo `FIXI4V_API_BASE_URL=https://fixi-monolith-web.vercel.app/api/v1/ :app:verifyDebugApiTarget` falló deliberadamente con `Non-production debug variant cannot target a production Fixi host.` El APK debug local usa el host de emulador `10.0.2.2`, no producción.

La publicación y ejecución de workflows se documentarán aquí después de que termine cada run. Un run de unit tests no se reportará como integración ni como prueba de emulador; la integración requiere el job `RepairShop Integration and Android Emulator` en estado `success` y su reporte XML/TRX. En este momento todavía no hay evidencia de Actions para estos cambios.

**Bloqueos previstos si el run falla:** disponibilidad de paquetes Android/.NET en el runner, fallo real de migración en PostgreSQL temporal, workflow de API readiness, selectors/flujo Compose o diferencias de contrato del backend pinneado. No se deben sustituir por datos ficticios ni convertir a `success` ignorando fallas.
