# PLAN DEL PROYECTO — Lucirte (Perfumes & Maquillaje)

## Proyecto

**Qué es:** Ecosistema e-commerce costo $0 para **Lucirte** (`@lucirte.ok` — Perfumes & Maquillaje), compuesto por:
1. **Web catálogo + Panel admin web (PWA)** en la raíz del repo: arquitectura Vite + `vite-plugin-pwa` + Vanilla JS ES Modules + CSS nativo modular + Firebase Firestore/Auth + carrito por WhatsApp + imágenes en GitHub Pages (`flitzfa/lucirte-imagenes`).
2. **App Android de gestión** en `app-android/`: Kotlin + Jetpack Compose + MVVM + Firebase Firestore/Auth + subida de imágenes a GitHub con fallback inmediato a `raw.githubusercontent.com` + gestión de productos, categorías y ventas con parser de pedidos de WhatsApp + actualizaciones in-app por GitHub Releases.

**Proyecto de referencia (SOLO LECTURA — nunca modificar):**
- `C:\Users\flitzfa\OneDrive\Documentos\Páginas\web-eltitan`

## Decisiones confirmadas (extraídas de `@lucirte.ok`)

- [x] **Nombre comercial:** **Lucirte** (`@lucirte.ok`, *"Belleza al mejor precio"*, *"Perfumes & Maquillaje"*).
- [x] **Rubro y categorías iniciales:** Perfumes (árabes e importados), Body Mist, Maquillaje, Labiales, Combos y Regalos. Trabaja con stock inmediato y por pedidos.
- [x] **Zona y atención:** Porteña (Córdoba) con coordinación de entregas en Freyre. Posibilidad de ver y consultar sin compromiso.
- [x] **Medios de pago:** Efectivo, Transferencia y **pago en 2 veces** (dentro de un lapso de 1 mes; pasado el mes se ajusta el monto semanalmente).
- [x] **Contacto y datos bancarios:** Instagram `https://www.instagram.com/lucirte.ok/`. WhatsApp y datos de transferencia (Titular / CBU / Alias) quedan como placeholders configurables por `.env` / Firestore para completar luego.
- [x] **Repositorios GitHub:** `flitzfa/web-lucirte` (web + app Android) y `flitzfa/lucirte-imagenes` (imágenes públicas por GitHub Pages). Al finalizar las etapas se configurará GitHub + Firebase + despliegue.
- [x] **Identidad visual 100% propia (editorial de perfumería y belleza accesible):**
  - **Paleta:** fondo porcelana cálida (`#FDF9F8`), superficie blanca (`#FFFFFF`), tinte pétalo (`#F7ECEA`), tinta espresso/ciruela oscura (`#1C1518`), texto secundario (`#62535A`), acento principal rosewood editorial (`#A84A5E` / hover `#8E3A4C`), detalle champagne (`#B8926A`).
  - **Tipografía (máx. 2 familias):** `Cormorant Garamond` (display / monograma `L` / `h1` / `h2`) + `Plus Jakarta Sans` (cuerpo / UI / precios con `tabular-nums`).
  - **Composición:** Hero monumental centrado de ancho completo que sangra hasta `y = 0` detrás de un header minimalista sin borde, sin split 50/50, sin eyebrows ni chips decorativos, con máximo 3 tamaños de cuerpo debajo del hero y verificación visual en desktop y mobile (`390×844` / `426×515`).

## Etapas

### Parte 1: Web catálogo + Panel Admin
- [x] **Etapa 1 — Base del proyecto web y estructura**
  - Estructura Vite + PWA (`vite.config.js` con `base` configurable para `/web-lucirte/`), `package.json`, `.gitignore`, `.env.example`, `firestore.rules`, `firebase.json`, `netlify.toml`, `index.html`, `admin.html` y estructura inicial de `src/` y `public/`.
  - Verificación: `npm install` + `npm run build` OK (`dist/index.html` y `dist/admin.html`), 0 referencias a proyectos anteriores (`eltitan` / `titán` / `cotillón` / `luana`).
- [x] **Etapa 2 — Identidad visual 100% propia y assets de marca**
  - Diseño editorial completo para Lucirte (`src/css/main.css`, `index.html`), favicons propios con monograma `L` (`favicon.svg`, `favicon.ico`, PNGs 16/32/192/512, `apple-touch-icon.png`) y `public/og-image.jpg` (`1200×630`, `< 300 KB`, marca centrada en zona segura `1:1` para WhatsApp).
  - Verificación: `npm run build` OK, 0 referencias viejas, capturas reales en desktop y mobile (`390×844` y `426×515`) inspeccionadas visualmente.
- [x] **Etapa 3 — Catálogo, modo demo, filtros, modal y carrito por WhatsApp**
  - `src/js/firebase-config.js` (carga segura sin `.env`), `src/js/demo-catalog.js` (productos reales del rubro perfumes/maquillaje: Lattafa Yara, Afnan 9PM, Meryam, Island Bliss Body Mist, Labial Mate, Lip Gloss, etc.), `src/js/ui.js`, `src/js/cart.js`, `src/js/main.js`.
  - Selector de cantidad `− 1 +` en modal y tarjetas de 1 opción, foto del modal `1:1` sin bordes grises, selectores custom de entrega y pago (incluyendo pago en 2 veces) que solo responden a clic completo, saludo de WhatsApp sin emojis 4-byte que se rompan en `wa.me` + fallback copiable si falta número.
  - Verificación: `npm run build` OK + chequeo funcional en navegador sin errores de consola.
- [x] **Etapa 4 — Panel de administración web (PWA) y README**
  - `admin.html`, `src/css/admin/*` alineado a la paleta de Lucirte, `src/js/admin/*` (Auth, CRUD de categorías y productos, subida perezosa de fotos a `flitzfa/lucirte-imagenes` con token en Firestore `config/github`, sin `alert()` bloqueantes — avisos en banner integrado), y `README.md` raíz.
  - Verificación: `npm run build` OK, inspección visual de `/admin.html` en desktop y mobile, 0 referencias viejas.

### Parte 2: App Android de gestión (`app-android/`)
- [x] **Etapa 5 — Base del proyecto Android y rebranding Lucirte**
  - Estructura completa Kotlin/Jetpack Compose en `app-android/` con `applicationId = "com.lucirte.admin"`, `namespace = "com.lucirte.admin"`, `app_name = "Lucirte Admin"`, ícono launcher propio y paleta Material3 alineada a Lucirte, credenciales y repos 100% por `.env` / `BuildConfig`, categorías por defecto de perfumería/maquillaje con singular/plural correcto.
  - Verificación: `.\gradlew.bat assembleDebug` BUILD SUCCESSFUL, 0 referencias a proyectos anteriores.
- [x] **Etapa 6 — Integración Firebase, GitHub Images, Parser WhatsApp, Tests y Updater**
  - `FirebaseConfigManager`, `GitHubImageStore` (con fallback inmediato a `raw.githubusercontent.com`), `WhatsAppOrderParser` alineado al formato exacto de `src/js/cart.js`, tests unitarios pasando (incluyendo `app-android/scripts/test-unitarios.ps1` para rutas con tildes en Windows), `publicar-actualizacion.ps1` listo para GitHub Releases con R8 + `version.json`, y `app-android/README.md`.
  - Verificación: `.\gradlew.bat assembleDebug` + `.\scripts\test-unitarios.ps1` pasando 100%, 0 referencias viejas.

## Bitácora

- **Inicio:** Entorno verificado (`node v26.13.0`, `git 2.55.0`, `python 3.14.7`, OpenJDK `25.0.4.1`, Android SDK presente), repo Git inicializado en `main` y `PLAN.md` creado con la identidad extraída de `@lucirte.ok`.
- **Etapa 1 (aprobada):** Base web Vite + `vite-plugin-pwa` + configs (`.gitignore`, `.env.example`, `package.json`, `vite.config.js`, `firebase.json`, `firestore.rules`, `netlify.toml`) y entry points iniciales (`index.html`, `admin.html`, `src/`). 0 referencias a proyectos anteriores, `npm run build` OK (`dist/index.html`, `dist/admin.html` y SW generados).
- **Etapa 2 (aprobada):** Identidad visual editorial 100% propia para Lucirte (`#FDF9F8`, `#FFFFFF`, `#F7ECEA`, `#1C1518`, `#62535A`, `#A84A5E`, `#B8926A`, `Cormorant Garamond` + `Plus Jakarta Sans`), hero monumental centrado sin eyebrows/chips decorativos, favicons y `public/og-image.jpg` (`1200×630`, `37.3 KB`, marca centrada en zona segura `1:1`). Inspección visual de `og-image.jpg` y vista desktop/mobile OK, 0 `transition: all`, 0 referencias viejas, `npm run build` OK.
- **Etapa 3 (aprobada):** `firebase-config.js` con carga segura sin `.env`, `demo-catalog.js` (5 categorías y 8 productos de Lucirte con SVGs propios `1:1`), `ui.js` (búsqueda, tabs, stepper `− 1 +` en tarjetas de 1 opción y modal, carrusel y lightbox), `cart.js` (`lucirte_cart_v1`, selectores custom de entrega y pago incluyendo pago en 2 veces, saludo WhatsApp sin emojis 4-byte + fallback copiable). Inspección visual completa de catálogo demo OK, 0 referencias viejas, `npm run build` OK (`148ms`).
- **Etapa 4 (aprobada — Parte 1 Web cerrada):** Panel admin PWA (`admin.html`, `src/css/admin/*`, `src/js/admin/*`) alineado a la paleta de Lucirte, Auth con `admins/{uid}` y aviso limpio sin `.env`, CRUD de categorías (con sugeridas de perfumería/maquillaje) y productos con variantes/tonos, subida perezosa de fotos a `flitzfa/lucirte-imagenes` con token en Firestore `config/github`, 0 `alert()`/`confirm()` bloqueantes (banners integrados y modal propio), y `README.md` raíz. 0 referencias viejas, `npm run build` OK (`334ms`).
- **Etapa 5 (aprobada):** Proyecto Android portado a `app-android/` bajo `com.lucirte.admin` (`Lucirte Admin`), tema Material 3 con paleta Lucirte (`#FDF9F8`, `#FFFFFF`, `#F7ECEA`, `#1C1518`, `#62535A`, `#A84A5E`, `#B8926A`), ícono adaptativo + mipmaps con monograma `L`, categorías de perfumería/maquillaje con singular/plural correcto y configuración 100% por `.env`/`BuildConfig`. 0 referencias viejas, `.\gradlew.bat assembleDebug` `BUILD SUCCESSFUL`.
- **Etapa 6 (aprobada — plan cerrado):** `WhatsAppOrderParser` y `Sale.PaymentMethods` alineados al formato exacto de `src/js/cart.js` (incluyendo `"En 2 veces (dentro de 1 mes)"`, Porteña/Freyre y fix de pegado en una sola línea), `GitHubImageStore.fallbackRawUrl` verificado en Coil, `FirebaseConfigManager` con detección de placeholders de `.env.example`, `AppUpdater` + `publicar-actualizacion.ps1` listos para GitHub Releases (`flitzfa/web-lucirte`, R8 + `version.json`), y `app-android/README.md`. Verificación final: `npm run build` OK (`354ms`), `.\gradlew.bat assembleDebug` OK, `scripts/test-unitarios.ps1` OK (**24/24 tests pasando**), 0 referencias a proyectos anteriores.
