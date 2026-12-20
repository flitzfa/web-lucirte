// ============================================================
// admin/auth.js — Autenticación con Firebase Auth
// Lucirte · Perfumes & Maquillaje
// ============================================================
import { getDb, hasFirebaseConfig, initFirebase } from '../firebase-config.js';
import { initCategories } from './categories.js';
import { initProducts } from './products.js';
import { showBanner, hideBanner } from './main.js';

const $ = (id) => document.getElementById(id);

const loginSection = $('login-section');
const adminPanel = $('admin-panel');
const loginForm = $('login-form');
const loginEmail = $('login-email');
const loginPassword = $('login-password');
const loginBanner = $('login-banner');
const loginBtn = $('login-btn');
const logoutBtn = $('logout-btn');
const adminUserEmail = $('admin-user-email');

const LOGIN_BTN_HTML =
  '<span>Iniciar sesión</span>' +
  '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/>' +
    '<polyline points="10 17 15 12 10 7"/>' +
    '<line x1="15" y1="12" x2="3" y2="12"/>' +
  '</svg>';

let adminModulesStarted = false;

function showLoginBanner(message, type = 'info') {
  if (!loginBanner) return;
  loginBanner.className = `login-banner login-banner--${type}`;
  loginBanner.textContent = message;
  loginBanner.hidden = false;
}

function hideLoginBanner() {
  if (!loginBanner) return;
  loginBanner.hidden = true;
}

function setLoginFormDisabled(disabled) {
  if (loginBtn) loginBtn.disabled = disabled;
  if (loginEmail) loginEmail.disabled = disabled;
  if (loginPassword) loginPassword.disabled = disabled;
}

function showLogin() {
  if (loginSection) loginSection.hidden = false;
  if (adminPanel) adminPanel.hidden = true;
}

function showPanel(user) {
  if (loginSection) loginSection.hidden = true;
  if (adminPanel) adminPanel.hidden = false;
  if (adminUserEmail) adminUserEmail.textContent = user.email || '';
  setLoginFormDisabled(false);
  if (loginBtn) loginBtn.innerHTML = LOGIN_BTN_HTML;
}

function startAdminModules() {
  if (adminModulesStarted) return;
  adminModulesStarted = true;
  initCategories();
  initProducts();
}

function getAuthErrorMessage(code) {
  const messages = {
    'auth/user-not-found': 'No existe una cuenta con ese correo.',
    'auth/wrong-password': 'Contraseña incorrecta.',
    'auth/invalid-email': 'El correo electrónico no es válido.',
    'auth/invalid-credential': 'Correo o contraseña incorrectos. Revisá tus datos.',
    'auth/too-many-requests': 'Demasiados intentos seguidos. Esperá un momento y volvé a intentar.',
    'auth/network-request-failed': 'Error de conexión. Revisá tu internet.',
  };
  return messages[code] || 'No pudimos iniciar sesión. Intentá nuevamente.';
}

async function isAdmin(db, user) {
  if (!db || !user) return false;
  try {
    const snap = await db.collection('admins').doc(user.uid).get();
    return snap.exists;
  } catch {
    return false;
  }
}

function initAuth() {
  if (!hasFirebaseConfig) {
    showLogin();
    setLoginFormDisabled(true);
    showLoginBanner(
      'Firebase todavía no está configurado. Copiá .env.example a .env, completá las variables VITE_FIREBASE_* y recargá esta página. La guía paso a paso está en el README.',
      'warning'
    );
    return;
  }

  initFirebase();

  const firebaseSdk = typeof window !== 'undefined' ? window.firebase : null;
  const hasApp = Boolean(firebaseSdk && firebaseSdk.apps && firebaseSdk.apps.length);
  const auth = hasApp ? firebaseSdk.auth() : null;
  const db = getDb();

  if (!auth || !db) {
    showLogin();
    setLoginFormDisabled(true);
    showLoginBanner(
      'No se pudo cargar el servicio de Firebase. Revisá tu conexión a internet y recargá el panel.',
      'error'
    );
    return;
  }

  auth.onAuthStateChanged(async (user) => {
    if (!user) {
      showLogin();
      setLoginFormDisabled(false);
      if (loginBtn) loginBtn.innerHTML = LOGIN_BTN_HTML;
      return;
    }

    const allowed = await isAdmin(db, user);
    if (!allowed) {
      await auth.signOut();
      showLogin();
      showLoginBanner('Esta cuenta no tiene permiso para usar el panel (falta el documento en admins/).', 'error');
      setLoginFormDisabled(false);
      if (loginBtn) loginBtn.innerHTML = LOGIN_BTN_HTML;
      return;
    }

    hideLoginBanner();
    showPanel(user);
    startAdminModules();
  });

  if (loginForm) {
    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      hideLoginBanner();

      const email = loginEmail ? loginEmail.value.trim() : '';
      const password = loginPassword ? loginPassword.value : '';

      if (!email || !password) {
        showLoginBanner('Completá tu correo y contraseña.', 'warning');
        return;
      }

      if (loginBtn) {
        loginBtn.disabled = true;
        loginBtn.innerHTML = '<span class="spinner" aria-hidden="true"></span><span>Ingresando...</span>';
      }

      try {
        await auth.signInWithEmailAndPassword(email, password);
        loginForm.reset();
      } catch (err) {
        showLoginBanner(getAuthErrorMessage(err?.code), 'error');
        if (loginBtn) {
          loginBtn.disabled = false;
          loginBtn.innerHTML = LOGIN_BTN_HTML;
        }
      }
    });
  }

  if (logoutBtn) {
    logoutBtn.addEventListener('click', async () => {
      try {
        hideBanner();
        await auth.signOut();
      } catch (err) {
        console.error('[Lucirte] Error al cerrar sesión:', err);
        showBanner('No pudimos cerrar la sesión. Intentá nuevamente.', 'error');
      }
    });
  }
}

initAuth();
