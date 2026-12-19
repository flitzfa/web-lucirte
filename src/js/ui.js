// ============================================================
// ui.js — Renderizado de catálogo, filtros, modal y lightbox
// Lucirte · Perfumes & Maquillaje
// ============================================================

import {
  PRODUCTS,
  CATEGORIES,
  ENABLE_STOCK,
  GITHUB_IMAGES_PAGES_BASE,
  GITHUB_IMAGES_CDN_BASE,
  GITHUB_IMAGES_RAW_BASE,
  getDb,
  hasFirebaseConfig,
} from './firebase-config.js';
import { DEMO_PRODUCTS, DEMO_CATEGORIES } from './demo-catalog.js';
import { addToCart, announce, copyText, getProductCartQuantity } from './cart.js';

const CACHE_KEY = 'lucirte_catalog_cache_v1';
const PRODUCTS_PER_PAGE = 24;

const currency = new Intl.NumberFormat('es-AR', {
  style: 'currency',
  currency: 'ARS',
  maximumFractionDigits: 0,
});
const focusableSelector =
  'a[href], button:not([disabled]), select:not([disabled]), input:not([disabled]), [tabindex]:not([tabindex="-1"])';

let currentCategory = 'todos';
let currentSearch = '';
let productsLimit = PRODUCTS_PER_PAGE;
let filteredProducts = [];
let productsLoaded = false;
let productsError = null;
let unsubscribeProducts = null;
let unsubscribeCategories = null;
let demoMode = false;
let pendingProductId = '';

// Estado del modal de producto
let activeProduct = null;
let activeVariant = '';
let activeQuantity = 1;
let activeImages = [];
let activeImageIndex = 0;
let modalLastFocus = null;

// Estado del lightbox
let lightboxLastFocus = null;

function formatARS(value) {
  return currency.format(Math.max(0, Number(value) || 0));
}

function makeElement(tag, className, text) {
  const el = document.createElement(tag);
  if (className) el.className = className;
  if (text !== undefined) el.textContent = text;
  return el;
}

function normalizeText(value) {
  return String(value || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim();
}

function safeString(value, fallback = '') {
  return typeof value === 'string' ? value.trim() || fallback : fallback;
}

function safeUrl(value, fallback = '') {
  if (!value || typeof value !== 'string') return fallback;
  if (/^data:image\/(svg\+xml|png|jpeg|webp);/i.test(value)) return value;
  try {
    const url = new URL(value, window.location.href);
    return ['http:', 'https:'].includes(url.protocol) ? url.href : fallback;
  } catch {
    return fallback;
  }
}

function timestampValue(value) {
  if (value?.toMillis) return value.toMillis();
  if (typeof value === 'number') return value;
  const parsed = Date.parse(value);
  return Number.isNaN(parsed) ? 0 : parsed;
}

function normalizeProduct(id, data = {}) {
  const variants =
    Array.isArray(data.variants) && data.variants.length
      ? data.variants.map((v) => safeString(v)).filter(Boolean)
      : ['Único'];

  const variantImages = {};
  if (data.variantImages && typeof data.variantImages === 'object') {
    Object.entries(data.variantImages).forEach(([key, value]) => {
      const cleanKey = safeString(key);
      const cleanUrl = safeUrl(value);
      if (cleanKey && cleanUrl) variantImages[cleanKey] = cleanUrl;
    });
  }

  const images = [];
  if (Array.isArray(data.images)) {
    data.images.forEach((url) => {
      const clean = safeUrl(url);
      if (clean && !images.includes(clean)) images.push(clean);
    });
  }
  const primaryImage = safeUrl(data.image, images[0] || '');
  if (primaryImage && !images.includes(primaryImage)) {
    images.unshift(primaryImage);
  }

  const category = safeString(data.category, 'Sin categoría');
  const outOfStockVariants = Array.isArray(data.outOfStockVariants)
    ? data.outOfStockVariants.map((v) => safeString(v)).filter(Boolean)
    : [];

  return {
    id: safeString(id),
    name: safeString(data.name, 'Producto sin nombre'),
    category,
    categoryKey: normalizeText(category),
    price: Math.max(0, Number(data.price) || 0),
    description: safeString(data.description),
    sku: safeString(data.sku),
    image: primaryImage,
    images,
    variants,
    variantImages,
    stock: data.stock !== undefined ? Number(data.stock) : 999,
    createdAt: timestampValue(data.createdAt),
    paused: Boolean(data.paused),
    outOfStockVariants,
  };
}

function isVariantOutOfStock(product, variant) {
  if (!product || !Array.isArray(product.outOfStockVariants)) return false;
  return product.outOfStockVariants.includes(variant);
}

function isProductSoldOut(product) {
  if (!product) return true;
  if (ENABLE_STOCK && product.stock <= 0) return true;
  if (Array.isArray(product.variants) && product.variants.length > 0) {
    return product.variants.every((variant) => isVariantOutOfStock(product, variant));
  }
  return false;
}

function getImageForVariant(product, variant) {
  return safeUrl(product?.variantImages?.[variant], product?.image || product?.images?.[0] || '');
}

function getProductGallery(product, variant) {
  const gallery = [];
  const variantImg = getImageForVariant(product, variant);
  if (variantImg) gallery.push(variantImg);

  if (Array.isArray(product?.images)) {
    product.images.forEach((url) => {
      if (url && !gallery.includes(url)) gallery.push(url);
    });
  }
  if (product?.variantImages) {
    Object.values(product.variantImages).forEach((url) => {
      if (url && !gallery.includes(url)) gallery.push(url);
    });
  }
  return gallery;
}

function imageCandidates(value) {
  const url = safeUrl(value);
  if (!url) return [];
  if (!url.startsWith(GITHUB_IMAGES_PAGES_BASE)) return [url];
  const path = url.slice(GITHUB_IMAGES_PAGES_BASE.length);
  return [url, `${GITHUB_IMAGES_CDN_BASE}${path}`, `${GITHUB_IMAGES_RAW_BASE}${path}`];
}

function nextImageSource(img, backupUrl = '') {
  const tried = new Set((img.dataset.triedSources || '').split('\n').filter(Boolean));
  tried.add(img.src);
  const next = [
    ...imageCandidates(img.dataset.originalSrc || img.src),
    ...imageCandidates(backupUrl),
  ].find((url) => !tried.has(url));
  if (next) tried.add(next);
  img.dataset.triedSources = [...tried].join('\n');
  return next || '';
}

function attachImageFallback(img, backupUrl = '') {
  img.dataset.originalSrc = img.src;
  img.addEventListener('error', () => {
    const next = nextImageSource(img, backupUrl);
    if (next) {
      img.src = next;
    }
  });
}

function syncBodyScrollLock() {
  const modal = document.getElementById('product-modal');
  const lightbox = document.getElementById('lightbox');
  const cartDrawer = document.getElementById('cart-drawer');
  const confirmModal = document.getElementById('confirm-modal');
  const anyOpen =
    (modal && !modal.hidden) ||
    (lightbox && !lightbox.hidden) ||
    (cartDrawer && !cartDrawer.hidden) ||
    (confirmModal && !confirmModal.hidden);
  document.body.classList.toggle('modal-open', Boolean(anyOpen));
}

// ============================================================
// Cache local en localStorage (para modo offline con Firestore)
// ============================================================

function saveCatalogCache() {
  if (demoMode) return;
  try {
    localStorage.setItem(
      CACHE_KEY,
      JSON.stringify({
        savedAt: Date.now(),
        products: PRODUCTS,
        categories: CATEGORIES,
      })
    );
  } catch {
    // Si el almacenamiento está lleno, continuamos sin romper la app.
  }
}

function loadCatalogCache() {
  try {
    const raw = JSON.parse(localStorage.getItem(CACHE_KEY) || 'null');
    if (!raw || !Array.isArray(raw.products) || !raw.products.length) return false;
    PRODUCTS.length = 0;
    raw.products.forEach((item) => {
      const normalized = normalizeProduct(item.id, item);
      if (!normalized.paused) PRODUCTS.push(normalized);
    });
    if (Array.isArray(raw.categories)) {
      CATEGORIES.length = 0;
      raw.categories.forEach((cat) => {
        if (cat?.name) CATEGORIES.push({ id: safeString(cat.id), name: safeString(cat.name) });
      });
    }
    return PRODUCTS.length > 0;
  } catch {
    return false;
  }
}

// ============================================================
// Estado en URL
// ============================================================

function readStateFromUrl() {
  const params = new URLSearchParams(window.location.search);
  currentSearch = safeString(params.get('buscar'));
  currentCategory = safeString(params.get('categoria'), 'todos');
  pendingProductId = safeString(params.get('producto'));

  const banner = document.getElementById('demo-banner');
  if (banner && params.get('demo') === '0') {
    banner.dataset.dismissed = 'true';
  }

  const input = document.getElementById('search-input');
  if (input) input.value = currentSearch;
  updateClearSearchButton();
}

function writeStateToUrl() {
  const url = new URL(window.location.href);
  if (currentSearch) url.searchParams.set('buscar', currentSearch);
  else url.searchParams.delete('buscar');

  if (currentCategory && normalizeText(currentCategory) !== 'todos') {
    url.searchParams.set('categoria', currentCategory);
  } else {
    url.searchParams.delete('categoria');
  }

  if (activeProduct?.id) url.searchParams.set('producto', activeProduct.id);
  else url.searchParams.delete('producto');

  window.history.replaceState({}, '', url);
}

// ============================================================
// Categorías y búsqueda
// ============================================================

function toggleDemoBanner(visible) {
  const banner = document.getElementById('demo-banner');
  if (!banner) return;
  banner.hidden = !visible || banner.dataset.dismissed === 'true';
}

function createCategoryTab(label, value) {
  const isSelected = normalizeText(currentCategory) === normalizeText(value);
  const btn = makeElement('button', isSelected ? 'category-tab is-active' : 'category-tab', label);
  btn.type = 'button';
  btn.setAttribute('role', 'tab');
  btn.setAttribute('aria-selected', String(isSelected));
  btn.dataset.category = value;
  btn.addEventListener('click', () => {
    currentCategory = value;
    productsLimit = PRODUCTS_PER_PAGE;
    renderCategoryFilters();
    applyFilters();
    writeStateToUrl();
  });
  return btn;
}

function renderCategoryFilters() {
  const container = document.getElementById('category-filters');
  if (!container) return;

  const fragment = document.createDocumentFragment();
  fragment.append(createCategoryTab('Todas', 'todos'));

  const seen = new Set();
  CATEGORIES.forEach((cat) => {
    const key = normalizeText(cat.name);
    if (!key || seen.has(key)) return;
    seen.add(key);
    fragment.append(createCategoryTab(cat.name, cat.name));
  });

  container.replaceChildren(fragment);
}

function updateClearSearchButton() {
  const input = document.getElementById('search-input');
  const clearBtn = document.getElementById('clear-search-btn');
  if (clearBtn) clearBtn.hidden = !input?.value;
}

function updateCatalogSummary(count) {
  const summary = document.getElementById('catalog-summary');
  if (!summary) return;
  if (!productsLoaded || productsError) {
    summary.textContent = '';
    return;
  }
  const parts = [`${count} ${count === 1 ? 'producto' : 'productos'}`];
  if (normalizeText(currentCategory) !== 'todos') {
    parts.push(`en ${currentCategory}`);
  }
  if (currentSearch) {
    parts.push(`para "${currentSearch}"`);
  }
  summary.textContent = parts.join(' ');
}

function applyFilters() {
  const searchKey = normalizeText(currentSearch);
  const categoryKey = normalizeText(currentCategory);

  filteredProducts = PRODUCTS.filter((product) => {
    const matchesCategory = categoryKey === 'todos' || product.categoryKey === categoryKey;
    if (!matchesCategory) return false;
    if (!searchKey) return true;
    const haystack = normalizeText(
      `${product.name} ${product.category} ${product.sku} ${product.description} ${product.variants.join(' ')}`
    );
    return haystack.includes(searchKey);
  }).sort((a, b) => b.createdAt - a.createdAt);

  renderCatalogGrid();
}

// ============================================================
// Grilla de productos y tarjetas
// ============================================================

function createProductCard(product) {
  const card = makeElement('article', 'product-card');
  card.dataset.productId = product.id;

  const hasVariants = product.variants.length > 1;
  const soldOut = isProductSoldOut(product);
  const firstVariant = product.variants.find((v) => !isVariantOutOfStock(product, v)) || product.variants[0] || 'Único';

  // Media 1:1
  const mediaBtn = makeElement('button', 'product-media');
  mediaBtn.type = 'button';
  mediaBtn.setAttribute('aria-label', `Ver detalle de ${product.name}`);

  const imgSrc = getImageForVariant(product, firstVariant);
  if (imgSrc) {
    const img = document.createElement('img');
    img.src = imgSrc;
    img.alt = product.name;
    img.width = 600;
    img.height = 600;
    img.loading = 'lazy';
    img.decoding = 'async';
    attachImageFallback(img, product.image);
    mediaBtn.append(img);
  }
  mediaBtn.addEventListener('click', () => openProductModal(product));

  // Cuerpo
  const body = makeElement('div', 'product-body');
  body.append(makeElement('p', 'product-category', product.category));

  const title = makeElement('h3', 'product-name', product.name);
  title.tabIndex = 0;
  title.addEventListener('click', () => openProductModal(product));
  title.addEventListener('keydown', (event) => {
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      openProductModal(product);
    }
  });
  body.append(title);

  body.append(makeElement('p', 'product-price', formatARS(product.price)));

  // Acciones
  const actions = makeElement('div', 'product-actions');
  const inCartQty = getProductCartQuantity(product.id);

  if (soldOut) {
    const outBtn = makeElement('button', 'product-add-btn', 'Sin stock');
    outBtn.type = 'button';
    outBtn.disabled = true;
    actions.append(outBtn);
  } else if (hasVariants) {
    const label = inCartQty > 0 ? `Elegir tono (${inCartQty})` : 'Elegir tono / opción';
    const chooseBtn = makeElement('button', 'product-add-btn product-add-btn--options', label);
    chooseBtn.type = 'button';
    chooseBtn.addEventListener('click', () => openProductModal(product));
    actions.append(chooseBtn);
  } else {
    // Selector de cantidad directamente en tarjetas de 1 opción
    let selectedQty = 1;
    const stepper = makeElement('div', 'qty-stepper');
    stepper.setAttribute('role', 'group');
    stepper.setAttribute('aria-label', `Cantidad para ${product.name}`);

    const decBtn = makeElement('button', 'qty-btn', '−');
    decBtn.type = 'button';
    decBtn.setAttribute('aria-label', `Restar una unidad de ${product.name}`);

    const qtyVal = makeElement('span', 'qty-value', '1');
    qtyVal.setAttribute('aria-live', 'polite');

    const incBtn = makeElement('button', 'qty-btn', '+');
    incBtn.type = 'button';
    incBtn.setAttribute('aria-label', `Sumar una unidad de ${product.name}`);

    decBtn.addEventListener('click', () => {
      if (selectedQty > 1) {
        selectedQty -= 1;
        qtyVal.textContent = String(selectedQty);
      }
    });

    incBtn.addEventListener('click', () => {
      if (selectedQty < 99) {
        selectedQty += 1;
        qtyVal.textContent = String(selectedQty);
      }
    });

    stepper.append(decBtn, qtyVal, incBtn);

    const addBtn = makeElement('button', 'product-add-btn', inCartQty > 0 ? `Agregar (${inCartQty})` : 'Agregar');
    addBtn.type = 'button';
    addBtn.dataset.role = 'card-add-btn';
    addBtn.addEventListener('click', () => {
      addToCart(product, firstVariant, getImageForVariant(product, firstVariant), selectedQty);
      selectedQty = 1;
      qtyVal.textContent = '1';
    });

    actions.append(stepper, addBtn);
  }

  body.append(actions);
  card.append(mediaBtn, body);
  return card;
}

function syncCardCartBadges() {
  document.querySelectorAll('.product-card[data-product-id]').forEach((card) => {
    const product = PRODUCTS.find((p) => p.id === card.dataset.productId);
    if (!product) return;
    const inCartQty = getProductCartQuantity(product.id);
    if (product.variants.length > 1) {
      const btn = card.querySelector('.product-add-btn--options');
      if (btn && !btn.disabled) {
        btn.textContent = inCartQty > 0 ? `Elegir tono (${inCartQty})` : 'Elegir tono / opción';
      }
    } else {
      const btn = card.querySelector('[data-role="card-add-btn"]');
      if (btn && !btn.disabled) {
        btn.textContent = inCartQty > 0 ? `Agregar (${inCartQty})` : 'Agregar';
      }
    }
  });
}

function renderCatalogGrid() {
  const grid = document.getElementById('catalog-grid');
  const loadMoreWrap = document.getElementById('load-more-container');
  if (!grid || !loadMoreWrap) return;

  grid.setAttribute('aria-busy', 'false');
  loadMoreWrap.replaceChildren();

  if (productsError && !PRODUCTS.length) {
    const empty = makeElement('div', 'catalog-empty');
    empty.append(
      makeElement('h3', '', 'No pudimos cargar el catálogo'),
      makeElement('p', '', 'Revisá tu conexión e intentá nuevamente.')
    );
    const retryBtn = makeElement('button', 'btn btn-secondary', 'Reintentar');
    retryBtn.type = 'button';
    retryBtn.addEventListener('click', loadCatalog);
    empty.append(retryBtn);
    grid.replaceChildren(empty);
    updateCatalogSummary(0);
    return;
  }

  if (!productsLoaded) return;

  if (!filteredProducts.length) {
    const empty = makeElement('div', 'catalog-empty');
    empty.append(
      makeElement('h3', '', 'No encontramos productos'),
      makeElement('p', '', 'Probá con otra búsqueda o elegí otra categoría.')
    );
    const resetBtn = makeElement('button', 'btn btn-secondary', 'Ver todo el catálogo');
    resetBtn.type = 'button';
    resetBtn.addEventListener('click', () => {
      currentSearch = '';
      currentCategory = 'todos';
      productsLimit = PRODUCTS_PER_PAGE;
      const input = document.getElementById('search-input');
      if (input) input.value = '';
      updateClearSearchButton();
      renderCategoryFilters();
      applyFilters();
      writeStateToUrl();
    });
    empty.append(resetBtn);
    grid.replaceChildren(empty);
    updateCatalogSummary(0);
    return;
  }

  const visible = filteredProducts.slice(0, productsLimit);
  const fragment = document.createDocumentFragment();
  visible.forEach((product) => fragment.append(createProductCard(product)));
  grid.replaceChildren(fragment);

  updateCatalogSummary(filteredProducts.length);

  const remaining = filteredProducts.length - visible.length;
  if (remaining > 0) {
    const moreBtn = makeElement(
      'button',
      'btn btn-secondary',
      `Ver ${Math.min(PRODUCTS_PER_PAGE, remaining)} productos más`
    );
    moreBtn.type = 'button';
    moreBtn.addEventListener('click', () => {
      productsLimit += PRODUCTS_PER_PAGE;
      renderCatalogGrid();
    });
    loadMoreWrap.append(moreBtn);
  }
}

// ============================================================
// Modal de producto y carrusel
// ============================================================

function renderModalGallery() {
  const img = document.getElementById('modal-image');
  const prevBtn = document.getElementById('modal-prev-btn');
  const nextBtn = document.getElementById('modal-next-btn');
  const dotsWrap = document.getElementById('modal-dots');
  if (!img || !activeProduct) return;

  const src = activeImages[activeImageIndex] || activeProduct.image || '';
  if (src) {
    delete img.dataset.triedSources;
    img.src = src;
    img.dataset.originalSrc = src;
    img.alt = `${activeProduct.name}${activeVariant && activeVariant !== 'Único' ? ` - ${activeVariant}` : ''}`;
  }

  const hasMultiple = activeImages.length > 1;
  if (prevBtn) prevBtn.hidden = !hasMultiple;
  if (nextBtn) nextBtn.hidden = !hasMultiple;

  if (dotsWrap) {
    dotsWrap.hidden = !hasMultiple;
    if (hasMultiple) {
      const fragment = document.createDocumentFragment();
      activeImages.forEach((_, idx) => {
        const dot = makeElement('button', idx === activeImageIndex ? 'modal-dot is-active' : 'modal-dot');
        dot.type = 'button';
        dot.setAttribute('aria-label', `Ver foto ${idx + 1} de ${activeImages.length}`);
        dot.addEventListener('click', () => {
          activeImageIndex = idx;
          renderModalGallery();
        });
        fragment.append(dot);
      });
      dotsWrap.replaceChildren(fragment);
    } else {
      dotsWrap.replaceChildren();
    }
  }
}

function updateModalSelectionUI() {
  if (!activeProduct) return;
  const selectionEl = document.getElementById('modal-selection');
  const addBtn = document.getElementById('modal-add-btn');
  const qtyValue = document.getElementById('modal-qty-value');
  const qtyDec = document.getElementById('modal-qty-dec');
  const unavailable = isProductSoldOut(activeProduct) || isVariantOutOfStock(activeProduct, activeVariant);

  if (selectionEl) {
    selectionEl.textContent =
      activeProduct.variants.length > 1
        ? `Opción seleccionada: ${activeVariant}${unavailable ? ' (Sin stock)' : ''}`
        : '';
  }

  if (qtyValue) qtyValue.textContent = String(activeQuantity);
  if (qtyDec) qtyDec.disabled = activeQuantity <= 1 || unavailable;

  if (addBtn) {
    addBtn.disabled = unavailable;
    if (unavailable) {
      addBtn.textContent = activeProduct.variants.length > 1 ? 'Opción sin stock' : 'Sin stock';
    } else {
      addBtn.textContent =
        activeQuantity > 1 ? `Agregar ${activeQuantity} al pedido` : 'Agregar al pedido';
    }
  }
}

function renderModalVariants(product) {
  const fieldset = document.getElementById('modal-variants-fieldset');
  const list = document.getElementById('modal-variants');
  if (!fieldset || !list) return;

  const hasMultiple = product.variants.length > 1;
  fieldset.hidden = !hasMultiple;
  if (!hasMultiple) {
    list.replaceChildren();
    return;
  }

  const fragment = document.createDocumentFragment();
  product.variants.forEach((variant) => {
    const out = isVariantOutOfStock(product, variant);
    const isSelected = variant === activeVariant;
    const btn = makeElement(
      'button',
      isSelected ? 'variant-option is-selected' : 'variant-option',
      out ? `${variant} (Sin stock)` : variant
    );
    btn.type = 'button';
    btn.setAttribute('role', 'radio');
    btn.setAttribute('aria-checked', String(isSelected));
    btn.addEventListener('click', () => {
      activeVariant = variant;
      activeQuantity = 1;
      activeImages = getProductGallery(product, variant);
      activeImageIndex = 0;
      list.querySelectorAll('.variant-option').forEach((option) => {
        const selected = option === btn;
        option.classList.toggle('is-selected', selected);
        option.setAttribute('aria-checked', String(selected));
      });
      renderModalGallery();
      updateModalSelectionUI();
    });
    fragment.append(btn);
  });

  list.replaceChildren(fragment);
}

function openProductModal(product) {
  const modal = document.getElementById('product-modal');
  const overlay = document.getElementById('modal-overlay');
  if (!modal || !overlay || !product) return;

  activeProduct = product;
  activeQuantity = 1;
  activeVariant =
    product.variants.find((v) => !isVariantOutOfStock(product, v)) || product.variants[0] || 'Único';
  activeImages = getProductGallery(product, activeVariant);
  activeImageIndex = 0;
  modalLastFocus = document.activeElement;

  const catEl = document.getElementById('modal-category');
  const titleEl = document.getElementById('modal-title');
  const priceEl = document.getElementById('modal-price');
  const descEl = document.getElementById('modal-description');

  if (catEl) catEl.textContent = product.category;
  if (titleEl) titleEl.textContent = product.name;
  if (priceEl) priceEl.textContent = formatARS(product.price);
  if (descEl) {
    descEl.textContent = product.description || '';
    descEl.hidden = !product.description;
  }

  renderModalVariants(product);
  renderModalGallery();
  updateModalSelectionUI();
  writeStateToUrl();

  overlay.hidden = false;
  modal.hidden = false;
  modal.setAttribute('aria-hidden', 'false');
  syncBodyScrollLock();

  requestAnimationFrame(() => {
    document.getElementById('modal-close')?.focus();
  });
}

function closeProductModal() {
  const modal = document.getElementById('product-modal');
  const overlay = document.getElementById('modal-overlay');
  if (!modal || modal.hidden) return;

  activeProduct = null;
  writeStateToUrl();

  modal.hidden = true;
  modal.setAttribute('aria-hidden', 'true');
  if (overlay) overlay.hidden = true;
  syncBodyScrollLock();
  modalLastFocus?.focus?.({ preventScroll: true });
}

// ============================================================
// Lightbox de imágenes
// ============================================================

function renderLightboxImage() {
  const img = document.getElementById('lightbox-image');
  const prevBtn = document.getElementById('lightbox-prev');
  const nextBtn = document.getElementById('lightbox-next');
  if (!img || !activeImages.length) return;

  img.src = activeImages[activeImageIndex] || activeImages[0];
  img.alt = activeProduct ? activeProduct.name : 'Imagen ampliada';

  const hasMultiple = activeImages.length > 1;
  if (prevBtn) prevBtn.hidden = !hasMultiple;
  if (nextBtn) nextBtn.hidden = !hasMultiple;
}

function openLightbox() {
  const lightbox = document.getElementById('lightbox');
  if (!lightbox || !activeImages.length) return;

  lightboxLastFocus = document.activeElement;
  renderLightboxImage();
  lightbox.hidden = false;
  lightbox.setAttribute('aria-hidden', 'false');
  syncBodyScrollLock();

  requestAnimationFrame(() => {
    document.getElementById('lightbox-close')?.focus();
  });
}

function closeLightbox() {
  const lightbox = document.getElementById('lightbox');
  if (!lightbox || lightbox.hidden) return;

  lightbox.hidden = true;
  lightbox.setAttribute('aria-hidden', 'true');
  syncBodyScrollLock();
  lightboxLastFocus?.focus?.({ preventScroll: true });
}

function stepGallery(delta) {
  if (activeImages.length <= 1) return;
  activeImageIndex = (activeImageIndex + delta + activeImages.length) % activeImages.length;
  renderModalGallery();
  const lightbox = document.getElementById('lightbox');
  if (lightbox && !lightbox.hidden) {
    renderLightboxImage();
  }
}

// ============================================================
// Carga de datos (Firestore con cache o modo demo)
// ============================================================

function openPendingProduct() {
  if (!pendingProductId) return;
  const target = PRODUCTS.find((p) => p.id === pendingProductId);
  pendingProductId = '';
  if (target) openProductModal(target);
}

function activateDemoMode() {
  demoMode = true;
  PRODUCTS.length = 0;
  CATEGORIES.length = 0;
  DEMO_PRODUCTS.forEach((item) => PRODUCTS.push(normalizeProduct(item.id, item)));
  DEMO_CATEGORIES.forEach((cat) => CATEGORIES.push({ ...cat }));
  productsLoaded = true;
  productsError = null;
  toggleDemoBanner(true);
  renderCategoryFilters();
  applyFilters();
  openPendingProduct();
}

export function loadCatalog() {
  unsubscribeProducts?.();
  unsubscribeCategories?.();

  const db = getDb();
  if (!hasFirebaseConfig || !db) {
    activateDemoMode();
    return;
  }

  demoMode = false;
  toggleDemoBanner(false);
  productsError = null;

  // Mostrar cache offline de inmediato si existe mientras llega Firestore
  if (loadCatalogCache()) {
    productsLoaded = true;
    renderCategoryFilters();
    applyFilters();
    openPendingProduct();
  } else {
    productsLoaded = false;
    const grid = document.getElementById('catalog-grid');
    if (grid) grid.setAttribute('aria-busy', 'true');
  }

  unsubscribeCategories = db.collection('categories').onSnapshot(
    (snapshot) => {
      CATEGORIES.length = 0;
      snapshot.forEach((doc) => {
        const data = doc.data() || {};
        const name = safeString(data.name);
        if (name) CATEGORIES.push({ id: safeString(doc.id), name });
      });
      renderCategoryFilters();
      saveCatalogCache();
    },
    (error) => {
      console.warn('[Lucirte] Error al leer categorías de Firestore.', error);
    }
  );

  unsubscribeProducts = db.collection('products').onSnapshot(
    (snapshot) => {
      PRODUCTS.length = 0;
      snapshot.forEach((doc) => {
        const product = normalizeProduct(doc.id, doc.data());
        if (!product.paused) PRODUCTS.push(product);
      });
      productsLoaded = true;
      productsError = null;
      applyFilters();
      saveCatalogCache();
      openPendingProduct();
    },
    (error) => {
      console.warn('[Lucirte] Error al leer productos de Firestore.', error);
      productsError = error;
      if (!PRODUCTS.length && !loadCatalogCache()) {
        productsLoaded = true;
        renderCatalogGrid();
      }
    }
  );
}

// ============================================================
// Inicialización de listeners
// ============================================================

function trapFocus(container, event, onEscape) {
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

export function initUI() {
  readStateFromUrl();

  // Cierre del banner demo
  const banner = document.getElementById('demo-banner');
  document.getElementById('demo-banner-close')?.addEventListener('click', () => {
    if (!banner) return;
    banner.hidden = true;
    banner.dataset.dismissed = 'true';
  });

  // Buscador
  const searchInput = document.getElementById('search-input');
  searchInput?.addEventListener('input', (event) => {
    currentSearch = event.target.value.trim();
    productsLimit = PRODUCTS_PER_PAGE;
    updateClearSearchButton();
    applyFilters();
    writeStateToUrl();
  });

  document.getElementById('clear-search-btn')?.addEventListener('click', () => {
    if (!searchInput) return;
    searchInput.value = '';
    currentSearch = '';
    productsLimit = PRODUCTS_PER_PAGE;
    updateClearSearchButton();
    applyFilters();
    writeStateToUrl();
    searchInput.focus();
  });

  // Modal de producto
  const modal = document.getElementById('product-modal');
  const modalImg = document.getElementById('modal-image');
  if (modalImg) attachImageFallback(modalImg);

  document.getElementById('modal-close')?.addEventListener('click', closeProductModal);
  document.getElementById('modal-overlay')?.addEventListener('click', closeProductModal);
  document.getElementById('modal-prev-btn')?.addEventListener('click', () => stepGallery(-1));
  document.getElementById('modal-next-btn')?.addEventListener('click', () => stepGallery(1));
  document.getElementById('modal-zoom-btn')?.addEventListener('click', openLightbox);
  modalImg?.addEventListener('click', openLightbox);

  document.getElementById('modal-qty-dec')?.addEventListener('click', () => {
    if (activeQuantity > 1) {
      activeQuantity -= 1;
      updateModalSelectionUI();
    }
  });
  document.getElementById('modal-qty-inc')?.addEventListener('click', () => {
    if (activeQuantity < 99) {
      activeQuantity += 1;
      updateModalSelectionUI();
    }
  });

  document.getElementById('modal-add-btn')?.addEventListener('click', () => {
    if (!activeProduct) return;
    if (isProductSoldOut(activeProduct) || isVariantOutOfStock(activeProduct, activeVariant)) return;
    addToCart(
      activeProduct,
      activeVariant,
      getImageForVariant(activeProduct, activeVariant),
      activeQuantity
    );
    activeQuantity = 1;
    if (activeProduct.variants.length > 1) {
      updateModalSelectionUI();
    } else {
      closeProductModal();
    }
  });

  document.getElementById('modal-share-btn')?.addEventListener('click', () => {
    if (!activeProduct) return;
    const url = new URL(window.location.href);
    url.searchParams.set('producto', activeProduct.id);
    copyText(url.href)
      .then(() => announce('Enlace del producto copiado.'))
      .catch(() => announce('No pudimos copiar el enlace.'));
  });

  modal?.addEventListener('keydown', (event) => {
    trapFocus(modal, event, closeProductModal);
  });

  // Lightbox
  const lightbox = document.getElementById('lightbox');
  document.getElementById('lightbox-close')?.addEventListener('click', closeLightbox);
  document.getElementById('lightbox-prev')?.addEventListener('click', () => stepGallery(-1));
  document.getElementById('lightbox-next')?.addEventListener('click', () => stepGallery(1));
  lightbox?.addEventListener('click', (event) => {
    if (event.target === lightbox) closeLightbox();
  });
  lightbox?.addEventListener('keydown', (event) => {
    if (event.key === 'ArrowLeft') stepGallery(-1);
    else if (event.key === 'ArrowRight') stepGallery(1);
    else trapFocus(lightbox, event, closeLightbox);
  });

  // Sincronización con el carrito
  window.addEventListener('lucirte:cart-changed', syncCardCartBadges);

  // Navegación con flechas en tabs de categorías
  document.getElementById('category-filters')?.addEventListener('keydown', (event) => {
    if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return;
    const tabs = [...event.currentTarget.querySelectorAll('.category-tab')];
    const index = tabs.indexOf(document.activeElement);
    if (index === -1 || !tabs.length) return;
    event.preventDefault();
    let next = index;
    if (event.key === 'ArrowRight') next = (index + 1) % tabs.length;
    else if (event.key === 'ArrowLeft') next = (index - 1 + tabs.length) % tabs.length;
    else if (event.key === 'Home') next = 0;
    else if (event.key === 'End') next = tabs.length - 1;
    tabs[next].focus();
    tabs[next].click();
  });

  loadCatalog();
}
