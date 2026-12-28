# Firma oficial Fixi Android

Desde el 2026-12-28 esta es la firma oficial y única para publicar Fixi Android.
La firma anterior no apareció en las rutas probables del proyecto, así que se
generó una nueva por orden de Jesús. Toda actualización futura debe usar esta
misma firma, el mismo paquete y un `versionCode` mayor, para que Android
actualice encima sin perder datos.

- Paquete (`applicationId`): `mx.serviciosdigitalesmx.fixi`
- Alias de la llave: `fixi-release`
- Huella SHA-256 del certificado:
  `FF:91:D8:78:E3:78:FB:5A:FD:61:C6:A5:8B:C3:96:15:BC:EF:A7:7E:29:68:E7:2C:7E:DC:74:98:61:86:27:46`
- Validez del certificado: hasta 2056-12-20
- Keystore y contraseñas: Oracle, `/opt/fixi/android-signing/`
  (`fixi-release.p12` + `contrasenas.txt`, permisos 600, carpeta 700).
  Respaldo: los secrets de GitHub Actions del repo (abajo).
- **Jamás subir el keystore ni las contraseñas a ningún repo, chat o correo.**

## Cómo compilar el release firmado

La compilación oficial es en GitHub Actions (workflow `Android CI`), que usa
estos secrets del repo `reclutapronto-tech/fixi-android`:

- `FIXI_RELEASE_KEYSTORE_BASE64`
- `FIXI_RELEASE_STORE_PASSWORD`
- `FIXI_RELEASE_KEY_PASSWORD`
- `FIXI_RELEASE_KEY_ALIAS`

El paso de release corre en push a `main` o a
`codex/fixi-android-parity-final`, compila `assembleRelease` contra producción
(`https://fixi.serviciosdigitalesmx.online/api/v1/`), verifica con
`apksigner verify` y publica el artefacto `fixi-android-release`.

Para una versión nueva: subir `versionCode`/`versionName` en
`app/build.gradle.kts`, push a la rama, descargar el artefacto, verificar
paquete/firma/versión, subir el APK a la descarga de Fixi
(`/downloads/fixi-android.apk`) y **después** anunciar la versión con el
script de Oracle `actualizar-android-version.sh <versionName> <versionCode> 1`
(endpoint `https://fixi.serviciosdigitalesmx.online/android-version.json`,
que la app consulta al abrir con `UpdateChecker`).

## Cambio de firma (una sola vez)

Como la firma cambió, quien tenga instalada una versión anterior (4.0.3 o la
5.0.1 QA) debe **desinstalarla una sola vez** e instalar la nueva; Android no
permite actualizar encima con otra firma. De ahí en adelante, con esta firma,
las actualizaciones van encima sin desinstalar.
