# Lucirte — Perfumes & Maquillaje

Ecosistema digital de **Lucirte**: catálogo web estilo boutique, panel de administración PWA y app Android para gestionar productos, categorías, fotos y pedidos por WhatsApp.

- **Web pública + panel admin (PWA)**: Vite + JavaScript (ES Modules), sin frameworks.
- **Datos y autenticación**: Firebase (Auth + Firestore).
- **Imágenes**: repositorio público de GitHub servido con GitHub Pages (`flitzfa/lucirte-imagenes`).
- **Hosting**: GitHub Pages (o Netlify).

## Estructura del proyecto

```text
index.html            catálogo público (filtros, ficha, carrito y pedido por WhatsApp)
admin.html            panel de administración PWA (login, categorías, productos y fotos)
app-android/          aplicación Android nativa (gestión móvil del catálogo y ventas)
src/js/               módulos del catálogo: main, ui, cart, demo-catalog, firebase-config
src/js/admin/         panel admin: main, auth, categories, products
src/css/              estilos editoriales del catálogo y del panel
public/               favicons, íconos PWA y og-image.jpg
firestore.rules       reglas de seguridad de Firestore
.env.example          plantilla de variables de entorno
```

## 1. Desarrollo local

```bash
npm install
npm run dev
```

Rutas locales:

- Catálogo: `http://localhost:5173/web-lucirte/`
- Panel admin: `http://localhost:5173/web-lucirte/admin.html`

**Sin `.env` funciona igual**: el catálogo levanta en *modo demostración* con productos de ejemplo (perfumes, body mist, maquillaje, labiales y combos). El panel `/admin.html` muestra un aviso integrado indicando que falta configurar Firebase.

| Comando | Qué hace |
| --- | --- |
| `npm run dev` | Servidor de desarrollo con recarga en vivo |
| `npm run build` | Genera `dist/` (`index.html` + `admin.html` + assets PWA) |
| `npm run preview` | Sirve `dist/` localmente para revisar el build |
| `npm run deploy` | Compila y publica `dist/` en GitHub Pages (`gh-pages`) |

## 2. Variables de entorno (`.env`)

Copiá la plantilla y completá tus credenciales:

```bash
# PowerShell
Copy-Item .env.example .env

# Bash / macOS / Linux
cp .env.example .env
```

| Variable | Para qué sirve |
| --- | --- |
| `VITE_WHATSAPP_NUMBER` | Número comercial con código de país y área, sin `+`, espacios ni `15` (ej: `5493564123456`). |
| `VITE_FIREBASE_API_KEY` | API key de la app web en Firebase Console. |
| `VITE_FIREBASE_AUTH_DOMAIN` | `tu-proyecto.firebaseapp.com`. |
| `VITE_FIREBASE_PROJECT_ID` | ID del proyecto de Firebase. |
| `VITE_FIREBASE_STORAGE_BUCKET` | Bucket de Firebase (opcional para el panel, provisto por Firebase Console). |
| `VITE_FIREBASE_MESSAGING_SENDER_ID` | Sender ID de Firebase (opcional). |
| `VITE_FIREBASE_APP_ID` | App ID de la aplicación web en Firebase. |
| `VITE_GITHUB_IMAGES_REPO` | Repo público de imágenes en formato `dueño/repo` (por defecto `flitzfa/lucirte-imagenes`). |
| `VITE_GITHUB_IMAGES_BRANCH` | Rama del repo de imágenes (por defecto `main`). |
| `VITE_ENABLE_STOCK` | `true` para mostrar/editar el campo de stock en el panel; `false` para ocultarlo. |
| `VITE_TRANSFER_TITULAR` | Titular de la cuenta para pagos por transferencia (opcional). |
| `VITE_TRANSFER_CBU` | CBU/CVU para pagos por transferencia (opcional). |
| `VITE_TRANSFER_ALIAS` | Alias para pagos por transferencia (opcional). |

> `.env` está en `.gitignore` y nunca debe subirse al repositorio. Luego de editarlo, reiniciá `npm run dev` o volvé a correr `npm run build`.

## 3. Configurar Firebase (una sola vez)

1. En [Firebase Console](https://console.firebase.google.com/), creá un proyecto y registrá una **app web**. Copiá los datos de `firebaseConfig` a tu `.env`.
2. **Firestore Database** → *Crear base de datos* en modo producción.
3. **Reglas de Firestore**: pegá el contenido de [`firestore.rules`](firestore.rules) en *Firestore Database → Reglas* y publicá (o ejecutá `npx firebase-tools deploy --only firestore:rules`).
   - `products` y `categories`: lectura pública, escritura solo para admins.
   - `admins/{uid}`: define qué cuentas pueden usar el panel.
   - `config/github`: lectura solo para admins; escritura bloqueada desde la web.
   - `sales`: lectura y escritura solo para admins.
4. **Authentication** → habilitá **Correo electrónico/Contraseña** y creá el usuario administrador en la pestaña *Users*.
5. Copiá el **UID** del usuario y creá en Firestore el documento `admins/<UID>` (por ejemplo `{ "email": "admin@lucirte.com" }`). Sin ese documento, la cuenta no puede ingresar al panel.

## 4. Repositorio de imágenes (`flitzfa/lucirte-imagenes`)

El panel comprime las fotos en el navegador (WebP con fallback a JPEG) y las sube de forma perezosa **al guardar** el producto o variante.

1. Creá un repositorio público en GitHub: `flitzfa/lucirte-imagenes` (o el que indiques en `VITE_GITHUB_IMAGES_REPO`).
2. Activá **Settings → Pages** en la rama `main`, carpeta `/ (root)`.
3. Generá un *Fine-grained personal access token* en GitHub (*Settings → Developer settings → Tokens*) con permiso **Contents: Read and write** **únicamente** sobre ese repositorio.
4. En Firestore, creá el documento `config/github` con el campo:
   ```json
   { "token": "github_pat_..." }
   ```
5. Las fotos se guardan en `p/product-<uuid>.webp` (o `.jpg`) y se sirven desde `https://flitzfa.github.io/lucirte-imagenes/p/...`.

> Si falta `config/github` o el token no tiene permisos, el panel avisa mediante un banner integrado sin perder el formulario.

## 5. Deploy en GitHub Pages

```bash
npm run deploy
```

La primera vez, en GitHub → *Settings → Pages*, seleccioná:
- **Source**: Deploy from a branch
- **Branch**: `gh-pages` / `(root)`

El sitio usa `base: '/web-lucirte/'` en `vite.config.js` (y `/` automáticamente si `NETLIFY` está definido o si se configura `VITE_BASE_PATH`).

## 6. App Android (`app-android/`)

La carpeta `app-android/` aloja el proyecto móvil complementario de **Lucirte** para gestionar el catálogo, subir fotos y registrar ventas desde el teléfono, compartiendo el mismo backend de Firebase y el mismo repositorio de imágenes (`flitzfa/lucirte-imagenes`).

## 7. Problemas frecuentes

- **Catálogo de ejemplo / banner de Firebase sin configurar en `/admin.html`**: falta `.env` o alguna variable `VITE_FIREBASE_*`. Revisá el archivo y reiniciá el servidor o rehacé el build.
- **"Esta cuenta no tiene permiso para usar el panel"**: falta el documento `admins/<UID>` en Firestore o no se publicaron las reglas de `firestore.rules`.
- **Error al subir fotos**: verificá que exista `config/github` con el campo `token`, que tenga permiso `Contents: Read and write` sobre `flitzfa/lucirte-imagenes` y que GitHub Pages esté activo en ese repo.
