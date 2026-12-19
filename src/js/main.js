// ============================================================
// main.js — Entry point del catálogo público de Lucirte
// Lucirte · Perfumes & Maquillaje
// ============================================================

import { waitForFirebase } from './firebase-config.js';
import { initCart } from './cart.js';
import { initUI } from './ui.js';

function initHeaderScroll() {
  const header = document.getElementById('site-header');
  if (!header) return;
  const update = () => header.classList.toggle('is-scrolled', window.scrollY > 12);
  window.addEventListener('scroll', update, { passive: true });
  update();
}

function initConnectionStatus() {
  const banner = document.getElementById('connection-status');
  if (!banner) return;
  const update = () => {
    banner.hidden = navigator.onLine;
  };
  window.addEventListener('online', update);
  window.addEventListener('offline', update);
  update();
}

document.addEventListener('DOMContentLoaded', async () => {
  initHeaderScroll();
  initConnectionStatus();
  initCart();
  await waitForFirebase();
  initUI();
});
