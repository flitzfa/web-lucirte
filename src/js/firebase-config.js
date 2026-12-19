// ============================================================
// firebase-config.js — Configuración segura de Firebase y tienda
// Lucirte · Perfumes & Maquillaje
// ============================================================

const env = import.meta.env || {};

const cleanValue = (value) => (typeof value === 'string' ? value.trim() : '');

// "flitzfa/lucirte-imagenes" -> dueño y nombre del repo
function splitRepo(fullName) {
  const [owner, name] = cleanValue(fullName).replace(/^\/+|\/+$/g, '').split('/');
  return {
    owner: owner || 'flitzfa',
    name: name || 'lucirte-imagenes',
  };
}

const rawFirebaseConfig = {
  apiKey: cleanValue(env.VITE_FIREBASE_API_KEY),
  authDomain: cleanValue(env.VITE_FIREBASE_AUTH_DOMAIN),
  projectId: cleanValue(env.VITE_FIREBASE_PROJECT_ID),
  storageBucket: cleanValue(env.VITE_FIREBASE_STORAGE_BUCKET),
  messagingSenderId: cleanValue(env.VITE_FIREBASE_MESSAGING_SENDER_ID),
  appId: cleanValue(env.VITE_FIREBASE_APP_ID),
};

const requiredKeys = [
  'VITE_FIREBASE_API_KEY',
  'VITE_FIREBASE_AUTH_DOMAIN',
  'VITE_FIREBASE_PROJECT_ID',
  'VITE_FIREBASE_APP_ID',
];

const missingKeys = requiredKeys.filter((key) => !cleanValue(env[key]));

export const hasFirebaseConfig = missingKeys.length === 0;
export const FIREBASE_CONFIG_MISSING = !hasFirebaseConfig;

export function getFirebaseConfig() {
  return { ...rawFirebaseConfig };
}

const imagesRepoFull = cleanValue(env.VITE_GITHUB_IMAGES_REPO) || 'flitzfa/lucirte-imagenes';
const imagesBranch = cleanValue(env.VITE_GITHUB_IMAGES_BRANCH) || 'main';
const imagesRepo = splitRepo(imagesRepoFull);

export const GITHUB_IMAGES_REPO = imagesRepoFull;
export const GITHUB_IMAGES_BRANCH = imagesBranch;
export const GITHUB_IMAGES_PAGES_BASE = `https://${imagesRepo.owner}.github.io/${imagesRepo.name}/`;
export const GITHUB_IMAGES_CDN_BASE = `https://cdn.jsdelivr.net/gh/${imagesRepoFull}@${imagesBranch}/`;
export const GITHUB_IMAGES_RAW_BASE = `https://raw.githubusercontent.com/${imagesRepoFull}/${imagesBranch}/`;

export const WHATSAPP_NUMBER = cleanValue(env.VITE_WHATSAPP_NUMBER).replace(/[^\d]/g, '');
export const ENABLE_STOCK = cleanValue(env.VITE_ENABLE_STOCK) === 'true';

export function getStoreConfig() {
  return {
    whatsappNumber: WHATSAPP_NUMBER,
    enableStock: ENABLE_STOCK,
    githubImagesRepo: GITHUB_IMAGES_REPO,
    githubImagesBranch: GITHUB_IMAGES_BRANCH,
    githubImagesPagesBase: GITHUB_IMAGES_PAGES_BASE,
    githubImagesCdnBase: GITHUB_IMAGES_CDN_BASE,
    githubImagesRawBase: GITHUB_IMAGES_RAW_BASE,
    transfer: {
      titular: cleanValue(env.VITE_TRANSFER_TITULAR),
      cbu: cleanValue(env.VITE_TRANSFER_CBU),
      alias: cleanValue(env.VITE_TRANSFER_ALIAS),
    },
  };
}

// Arrays en memoria compartidos con la UI
export const PRODUCTS = [];
export const CATEGORIES = [];

const FIREBASE_SDK_VERSION = '10.12.2';
const FIREBASE_APP_CDN = `https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-app-compat.js`;
const FIREBASE_FIRESTORE_CDN = `https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-firestore-compat.js`;

let configWarningShown = false;
let sdkLoadPromise = null;
let persistenceAttempted = false;

function warnMissingConfig() {
  if (configWarningShown || hasFirebaseConfig) return;
  configWarningShown = true;
  console.info(
    `[Lucirte] Modo demostración activo: faltan variables ${missingKeys.join(', ')} en .env.`
  );
}

function isSdkReady() {
  const sdk = typeof window !== 'undefined' ? window.firebase : null;
  return Boolean(sdk && typeof sdk.initializeApp === 'function' && typeof sdk.firestore === 'function');
}

function loadScript(src) {
  return new Promise((resolve, reject) => {
    const existing = document.querySelector(`script[src="${src}"]`);
    if (existing) {
      if (existing.dataset.loaded === 'true') {
        resolve();
        return;
      }
      existing.addEventListener('load', () => resolve(), { once: true });
      existing.addEventListener('error', () => reject(new Error(`No se pudo cargar ${src}`)), { once: true });
      return;
    }

    const script = document.createElement('script');
    script.src = src;
    script.async = true;
    script.defer = true;
    script.addEventListener(
      'load',
      () => {
        script.dataset.loaded = 'true';
        resolve();
      },
      { once: true }
    );
    script.addEventListener(
      'error',
      () => reject(new Error(`No se pudo cargar ${src}`)),
      { once: true }
    );
    document.head.appendChild(script);
  });
}

function ensureFirebaseSdk() {
  if (!hasFirebaseConfig || typeof window === 'undefined') {
    warnMissingConfig();
    return Promise.resolve(false);
  }
  if (isSdkReady()) return Promise.resolve(true);
  if (sdkLoadPromise) return sdkLoadPromise;

  sdkLoadPromise = (async () => {
    try {
      await loadScript(FIREBASE_APP_CDN);
      await loadScript(FIREBASE_FIRESTORE_CDN);
      return isSdkReady();
    } catch (error) {
      console.warn('[Lucirte] No se pudo cargar el SDK de Firebase desde CDN.', error);
      return false;
    }
  })();

  return sdkLoadPromise;
}

export function initFirebase() {
  if (!hasFirebaseConfig) {
    warnMissingConfig();
    return false;
  }
  if (!isSdkReady()) return false;

  try {
    if (!window.firebase.apps || !window.firebase.apps.length) {
      window.firebase.initializeApp(getFirebaseConfig());
    }
    if (!persistenceAttempted) {
      persistenceAttempted = true;
      const db = window.firebase.firestore();
      db.enablePersistence({ synchronizeTabs: true }).catch((err) => {
        if (err?.code === 'failed-precondition') {
          console.warn('[Lucirte] Persistencia offline limitada por múltiples pestañas abiertas.');
        } else if (err?.code === 'unimplemented') {
          console.warn('[Lucirte] El navegador no soporta persistencia offline de Firestore.');
        }
      });
    }
    return true;
  } catch (error) {
    console.error('[Lucirte] No se pudo inicializar Firebase. Revisá las variables VITE_FIREBASE_* en .env.', error);
    return false;
  }
}

export async function waitForFirebase() {
  if (!hasFirebaseConfig) {
    warnMissingConfig();
    return false;
  }
  const loaded = await ensureFirebaseSdk();
  if (!loaded) return false;
  return initFirebase();
}

export function getDb() {
  if (!hasFirebaseConfig || !isSdkReady()) return null;
  try {
    return window.firebase.apps?.length ? window.firebase.firestore() : null;
  } catch (error) {
    console.error('[Lucirte] Error al obtener instancia de Firestore.', error);
    return null;
  }
}
