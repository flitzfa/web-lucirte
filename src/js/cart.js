// ============================================================
// cart.js — Carrito persistente, drawer y pedido por WhatsApp
// Lucirte · Perfumes & Maquillaje
// ============================================================

import { getStoreConfig } from './firebase-config.js';

const STORAGE_KEY = 'lucirte_cart_v1';
const currency = new Intl.NumberFormat('es-AR', {
  style: 'currency',
  currency: 'ARS',
  maximumFractionDigits: 0,
});
const focusableSelector =
  'a[href], button:not([disabled]), select:not([disabled]), input:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

let cart = loadCart();
let drawer = null;
let overlay = null;
let confirmModal = null;
let lastFocusedElement = null;
let confirmLastFocus = null;
let toastTimer = null;

function formatARS(value) {
  return currency.format(Math.max(0, Number(value) || 0));
}

function safeText(value, fallback = '') {
  return typeof value === 'string' ? value : fallback;
}

function safeImageUrl(value) {
  if (!value || typeof value !== 'string') return '';
  if (/^data:image\/(svg\+xml|png|jpeg|webp);/i.test(value)) return value;
  try {
    const url = new URL(value, window.location.href);
    return ['http:', 'https:'].includes(url.protocol) ? url.href : '';
  } catch {
    return '';
  }
}

function makeElement(tag, className, text) {
  const el = document.createElement(tag);
  if (className) el.className = className;
  if (text !== undefined) el.textContent = text;
  return el;
}

function normalizeCartItem(item) {
  if (!item || typeof item !== 'object') return null;
  const id = safeText(item.id).trim();
  if (!id) return null;
  const quantity = Math.max(1, Math.min(99, Math.floor(Number(item.quantity) || 1)));
  const price = Math.max(0, Number(item.price) || 0);
  return {
    id,
    name: safeText(item.name, 'Producto').trim(),
    price,
    variant: safeText(item.variant, 'Único').trim() || 'Único',
    quantity,
    sku: safeText(item.sku).trim(),
    image: safeImageUrl(item.image),
  };
}

function loadCart() {
  try {
    const raw = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]');
    if (!Array.isArray(raw)) return [];
    return raw.map(normalizeCartItem).filter(Boolean);
  } catch {
    return [];
  }
}

function saveCart() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(cart));
  } catch {
    announce('No pudimos guardar el pedido en este dispositivo.');
  }
  renderCart();
}

export function announce(message) {
  const region = document.getElementById('toast-region');
  if (!region) return;
  window.clearTimeout(toastTimer);
  const toast = makeElement('div', 'toast', message);
  region.replaceChildren(toast);
  toastTimer = window.setTimeout(() => {
    toast.remove();
  }, 2600);
}

export function copyText(value) {
  if (navigator.clipboard?.writeText) {
    return navigator.clipboard.writeText(value);
  }
  return new Promise((resolve, reject) => {
    const area = document.createElement('textarea');
    area.value = value;
    area.setAttribute('readonly', '');
    area.style.position = 'fixed';
    area.style.opacity = '0';
    document.body.append(area);
    area.select();
    try {
      const ok = document.execCommand('copy');
      area.remove();
      if (ok) resolve();
      else reject(new Error('copy_failed'));
    } catch (error) {
      area.remove();
      reject(error);
    }
  });
}

function syncBodyScrollLock() {
  const productModal = document.getElementById('product-modal');
  const lightbox = document.getElementById('lightbox');
  const anyOpen =
    (drawer && !drawer.hidden) ||
    (confirmModal && !confirmModal.hidden) ||
    (productModal && !productModal.hidden) ||
    (lightbox && !lightbox.hidden);
  document.body.classList.toggle('modal-open', Boolean(anyOpen));
}

export function getProductCartQuantity(productId) {
  if (!productId) return 0;
  return cart.reduce((sum, item) => (item.id === productId ? sum + item.quantity : sum), 0);
}

export function addToCart(product, variant = 'Único', image = '', quantity = 1) {
  if (!product) return;
  const qty = Math.max(1, Math.min(99, Math.floor(Number(quantity) || 1)));
  const selectedVariant = safeText(variant, 'Único').trim() || 'Único';
  const existing = cart.find((item) => item.id === product.id && item.variant === selectedVariant);

  if (existing) {
    existing.quantity = Math.min(99, existing.quantity + qty);
    if (!existing.image) existing.image = safeImageUrl(image || product.image);
  } else {
    const nextItem = normalizeCartItem({
      id: product.id,
      name: product.name,
      price: product.price,
      variant: selectedVariant,
      quantity: qty,
      sku: product.sku,
      image: image || product.image,
    });
    if (nextItem) cart.push(nextItem);
  }

  saveCart();
  const variantLabel = selectedVariant !== 'Único' ? ` (${selectedVariant})` : '';
  announce(
    qty > 1
      ? `Agregaste ${qty} x ${product.name}${variantLabel} al pedido.`
      : `Agregaste ${product.name}${variantLabel} al pedido.`
  );
}

export function decrementProductInCart(productId, variant = 'Único') {
  const selectedVariant = safeText(variant, 'Único').trim() || 'Único';
  const index = cart.findIndex((item) => item.id === productId && item.variant === selectedVariant);
  if (index === -1) return;
  changeQuantity(index, -1);
}

function changeQuantity(index, delta) {
  const item = cart[index];
  if (!item) return;
  item.quantity += delta;
  if (item.quantity <= 0) {
    cart.splice(index, 1);
  } else if (item.quantity > 99) {
    item.quantity = 99;
  }
  saveCart();
}

function removeFromCart(index) {
  const item = cart[index];
  if (!item) return;
  cart.splice(index, 1);
  saveCart();
  announce(`${item.name} se quitó del pedido.`);
}

function createCartItemRow(item, index) {
  const row = makeElement('article', 'cart-item');

  if (item.image) {
    const thumb = document.createElement('img');
    thumb.className = 'cart-item-thumb';
    thumb.src = item.image;
    thumb.alt = item.name;
    thumb.width = 68;
    thumb.height = 68;
    thumb.loading = 'lazy';
    thumb.addEventListener(
      'error',
      () => {
        const placeholder = makeElement('div', 'cart-item-thumb cart-item-thumb--placeholder', 'L');
        placeholder.setAttribute('aria-hidden', 'true');
        thumb.replaceWith(placeholder);
      },
      { once: true }
    );
    row.append(thumb);
  } else {
    const placeholder = makeElement('div', 'cart-item-thumb cart-item-thumb--placeholder', 'L');
    placeholder.setAttribute('aria-hidden', 'true');
    row.append(placeholder);
  }

  const info = makeElement('div', 'cart-item-info');
  info.append(makeElement('h3', 'cart-item-title', item.name));

  const hasVariant = item.variant && item.variant !== 'Único';
  const metaParts = [];
  if (hasVariant) metaParts.push(item.variant);
  metaParts.push(`${formatARS(item.price)} c/u`);
  info.append(makeElement('p', 'cart-item-meta', metaParts.join(' · ')));

  const controls = makeElement('div', 'cart-item-controls');
  const stepper = makeElement('div', 'qty-stepper');
  stepper.setAttribute('role', 'group');
  stepper.setAttribute('aria-label', `Cantidad de ${item.name}`);

  const dec = makeElement('button', 'qty-btn', '−');
  dec.type = 'button';
  dec.setAttribute('aria-label', `Restar una unidad de ${item.name}`);
  dec.addEventListener('click', () => changeQuantity(index, -1));

  const val = makeElement('span', 'qty-value', String(item.quantity));
  val.setAttribute('aria-live', 'polite');

  const inc = makeElement('button', 'qty-btn', '+');
  inc.type = 'button';
  inc.setAttribute('aria-label', `Sumar una unidad de ${item.name}`);
  inc.addEventListener('click', () => changeQuantity(index, 1));

  stepper.append(dec, val, inc);

  const right = makeElement('div', 'cart-item-right');
  right.append(makeElement('strong', 'cart-item-price', formatARS(item.price * item.quantity)));

  const remove = makeElement('button', 'text-btn cart-item-remove', 'Quitar');
  remove.type = 'button';
  remove.setAttribute('aria-label', `Quitar ${item.name} del pedido`);
  remove.addEventListener('click', () => removeFromCart(index));
  right.append(remove);

  controls.append(stepper, right);
  info.append(controls);
  row.append(info);
  return row;
}

export function buildWhatsAppMessage() {
  const delivery =
    document.getElementById('delivery-method')?.value ||
    'Retiro / Ver sin compromiso en Porteña';
  const payment = document.getElementById('payment-method')?.value || 'Efectivo';

  let total = 0;
  const lines = ['Hola Lucirte! Quiero hacer este pedido:', ''];

  cart.forEach((item) => {
    const subtotal = item.price * item.quantity;
    total += subtotal;
    const variantSuffix = item.variant && item.variant !== 'Único' ? ` (${item.variant})` : '';
    lines.push(
      `- ${item.quantity} x ${item.name}${variantSuffix} (${formatARS(item.price)} c/u) = ${formatARS(subtotal)}`
    );
  });

  lines.push(
    '',
    `Total estimado: ${formatARS(total)}`,
    `Entrega: ${delivery}`,
    `Medio de pago: ${payment}`
  );

  return lines.join('\n');
}

function updateTransferDetails() {
  const { transfer } = getStoreConfig();
  const holderEl = document.getElementById('transfer-holder');
  const cbuRow = document.getElementById('transfer-cbu-row');
  const cbuEl = document.getElementById('transfer-cbu');
  const aliasRow = document.getElementById('transfer-alias-row');
  const aliasEl = document.getElementById('transfer-alias');

  if (holderEl) {
    holderEl.textContent = transfer.titular || 'A confirmar por WhatsApp (pendiente de cargar)';
  }
  if (cbuRow && cbuEl) {
    cbuEl.textContent = transfer.cbu;
    cbuRow.hidden = !transfer.cbu;
  }
  if (aliasRow && aliasEl) {
    aliasEl.textContent = transfer.alias;
    aliasRow.hidden = !transfer.alias;
  }
}

function updatePaymentInfo() {
  const payment = document.getElementById('payment-method')?.value || '';
  const transferInfo = document.getElementById('transfer-info');
  const transferTitle = document.getElementById('transfer-title');
  const transferNote = document.getElementById('transfer-note');
  const installmentsNote = document.getElementById('installments-note');
  const isTransfer = payment === 'Transferencia';
  const isInstallments = payment === 'En 2 veces (dentro de 1 mes)';

  if (installmentsNote) {
    installmentsNote.hidden = !isInstallments;
    if (isInstallments) {
      const totalPrice = cart.reduce((sum, item) => sum + item.price * item.quantity, 0);
      const halfPrice = Math.round(totalPrice / 2);
      const halfHint = halfPrice > 0 ? ` (por ejemplo, 2 pagos de ${formatARS(halfPrice)})` : '';
      installmentsNote.textContent =
        `Podés abonar en dos veces dentro de un mes${halfHint}. ` +
        'Si querés adelantar la primera parte por transferencia te dejamos los datos abajo, o coordiná en efectivo por WhatsApp. ' +
        'Pasado el mes, el monto se ajusta semanalmente.';
    }
  }

  if (transferInfo) {
    transferInfo.hidden = !(isTransfer || isInstallments);
    if (!transferInfo.hidden) {
      updateTransferDetails();
      if (transferTitle) {
        transferTitle.textContent = isInstallments
          ? 'Datos para transferir la primera parte (opcional)'
          : 'Datos de transferencia';
      }
      if (transferNote) {
        transferNote.textContent = isInstallments
          ? 'Si transferís ahora, enviá el comprobante por WhatsApp y coordinamos el resto.'
          : 'Después enviá el comprobante por WhatsApp.';
      }
    }
  }
}

function syncFallbackPreview() {
  const fallbackWrap = document.getElementById('whatsapp-fallback');
  const fallbackText = document.getElementById('whatsapp-fallback-text');
  if (!fallbackWrap || !fallbackText) return;

  if (!cart.length) {
    fallbackWrap.hidden = true;
    fallbackText.value = '';
    return;
  }
  fallbackText.value = buildWhatsAppMessage();
}

export function renderCart() {
  const countEl = document.getElementById('cart-count');
  const itemsEl = document.getElementById('cart-items');
  const totalEl = document.getElementById('cart-total-price');
  const clearBtn = document.getElementById('clear-cart-btn');
  const optionsEl = document.getElementById('cart-options');
  const checkoutBtn = document.getElementById('checkout-btn');
  const footerNote = document.getElementById('cart-footer-note');
  if (!countEl || !itemsEl || !totalEl) return;

  const { whatsappNumber } = getStoreConfig();
  const totalCount = cart.reduce((sum, item) => sum + item.quantity, 0);
  const totalPrice = cart.reduce((sum, item) => sum + item.price * item.quantity, 0);

  countEl.textContent = String(totalCount);
  countEl.setAttribute('aria-label', `${totalCount} ${totalCount === 1 ? 'producto' : 'productos'}`);
  countEl.closest('.cart-trigger')?.classList.toggle('has-items', totalCount > 0);
  totalEl.textContent = formatARS(totalPrice);

  const isEmpty = cart.length === 0;
  if (clearBtn) clearBtn.hidden = isEmpty;
  if (optionsEl) optionsEl.hidden = isEmpty;
  if (checkoutBtn) {
    checkoutBtn.disabled = isEmpty;
    checkoutBtn.textContent = whatsappNumber ? 'Enviar pedido por WhatsApp' : 'Preparar pedido';
  }
  if (footerNote) {
    footerNote.textContent = whatsappNumber
      ? 'El mensaje queda listo para que lo revises antes de enviarlo.'
      : 'Cuando se configure el WhatsApp de la tienda se abrirá directo; mientras tanto podés copiar el pedido.';
  }

  if (isEmpty) {
    const empty = makeElement('div', 'cart-empty');
    empty.append(
      makeElement('p', 'cart-empty-title', 'Tu pedido está vacío.'),
      makeElement('p', '', 'Elegí tus perfumes o labiales favoritos del catálogo para empezar.')
    );
    const keepBrowsing = makeElement('button', 'btn btn-secondary cart-empty-btn', 'Seguir mirando');
    keepBrowsing.type = 'button';
    keepBrowsing.addEventListener('click', closeCart);
    empty.append(keepBrowsing);
    itemsEl.replaceChildren(empty);
  } else {
    const fragment = document.createDocumentFragment();
    cart.forEach((item, index) => fragment.append(createCartItemRow(item, index)));
    itemsEl.replaceChildren(fragment);
  }

  syncFallbackPreview();
  updatePaymentInfo();
  window.dispatchEvent(new CustomEvent('lucirte:cart-changed'));
}

function sendOrder() {
  if (!cart.length) {
    announce('Sumá al menos un producto para enviar tu pedido.');
    return;
  }

  const message = buildWhatsAppMessage();
  const { whatsappNumber } = getStoreConfig();
  const fallbackWrap = document.getElementById('whatsapp-fallback');
  const fallbackText = document.getElementById('whatsapp-fallback-text');

  if (whatsappNumber) {
    if (fallbackWrap) fallbackWrap.hidden = true;
    window.open(
      `https://wa.me/${whatsappNumber}?text=${encodeURIComponent(message)}`,
      '_blank',
      'noopener,noreferrer'
    );
    return;
  }

  if (fallbackText) fallbackText.value = message;
  if (fallbackWrap) {
    fallbackWrap.hidden = false;
    fallbackWrap.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  }
  copyText(message)
    .then(() => announce('Pedido copiado. Pegalo en WhatsApp o Instagram para enviarlo.'))
    .catch(() => announce('Te dejamos el pedido listo abajo para copiarlo.'));
}

export function openCart() {
  if (!drawer || !drawer.hidden) return;
  lastFocusedElement = document.activeElement;
  drawer.hidden = false;
  drawer.setAttribute('aria-hidden', 'false');
  if (overlay) overlay.hidden = false;
  document.getElementById('cart-trigger')?.setAttribute('aria-expanded', 'true');
  syncBodyScrollLock();
  requestAnimationFrame(() => {
    document.getElementById('cart-close')?.focus();
  });
}

export function closeCart() {
  if (!drawer || drawer.hidden) return;
  closeAllCustomSelects();
  drawer.hidden = true;
  drawer.setAttribute('aria-hidden', 'true');
  if (overlay) overlay.hidden = true;
  document.getElementById('cart-trigger')?.setAttribute('aria-expanded', 'false');
  syncBodyScrollLock();
  lastFocusedElement?.focus?.({ preventScroll: true });
}

function openConfirmClear() {
  if (!cart.length || !confirmModal) return;
  confirmLastFocus = document.activeElement;
  confirmModal.hidden = false;
  confirmModal.setAttribute('aria-hidden', 'false');
  syncBodyScrollLock();
  requestAnimationFrame(() => {
    document.getElementById('confirm-cancel')?.focus();
  });
}

function closeConfirmClear(restoreFocus = true) {
  if (!confirmModal || confirmModal.hidden) return;
  confirmModal.hidden = true;
  confirmModal.setAttribute('aria-hidden', 'true');
  syncBodyScrollLock();
  if (restoreFocus) confirmLastFocus?.focus?.({ preventScroll: true });
}

function confirmClearCart() {
  cart = [];
  saveCart();
  closeConfirmClear(false);
  document.getElementById('cart-close')?.focus();
  announce('Vaciaste el pedido.');
}

function trapFocusIn(container, event, onEscape) {
  if (event.key === 'Escape') {
    event.stopPropagation();
    onEscape();
    return;
  }
  if (event.key !== 'Tab' || !container) return;
  const focusable = [...container.querySelectorAll(focusableSelector)].filter(
    (el) => !el.hidden && el.offsetParent !== null
  );
  if (!focusable.length) return;
  const first = focusable[0];
  const last = focusable[focusable.length - 1];
  if (event.shiftKey && document.activeElement === first) {
    event.preventDefault();
    last.focus();
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault();
    first.focus();
  }
}

let closeAllCustomSelects = () => {};

function initCustomSelects() {
  const selects = [...document.querySelectorAll('.custom-select')];
  if (!selects.length) return;

  const closeAll = (except = null) => {
    selects.forEach((wrap) => {
      if (wrap === except) return;
      const trigger = wrap.querySelector('.custom-select-trigger');
      const menu = wrap.querySelector('.custom-select-menu');
      wrap.classList.remove('is-open');
      trigger?.setAttribute('aria-expanded', 'false');
      if (menu) menu.hidden = true;
    });
  };
  closeAllCustomSelects = closeAll;

  selects.forEach((wrap) => {
    const trigger = wrap.querySelector('.custom-select-trigger');
    const menu = wrap.querySelector('.custom-select-menu');
    const hiddenInput = document.getElementById(wrap.dataset.selectTarget);
    const labelSpan = trigger?.querySelector('span');
    const options = [...wrap.querySelectorAll('.custom-select-option')];
    if (!trigger || !menu || !hiddenInput) return;

    // Solo responde a un clic completo (click) sobre el botón disparador,
    // nunca en pointerdown/mousedown ni haciendo clic en el label.
    trigger.addEventListener('click', (event) => {
      event.stopPropagation();
      const willOpen = menu.hidden;
      closeAll(willOpen ? wrap : null);
      wrap.classList.toggle('is-open', willOpen);
      trigger.setAttribute('aria-expanded', String(willOpen));
      menu.hidden = !willOpen;
    });

    options.forEach((option) => {
      option.addEventListener('click', (event) => {
        event.stopPropagation();
        const value = option.dataset.value || '';
        hiddenInput.value = value;
        if (labelSpan) labelSpan.textContent = option.textContent.trim();
        options.forEach((opt) => opt.setAttribute('aria-selected', String(opt === option)));
        closeAll();
        hiddenInput.dispatchEvent(new Event('change', { bubbles: true }));
        trigger.focus();
      });
    });
  });

  drawer?.addEventListener('click', (event) => {
    if (!event.target.closest('.custom-select')) closeAll();
  });

  drawer?.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && selects.some((wrap) => wrap.classList.contains('is-open'))) {
      event.stopPropagation();
      closeAll();
    }
  });
}

function bindCopyButton(buttonId, getValue, label) {
  const button = document.getElementById(buttonId);
  if (!button) return;
  button.addEventListener('click', () => {
    const value = getValue();
    if (!value) return;
    copyText(value)
      .then(() => {
        const original = button.textContent;
        button.textContent = 'Copiado';
        announce(`${label} copiado.`);
        window.setTimeout(() => {
          button.textContent = original;
        }, 1600);
      })
      .catch(() => {
        announce(`No pudimos copiar el ${label.toLowerCase()}.`);
      });
  });
}

export function initCart() {
  drawer = document.getElementById('cart-drawer');
  overlay = document.getElementById('cart-overlay');
  confirmModal = document.getElementById('confirm-modal');

  document.getElementById('cart-trigger')?.addEventListener('click', openCart);
  document.getElementById('cart-close')?.addEventListener('click', closeCart);
  overlay?.addEventListener('click', closeCart);

  document.getElementById('clear-cart-btn')?.addEventListener('click', openConfirmClear);
  document.getElementById('confirm-cancel')?.addEventListener('click', () => closeConfirmClear());
  document.getElementById('confirm-accept')?.addEventListener('click', confirmClearCart);
  confirmModal?.addEventListener('click', (event) => {
    if (event.target === confirmModal) closeConfirmClear();
  });
  confirmModal?.addEventListener('keydown', (event) => {
    trapFocusIn(confirmModal, event, closeConfirmClear);
  });

  drawer?.addEventListener('keydown', (event) => {
    trapFocusIn(drawer, event, closeCart);
  });

  document.getElementById('payment-method')?.addEventListener('change', () => {
    updatePaymentInfo();
    syncFallbackPreview();
  });
  document.getElementById('delivery-method')?.addEventListener('change', syncFallbackPreview);

  document.getElementById('checkout-btn')?.addEventListener('click', sendOrder);
  document.getElementById('copy-order-btn')?.addEventListener('click', () => {
    if (!cart.length) return;
    copyText(buildWhatsAppMessage())
      .then(() => announce('Pedido copiado. Ya lo podés pegar en WhatsApp o Instagram.'))
      .catch(() => announce('Seleccioná el texto y copialo manualmente.'));
  });

  bindCopyButton('copy-cbu-btn', () => getStoreConfig().transfer.cbu, 'CVU');
  bindCopyButton('copy-alias-btn', () => getStoreConfig().transfer.alias, 'Alias');

  initCustomSelects();

  window.addEventListener('storage', (event) => {
    if (event.key !== STORAGE_KEY) return;
    cart = loadCart();
    renderCart();
  });

  renderCart();
}
