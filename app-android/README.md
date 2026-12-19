# Lucirte Admin — App Android

Aplicación Android nativa (Kotlin + Jetpack Compose + MVVM) para administrar el catálogo, categorías, fotos y ventas de **Lucirte · Perfumes & Maquillaje**, sincronizada con la misma base de datos Firebase y el mismo repositorio de imágenes que la web.

## Requisitos

- JDK 17–25 (en esta PC: `C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot`).
- Android SDK (`sdk.dir` en `app-android/local.properties`, archivo ignorado por git).
- GitHub CLI (`gh`) autenticado únicamente si vas a publicar releases con `publicar-actualizacion.ps1`.

## 1. Configurar `.env`

Copiá `.env.example` a `.env` dentro de `app-android/` y completá las credenciales reales de Firebase, el usuario admin y los repos de GitHub (`.env` está ignorado por git; ninguna clave queda hardcodeada en el código):

```powershell
Copy-Item .env.example .env
```

Variables principales:
- `VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_AUTH_DOMAIN`, `VITE_FIREBASE_PROJECT_ID`, `VITE_FIREBASE_STORAGE_BUCKET`, `VITE_FIREBASE_MESSAGING_SENDER_ID`, `VITE_FIREBASE_APP_ID`
- `LUCIRTE_ADMIN_EMAIL`, `LUCIRTE_ADMIN_PASSWORD` (usuario de Firebase Authentication para el inicio de sesión silencioso)
- `VITE_GITHUB_IMAGES_REPO` (`flitzfa/lucirte-imagenes`) y `VITE_GITHUB_IMAGES_BRANCH` (`main`)
- `LUCIRTE_UPDATES_REPO` (`flitzfa/web-lucirte`)

Si falta `.env` o quedaron los valores placeholder de `.env.example`, `FirebaseConfigManager.isConfigured` devuelve `false` y la app arranca mostrando el aviso con las claves pendientes en lugar de fallar.

## 2. Subida de fotos (`config/github`)

Las fotos se suben al repo público configurado en `.env` (por defecto `flitzfa/lucirte-imagenes`, rama `main`) y se sirven desde GitHub Pages. Mientras Pages termina de publicar una foto recién subida, la app usa automáticamente el fallback a `raw.githubusercontent.com` (`GitHubImageStore.fallbackRawUrl`).

El token de GitHub **no va en `.env` ni en el APK**:
1. Creá un Personal Access Token (fine-grained) con permiso de escritura (*Contents: Read and write*) **solo** sobre `flitzfa/lucirte-imagenes`.
2. Guardalo en Firestore en el documento `config/github`, campo `token` (protegido por `firestore.rules` para que solo puedan leerlo administradores autenticados).

## 3. Compilar el APK

```powershell
cd app-android
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
.\gradlew.bat assembleDebug
```

El APK queda en `app-android\app\build\outputs\apk\debug\app-debug.apk`.

## 4. Correr tests unitarios (`scripts/test-unitarios.ps1`)

En Windows, si la carpeta del proyecto tiene caracteres con tilde (como `Páginas`), Gradle codifica mal el `@argfile` del classpath al lanzar los tests y produce `ClassNotFoundException`. Usá el script incluido, que copia el proyecto a una ruta 100% ASCII (`%USERPROFILE%\.lucirte-admin\workdir`) y ejecuta `testDebugUnitTest` ahí sin tocar el repo:

```powershell
cd app-android
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
powershell -ExecutionPolicy Bypass -File .\scripts\test-unitarios.ps1
```

## 5. Publicar actualizaciones in-app (`publicar-actualizacion.ps1`)

La app incluye `AppUpdater`, que consulta `version.json` del último Release de GitHub en `LUCIRTE_UPDATES_REPO` (por defecto `flitzfa/web-lucirte`) y ofrece descargar e instalar el APK encima de la versión actual usando `PackageInstaller`.

Para compilar un Release con R8 (`isMinifyEnabled = true`), generar `version.json` compatible (`versionCode`, `versionName`, `notes`, `apkUrl`) y subirlo como release `--latest`:

```powershell
cd app-android
.\publicar-actualizacion.ps1 -Notas "Qué cambió en esta versión"
```

Parámetros opcionales:
- `-Repo "owner/repo"`: sobreescribe el repo destino (por defecto lee `APP_UPDATE_REPO` / `LUCIRTE_UPDATES_REPO` de `.env`, o usa `flitzfa/web-lucirte`).
- `-SinSubirVersion`: recompila y publica sin incrementar `versionCode` / `versionName` en `app/build.gradle.kts`.

> Importante: mantené el mismo `debug.keystore` (`~/.android/debug.keystore`) para que Android permita actualizar sin desinstalar la app.
