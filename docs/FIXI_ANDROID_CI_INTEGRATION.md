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
- Checkout de `serviciosdigitalesmx/fixi-repairshop-v4`, fijado al commit `fe71cf4f11676a4548d0dbd368e3cba8af3684a5`. El repositorio es privado. El workflow acepta un secreto `REPAIRSHOP_READ_TOKEN` de solo lectura; no existía al momento de la verificación, así que `GITHUB_TOKEN` no puede descargarlo y el job falla en checkout. No se sustituye por el espejo público `hotel-pms-mexico`, cuyo árbol backend difiere del commit verificado.
- La sesión local de GitHub puede leer ese repo, pero su credencial tiene scope clásico `repo` (lectura y escritura). No se reutilizó como secreto de Actions por ser más amplia que el permiso requerido. No había otro token de solo lectura en variables de entorno ni en Windows Credential Manager.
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

**Verificación local (2026-11-10, código Android del commit `500f024001548a3cab0c1969e9786e9e2d322a37`):** `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:verifyDebugApiTarget`, `:app:assembleDebug`, `:app:verifyIntegrationApiTarget`, `:app:assembleIntegration`, `:app:assembleIntegrationAndroidTest`, `:app:compileIntegrationAndroidTestKotlin` y `:app:verifyReleaseApiTarget` terminaron correctamente. Unit tests: 21 aprobadas, 0 fallidas. Los APK de integración e instrumentación compilan, pero no se ejecutaron localmente contra RepairShop. El target release valida HTTPS; no se produjo release firmado en esta rama.

**GitHub Actions:** Android CI pasó en el run del commit final [42821768283](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42821768283): 21 unit tests, lint, rechazo del host productivo para debug, APK Debug y reportes publicados. La integración/emulador falló en [42821768136](https://github.com/serviciosdigitalesmx/fixi-android/actions/runs/42821768136) durante checkout del backend privado (`Repository not found`); no se ejecutaron pruebas RepairShop, PostgreSQL ni emulador y no se generó APK de integración. Para habilitar ese job, añadir en GitHub Secrets de `fixi-android` `REPAIRSHOP_READ_TOKEN` con un token fine-grained de solo lectura para `fixi-repairshop-v4`, y volver a ejecutar el workflow.

**Bloqueos restantes:** acceso de Actions al repositorio privado de RepairShop; hasta configurar `REPAIRSHOP_READ_TOKEN`, la suite real del backend y el emulador quedan sin ejecutar. No se deben sustituir por datos ficticios ni convertir a `success` ignorando fallas.

## Deuda de fuentes Fixora heredadas

`app/build.gradle.kts` todavía aplica exclusiones de compilación a fuentes y pruebas antiguas de Fixora (`core/data`, `core/navigation`, `core/util`, `domain`, `ui` y otros paquetes). Se hizo una compilación diagnóstica temporal sin esas exclusiones: falló con dependencias no declaradas de Firebase, Supabase, CameraX y Coil y referencias asociadas. El archivo Gradle se restauró sin cambios. No se agregaron esos SDKs porque Fixi debe usar RepairShop y no abrir servicios nuevos. Por tanto, el criterio estricto de compilar todo el código y todas las pruebas sin exclusiones sigue pendiente; habría que separar o retirar formalmente el código legado sin incorporarlo a la app Fixi. Los 21 unit tests verdes son los tests del cliente Fixi actualmente compilados, no representan los tests de la fuente Fixora excluida.
