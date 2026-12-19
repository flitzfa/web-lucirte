// ============================================================
// admin/main.js — Entry point, banner, tabs y modal de confirmación
// Lucirte · Perfumes & Maquillaje
// ============================================================
import { hasFirebaseConfig, initFirebase } from '../firebase-config.js';

const MAX_WAIT_ATTEMPTS = 50; // 50 × 100 ms = 5 s

const BANNER_ICONS = {
  info: '<circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/>',
  success: '<path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>',
  warning: '<path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>',
  error: '<circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/>',
};

let bannerTimer = null;
let confirmResolver = null;
let tabsInitialized = false;
let bannerInitialized = false;
let confirmInitialized = false;

const $ = (id) => document.getElementById(id);

export function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (char) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;',
  })[char]);
}

// ============================================================
//   BANNER INTEGRADO (info | success | warning | error)
// ============================================================

export function hideBanner() {
  const banner = $('admin-banner');
  if (!banner) return;
  banner.hidden = true;
  if (bannerTimer) {
    clearTimeout(bannerTimer);
    bannerTimer = null;
  }
}

export function showBanner(message, type = 'info', durationMs = 7000) {
  const banner = $('admin-banner');
  const icon = $('admin-banner-icon');
  const text = $('admin-banner-text');
  if (!banner || !text) {
    console.info(`[Lucirte Admin · ${type}] ${message}`);
    return;
  }

  const safeType = BANNER_ICONS[type] ? type : 'info';
  banner.className = `admin-banner admin-banner--${safeType}`;
  if (icon) icon.innerHTML = BANNER_ICONS[safeType];
  text.textContent = message;
  banner.hidden = false;

  if (bannerTimer) {
    clearTimeout(bannerTimer);
    bannerTimer = null;
  }

  if (durationMs > 0) {
    bannerTimer = setTimeout(() => {
      hideBanner();
    }, durationMs);
  }
}

function initBanner() {
  if (bannerInitialized) return;
  bannerInitialized = true;
  const closeBtn = $('admin-banner-close');
  if (closeBtn) {
    closeBtn.addEventListener('click', hideBanner);
  }
}

// ============================================================
//   MODAL DE CONFIRMACIÓN PROPIO (reemplaza confirm() nativo)
// ============================================================

function resolveConfirm(result) {
  const modal = $('confirm-modal');
  if (modal) modal.hidden = true;
  if (!document.getElementById('product-modal') || document.getElementById('product-modal').hidden) {
    document.body.style.overflow = '';
  }
  if (confirmResolver) {
    const resolve = confirmResolver;
    confirmResolver = null;
    resolve(result);
  }
}

function initConfirmModal() {
  if (confirmInitialized) return;
  confirmInitialized = true;

  const modal = $('confirm-modal');
  const okBtn = $('confirm-ok-btn');
  const cancelBtn = $('confirm-cancel-btn');
  const closeBtn = $('confirm-close');

  if (okBtn) okBtn.addEventListener('click', () => resolveConfirm(true));
  if (cancelBtn) cancelBtn.addEventListener('click', () => resolveConfirm(false));
  if (closeBtn) closeBtn.addEventListener('click', () => resolveConfirm(false));
  if (modal) {
    modal.addEventListener('click', (e) => {
      if (e.target === modal) resolveConfirm(false);
    });
  }

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && modal && !modal.hidden) {
      resolveConfirm(false);
    }
  });
}

export function confirmAction({
  title = 'Confirmar acción',
  message = '¿Querés continuar?',
  confirmLabel = 'Eliminar',
  cancelLabel = 'Cancelar',
  danger = true,
} = {}) {
  initConfirmModal();

  const modal = $('confirm-modal');
  const titleEl = $('confirm-title');
  const msgEl = $('confirm-message');
  const okBtn = $('confirm-ok-btn');
  const cancelBtn = $('confirm-cancel-btn');

  if (!modal || !okBtn || !cancelBtn) {
    return Promise.resolve(false);
  }

  if (confirmResolver) {
    resolveConfirm(false);
  }

  if (titleEl) titleEl.textContent = title;
  if (msgEl) msgEl.textContent = message;
  okBtn.textContent = confirmLabel;
  cancelBtn.textContent = cancelLabel;
  okBtn.className = danger ? 'btn btn-danger' : 'btn btn-primary';

  modal.hidden = false;
  document.body.style.overflow = 'hidden';
  cancelBtn.focus();

  return new Promise((resolve) => {
    confirmResolver = resolve;
  });
}

// ============================================================
//   PESTAÑAS (Productos / Categorías)
// ============================================================

export function setActiveTab(tabName) {
  const tabs = document.querySelectorAll('.admin-tab[data-tab]');
  tabs.forEach((tab) => {
    const isActive = tab.dataset.tab === tabName;
    tab.setAttribute('aria-selected', String(isActive));
    const panel = $(tab.getAttribute('aria-controls'));
    if (panel) panel.hidden = !isActive;
  });
}

function initTabs() {
  if (tabsInitialized) return;
  tabsInitialized = true;

  const tabs = Array.from(document.querySelectorAll('.admin-tab[data-tab]'));
  tabs.forEach((tab, idx) => {
    tab.addEventListener('click', () => setActiveTab(tab.dataset.tab));
    tab.addEventListener('keydown', (e) => {
      if (e.key !== 'ArrowRight' && e.key !== 'ArrowLeft') return;
      e.preventDefault();
      const dir = e.key === 'ArrowRight' ? 1 : -1;
      const next = tabs[(idx + dir + tabs.length) % tabs.length];
      setActiveTab(next.dataset.tab);
      next.focus();
    });
  });
}

// ============================================================
//   ESPERA DEL SDK DE FIREBASE
// ============================================================

function firebaseSdkReady() {
  const sdk = typeof window !== 'undefined' ? window.firebase : null;
  return Boolean(sdk && typeof sdk.auth === 'function' && typeof sdk.firestore === 'function');
}

function waitForFirebaseSdk() {
  if (firebaseSdkReady()) return Promise.resolve(true);
  return new Promise((resolve) => {
    let attempts = 0;
    const timer = setInterval(() => {
      attempts += 1;
      if (firebaseSdkReady()) {
        clearInterval(timer);
        resolve(true);
      } else if (attempts >= MAX_WAIT_ATTEMPTS) {
        clearInterval(timer);
        resolve(false);
      }
    }, 100);
  });
}

async function startAdmin() {
  initBanner();
  initConfirmModal();
  initTabs();

  if (hasFirebaseConfig) {
    const sdkReady = await waitForFirebaseSdk();
    if (sdkReady) {
      initFirebase();
    } else {
      console.warn('[Lucirte] No se pudo cargar el SDK de Firebase.');
    }
  } else {
    console.info('[Lucirte] Panel sin credenciales de Firebase en .env.');
  }

  await import('./auth.js');
}

startAdmin();
