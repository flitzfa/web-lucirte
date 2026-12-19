// ============================================================
// admin/products.js — CRUD de productos, variantes y subida de fotos
// Lucirte · Perfumes & Maquillaje
// ============================================================
import {
  getDb,
  ENABLE_STOCK,
  GITHUB_IMAGES_REPO,
  GITHUB_IMAGES_BRANCH,
  GITHUB_IMAGES_PAGES_BASE,
} from '../firebase-config.js';
import { categoriesCache } from './categories.js';
import { showBanner, confirmAction, escapeHtml } from './main.js';

const IMAGE_REPO = GITHUB_IMAGES_REPO;
const IMAGE_BRANCH = GITHUB_IMAGES_BRANCH;
const IMAGE_PAGES_BASE = GITHUB_IMAGES_PAGES_BASE;

const GITHUB_TOKEN_MISSING_MESSAGE =
  `Falta el token de GitHub para subir fotos. Cargalo en Firestore en config/github (campo "token") con permisos de escritura en ${IMAGE_REPO}.`;

let githubToken = null;
let githubTokenLoaded = false;

async function getGithubToken() {
  if (githubTokenLoaded && githubToken) return githubToken;
  const db = getDb();
  if (!db) return null;

  try {
    const snap = await db.collection('config').doc('github').get();
    githubToken = snap.data()?.token || null;
    githubTokenLoaded = true;
  } catch (err) {
    console.error('[Lucirte] Error al leer config/github:', err);
    githubToken = null;
  }
  return githubToken;
}

// ============================================================
//   ESTADO Y DOM
// ============================================================
let productsCache = [];
let variantsList = []; // { name, file?, imageUrl, imagePreview, imageName }
let editingProductId = null;
let productImageFile = null;
let currentSearch = '';
let currentCategoryFilter = 'todos';
let initialized = false;

const $ = (id) => document.getElementById(id);

const productsList = $('products-list');
const productsCount = $('admin-products-count');
const productsBadge = $('tab-products-badge');
const newProductBtn = $('new-product-btn');
const searchInput = $('admin-product-search');
const clearSearchBtn = $('admin-clear-search-btn');
const categoryFilter = $('admin-category-filter');

// Modal de producto
const productModal = $('product-modal');
const modalTitle = $('modal-title');
const modalClose = $('modal-close');
const modalCancel = $('modal-cancel');
const productForm = $('product-form');
const productEditingId = $('product-editing-id');
const productName = $('product-name');
const productCategory = $('product-category');
const productPrice = $('product-price');
const productSku = $('product-sku');
const productDescription = $('product-description');
const productStock = $('product-stock');
const stockGroup = $('stock-group');
const productImageInput = $('product-image-input');
const productImageText = $('product-image-text');
const productImagePreview = $('product-image-preview');
const productImageImg = $('product-image-img');
const productImageMeta = $('product-image-meta');
const productImageRemove = $('product-image-remove');
const productImageUrl = $('product-image-url');
const addVariantBtn = $('add-variant-btn');
const variantsContainer = $('variants-container');
const productSaveBtn = $('product-save-btn');

// ============================================================
//   UTILIDADES
// ============================================================

function removeAccents(str) {
  return String(str || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}

function formatPrice(value) {
  return `$ ${Number(value || 0).toLocaleString('es-AR')}`;
}

function formatFileSize(bytes) {
  if (!bytes) return '';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

// ============================================================
//   LISTENER Y RENDERIZADO
// ============================================================

function listenProducts() {
  const db = getDb();
  if (!db) {
    if (productsList) {
      productsList.innerHTML =
        '<p class="empty-state">Firebase no está configurado. Cargá las variables VITE_FIREBASE_* en .env.</p>';
    }
    return;
  }

  db.collection('products').onSnapshot(
    (snapshot) => {
      productsCache = [];
      snapshot.forEach((doc) => {
        const data = doc.data();
        productsCache.push({
          id: doc.id,
          name: data.name || 'Sin nombre',
          category: String(data.category || 'todos').toLowerCase(),
          price: Number(data.price) || 0,
          description: data.description || '',
          image: data.image || '',
          variants: Array.isArray(data.variants) && data.variants.length > 0 ? data.variants : ['Único'],
          variantImages: data.variantImages || {},
          sku: data.sku || '',
          stock: data.stock !== undefined ? Number(data.stock) : 999,
          paused: Boolean(data.paused),
          outOfStockVariants: Array.isArray(data.outOfStockVariants) ? data.outOfStockVariants : [],
          createdAt: Number(data.createdAt) || 0,
        });
      });

      productsCache.sort((a, b) => b.createdAt - a.createdAt || a.name.localeCompare(b.name, 'es'));
      renderProducts();
    },
    (error) => {
      console.error('[Lucirte] Error al leer productos:', error);
      showBanner('No se pudieron cargar los productos desde Firestore.', 'error');
    }
  );
}

function renderProducts() {
  if (!productsList) return;

  const term = removeAccents(currentSearch);
  const filtered = productsCache.filter((p) => {
    const matchesCat = currentCategoryFilter === 'todos' || p.category === currentCategoryFilter;
    const matchesSearch = !term || removeAccents(`${p.name} ${p.sku} ${p.description}`).includes(term);
    return matchesCat && matchesSearch;
  });

  if (productsBadge) productsBadge.textContent = String(productsCache.length);
  if (productsCount) {
    if (filtered.length === productsCache.length) {
      productsCount.textContent = `${productsCache.length} ${productsCache.length === 1 ? 'producto' : 'productos'}`;
    } else {
      productsCount.textContent = `Mostrando ${filtered.length} de ${productsCache.length}`;
    }
  }

  if (productsCache.length === 0) {
    productsList.innerHTML =
      '<p class="empty-state">Todavía no hay productos cargados. Tocá "Nuevo producto" para empezar.</p>';
    return;
  }

  if (filtered.length === 0) {
    productsList.innerHTML =
      '<p class="empty-state">No se encontraron productos que coincidan con el filtro.</p>';
    return;
  }

  productsList.innerHTML = filtered
    .map((p) => {
      const catObj = categoriesCache.find((c) => c.name.toLowerCase() === p.category);
      const catLabel = catObj ? `${catObj.icon} ${catObj.name}` : p.category;
      const variantCount = p.variants ? p.variants.length : 1;
      const isSingleDefault = variantCount === 1 && (p.variants[0] === 'Único' || p.variants[0] === 'Standard');

      return `
        <article class="product-admin-card" data-id="${escapeHtml(p.id)}">
          <div class="product-admin-img">
            ${
              p.image
                ? `<img src="${escapeHtml(p.image)}" alt="${escapeHtml(p.name)}" loading="lazy" />`
                : `<svg class="product-admin-img-placeholder" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true">
                     <rect x="3" y="3" width="18" height="18" rx="3"/>
                     <circle cx="8.5" cy="8.5" r="1.5"/>
                     <polyline points="21 15 16 10 5 21"/>
                   </svg>`
            }
          </div>

          <div class="product-admin-info">
            <h3 class="product-admin-name">${escapeHtml(p.name)}</h3>
            <p class="product-admin-meta">
              <span>${escapeHtml(catLabel)}</span>
              <span class="product-admin-price">${formatPrice(p.price)}</span>
              ${p.paused ? '<span class="badge-paused">Pausado</span>' : ''}
            </p>
            <p class="product-admin-variants">
              ${isSingleDefault ? 'Presentación única' : `${variantCount} variantes`}${p.sku ? ` · Cód: ${escapeHtml(p.sku)}` : ''}${ENABLE_STOCK && p.stock !== 999 ? ` · Stock: ${p.stock}` : ''}
            </p>
          </div>

          <div class="product-admin-actions">
            <button type="button" class="btn btn-sm btn-outline" data-action="edit-product" data-id="${escapeHtml(p.id)}">
              Editar
            </button>
            <button
              type="button"
              class="btn-icon btn-icon--danger"
              data-action="delete-product"
              data-id="${escapeHtml(p.id)}"
              data-name="${escapeHtml(p.name)}"
              title="Eliminar producto"
              aria-label="Eliminar ${escapeHtml(p.name)}"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <polyline points="3 6 5 6 21 6"/>
                <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>
                <path d="M10 11v6"/>
                <path d="M14 11v6"/>
                <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
              </svg>
            </button>
          </div>
        </article>`;
    })
    .join('');
}

// ============================================================
//   MODAL — Abrir / Cerrar / Reset
// ============================================================

function openModal(editing = false) {
  if (!productModal) return;
  productModal.hidden = false;
  document.body.style.overflow = 'hidden';
  if (!editing) resetProductForm();
  if (productName) productName.focus();
}

function closeModal() {
  if (!productModal) return;
  productModal.hidden = true;
  document.body.style.overflow = '';
  resetProductForm();
}

function resetProductForm() {
  if (productForm) productForm.reset();
  if (productEditingId) productEditingId.value = '';
  editingProductId = null;
  productImageFile = null;
  if (productImageUrl) productImageUrl.value = '';
  if (productImagePreview) productImagePreview.hidden = true;
  if (productImageImg) productImageImg.src = '';
  if (productImageMeta) productImageMeta.textContent = '';
  if (productImageText) productImageText.textContent = 'Seleccionar foto';
  if (productSku) productSku.value = '';
  if (productDescription) productDescription.value = '';
  if (productStock) productStock.value = '';
  if (stockGroup) stockGroup.hidden = !ENABLE_STOCK;
  variantsList = [];
  renderVariants();
  if (modalTitle) modalTitle.textContent = 'Nuevo producto';
  if (productSaveBtn) {
    productSaveBtn.textContent = 'Guardar producto';
    productSaveBtn.disabled = false;
  }
}

// ============================================================
//   VARIANTES / TONOS
// ============================================================

function renderVariants() {
  if (!variantsContainer) return;
  if (variantsList.length === 0) {
    variantsContainer.innerHTML =
      '<p class="text-muted">Sin variantes cargadas: el producto se mostrará como presentación única.</p>';
    return;
  }

  variantsContainer.innerHTML = variantsList
    .map((v, index) => {
      const inputId = `variant-file-${index}`;
      return `
        <div class="variant-row" data-index="${index}">
          <div class="variant-row-main">
            <input
              type="text"
              class="form-input variant-name-input"
              data-index="${index}"
              value="${escapeHtml(v.name)}"
              placeholder="Ej: Rojo Rubí, Nude Rosa, 100 ml"
              aria-label="Nombre de la variante ${index + 1}"
            />
            <button
              type="button"
              class="btn-icon btn-icon--danger"
              data-action="remove-variant"
              data-index="${index}"
              title="Quitar variante"
              aria-label="Quitar variante ${index + 1}"
            >
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <line x1="18" y1="6" x2="6" y2="18"/>
                <line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>

          <div class="variant-image-row">
            <span class="variant-image-label">Foto para <strong data-variant-label="${index}">${escapeHtml(v.name || 'esta variante')}</strong></span>
            <div class="file-upload-wrapper">
              <input type="file" id="${inputId}" accept="image/*" class="file-input variant-file-input" data-index="${index}" />
              <label for="${inputId}" class="file-label file-label--sm">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
                  <polyline points="17 8 12 3 7 8"/>
                  <line x1="12" y1="3" x2="12" y2="15"/>
                </svg>
                <span>${escapeHtml(v.imageName || 'Seleccionar foto')}</span>
              </label>
            </div>
            ${
              v.imagePreview
                ? `<div class="image-preview image-preview--sm">
                     <img src="${escapeHtml(v.imagePreview)}" alt="Vista previa ${escapeHtml(v.name || 'variante')}" />
                     <span class="image-preview-meta">${escapeHtml(v.imageName || 'Foto seleccionada')}</span>
                     <button type="button" class="image-preview-remove" data-action="remove-variant-image" data-index="${index}" aria-label="Quitar foto de variante">&times;</button>
                   </div>`
                : ''
            }
          </div>
        </div>`;
    })
    .join('');
}

// ============================================================
//   COMPRESIÓN CLIENT-SIDE (WebP con fallback JPEG) + GITHUB
// ============================================================

async function toOptimizedImage(file, maxSide = 1600) {
  const bitmap = await createImageBitmap(file);
  const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));
  const ctx = canvas.getContext('2d');
  ctx.drawImage(bitmap, 0, 0, canvas.width, canvas.height);

  if (typeof bitmap.close === 'function') {
    bitmap.close();
  }

  const webpBlob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/webp', 0.84));
  const useWebp = Boolean(webpBlob && webpBlob.type === 'image/webp' && webpBlob.size > 0);
  const blob = useWebp
    ? webpBlob
    : await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.85));

  if (!blob) {
    throw new Error('No se pudo procesar la imagen en el navegador.');
  }

  const base64 = await new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = String(reader.result || '');
      resolve(result.split(',')[1] || '');
    };
    reader.onerror = () => reject(new Error('No se pudo leer la imagen comprimida.'));
    reader.readAsDataURL(blob);
  });

  return {
    base64,
    ext: useWebp ? 'webp' : 'jpg',
  };
}

async function uploadImageToGithub(file) {
  const token = await getGithubToken();
  if (!token) {
    throw new Error(GITHUB_TOKEN_MISSING_MESSAGE);
  }

  const { base64, ext } = await toOptimizedImage(file);
  const path = `p/product-${crypto.randomUUID()}.${ext}`;
  const payload = JSON.stringify({
    message: `Lucirte: foto ${path}`,
    content: base64,
    branch: IMAGE_BRANCH,
  });

  for (let attempt = 0; attempt < 4; attempt += 1) {
    const response = await fetch(`https://api.github.com/repos/${IMAGE_REPO}/contents/${path}`, {
      method: 'PUT',
      headers: {
        Authorization: `Bearer ${token}`,
        Accept: 'application/vnd.github+json',
        'Content-Type': 'application/json',
      },
      body: payload,
    });

    if (response.ok) {
      return `${IMAGE_PAGES_BASE}${path}`;
    }

    if (response.status === 401 || response.status === 403) {
      throw new Error(
        `El token de GitHub en config/github fue rechazado (${response.status}). Verificá permisos sobre ${IMAGE_REPO}.`
      );
    }

    if (response.status !== 409 && response.status < 500) {
      throw new Error(`No se pudo subir la imagen a GitHub (HTTP ${response.status}).`);
    }

    await new Promise((resolve) => setTimeout(resolve, 1200 * (attempt + 1)));
  }

  throw new Error('GitHub demoró demasiado al subir la foto. Intentá nuevamente.');
}

// ============================================================
//   GUARDAR / EDITAR / ELIMINAR
// ============================================================

async function handleSaveProduct(e) {
  e.preventDefault();

  const name = productName ? productName.value.trim() : '';
  const category = productCategory ? productCategory.value.toLowerCase().trim() : '';
  const price = productPrice ? parseFloat(productPrice.value) : NaN;
  const sku = productSku ? productSku.value.trim() : '';
  const description = productDescription ? productDescription.value.trim() : '';

  if (!name) {
    showBanner('Ingresá el nombre del producto.', 'warning');
    if (productName) productName.focus();
    return;
  }

  if (!category) {
    showBanner('Elegí una categoría (si todavía no hay ninguna, creala en la pestaña Categorías).', 'warning');
    if (productCategory) productCategory.focus();
    return;
  }

  if (Number.isNaN(price) || price < 0) {
    showBanner('Ingresá un precio válido (ej: 28500).', 'warning');
    if (productPrice) productPrice.focus();
    return;
  }

  const unnamedVariant = variantsList.find((v) => (v.file || v.imageUrl) && !String(v.name || '').trim());
  if (unnamedVariant) {
    showBanner('Hay una variante con foto pero sin nombre. Completá el nombre o quitala.', 'warning');
    return;
  }

  const db = getDb();
  if (!db) {
    showBanner('Firebase no está configurado. Cargá las variables VITE_FIREBASE_* en .env.', 'error', 0);
    return;
  }

  if (productSaveBtn) productSaveBtn.disabled = true;

  try {
    // Subida perezosa: foto principal
    let finalImage = productImageUrl ? productImageUrl.value : '';
    if (productImageFile && finalImage === 'local_pending') {
      if (productSaveBtn) {
        productSaveBtn.innerHTML = '<span class="spinner" aria-hidden="true"></span><span>Subiendo foto principal...</span>';
      }
      finalImage = await uploadImageToGithub(productImageFile);
    }

    // Subida perezosa: fotos de variantes
    for (let i = 0; i < variantsList.length; i += 1) {
      const v = variantsList[i];
      const vName = String(v.name || '').trim();
      if (v.file && vName) {
        if (productSaveBtn) {
          productSaveBtn.innerHTML = `<span class="spinner" aria-hidden="true"></span><span>Subiendo ${escapeHtml(vName)}...</span>`;
        }
        v.imageUrl = await uploadImageToGithub(v.file);
        delete v.file;
      }
    }

    const variants = [];
    const variantImages = {};
    variantsList.forEach((v) => {
      const vName = String(v.name || '').trim();
      if (!vName) return;
      variants.push(vName);
      if (v.imageUrl) variantImages[vName] = v.imageUrl;
    });

    const finalVariants = variants.length > 0 ? variants : ['Único'];

    let stock = 999;
    if (ENABLE_STOCK && productStock) {
      const parsed = parseInt(productStock.value, 10);
      stock = Number.isNaN(parsed) ? 999 : parsed;
    }

    const productData = {
      name,
      category,
      price,
      sku,
      description,
      stock,
      image: finalImage,
      variants: finalVariants,
      variantImages,
    };

    if (productSaveBtn) {
      productSaveBtn.innerHTML = '<span class="spinner" aria-hidden="true"></span><span>Guardando...</span>';
    }

    if (editingProductId) {
      const existing = productsCache.find((p) => p.id === editingProductId);
      if (existing && Array.isArray(existing.outOfStockVariants)) {
        productData.outOfStockVariants = existing.outOfStockVariants.filter((v) => finalVariants.includes(v));
      }
      await db.collection('products').doc(editingProductId).update(productData);
      showBanner(`Producto "${name}" actualizado.`, 'success');
    } else {
      productData.createdAt = Date.now();
      await db.collection('products').add(productData);
      showBanner(`Producto "${name}" creado.`, 'success');
    }

    closeModal();
  } catch (err) {
    console.error('[Lucirte] Error al guardar producto:', err);
    showBanner(err?.message || 'No se pudo guardar el producto.', 'error', 0);
    if (productSaveBtn) {
      productSaveBtn.disabled = false;
      productSaveBtn.textContent = editingProductId ? 'Actualizar producto' : 'Guardar producto';
    }
  }
}

function editProduct(id) {
  const product = productsCache.find((p) => p.id === id);
  if (!product) return;

  resetProductForm();
  editingProductId = id;
  if (productEditingId) productEditingId.value = id;
  if (modalTitle) modalTitle.textContent = 'Editar producto';
  if (productSaveBtn) productSaveBtn.textContent = 'Actualizar producto';

  if (productName) productName.value = product.name;
  if (productSku) productSku.value = product.sku || '';
  if (productDescription) productDescription.value = product.description || '';
  if (productCategory) productCategory.value = product.category.toLowerCase();
  if (productPrice) productPrice.value = product.price;
  if (ENABLE_STOCK && productStock) {
    productStock.value = product.stock !== 999 ? product.stock : '';
  }

  if (product.image) {
    if (productImageUrl) productImageUrl.value = product.image;
    if (productImageImg) productImageImg.src = product.image;
    if (productImageMeta) productImageMeta.textContent = 'Foto actual';
    if (productImagePreview) productImagePreview.hidden = false;
    if (productImageText) productImageText.textContent = 'Cambiar foto';
  }

  variantsList = [];
  if (Array.isArray(product.variants) && product.variants.length > 0) {
    product.variants.forEach((vName) => {
      const vImage = product.variantImages ? product.variantImages[vName] || '' : '';
      const isDefaultOnly =
        product.variants.length === 1 &&
        (vName === 'Único' || vName === 'Standard') &&
        !vImage;
      if (isDefaultOnly) return;

      variantsList.push({
        name: vName,
        imageUrl: vImage,
        imagePreview: vImage,
        imageName: vImage ? 'Foto actual' : '',
      });
    });
  }

  renderVariants();
  openModal(true);
}

async function deleteProduct(id, name) {
  const confirmed = await confirmAction({
    title: 'Eliminar producto',
    message: `¿Querés eliminar "${name}" del catálogo? Esta acción no se puede deshacer.`,
    confirmLabel: 'Eliminar',
    danger: true,
  });
  if (!confirmed) return;

  const db = getDb();
  if (!db) {
    showBanner('Firebase no está configurado.', 'error', 0);
    return;
  }

  try {
    await db.collection('products').doc(id).delete();
    showBanner(`Producto "${name}" eliminado.`, 'success');
  } catch (err) {
    console.error('[Lucirte] Error al eliminar producto:', err);
    showBanner('No se pudo eliminar el producto.', 'error');
  }
}

// ============================================================
//   EVENTOS
// ============================================================

function bindEvents() {
  if (newProductBtn) {
    newProductBtn.addEventListener('click', () => openModal(false));
  }
  if (modalClose) modalClose.addEventListener('click', closeModal);
  if (modalCancel) modalCancel.addEventListener('click', closeModal);
  if (productModal) {
    productModal.addEventListener('click', (e) => {
      if (e.target === productModal) closeModal();
    });
  }

  document.addEventListener('keydown', (e) => {
    const confirmModal = $('confirm-modal');
    if (
      e.key === 'Escape' &&
      productModal &&
      !productModal.hidden &&
      (!confirmModal || confirmModal.hidden)
    ) {
      closeModal();
    }
  });

  if (productForm) {
    productForm.addEventListener('submit', handleSaveProduct);
  }

  if (productImageInput) {
    productImageInput.addEventListener('change', (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      productImageFile = file;
      if (productImageUrl) productImageUrl.value = 'local_pending';

      const reader = new FileReader();
      reader.onload = (ev) => {
        if (productImageImg) productImageImg.src = String(ev.target?.result || '');
        if (productImageMeta) {
          productImageMeta.textContent = `${file.name} (${formatFileSize(file.size)})`;
        }
        if (productImageText) productImageText.textContent = file.name;
        if (productImagePreview) productImagePreview.hidden = false;
      };
      reader.readAsDataURL(file);
    });
  }

  if (productImageRemove) {
    productImageRemove.addEventListener('click', () => {
      if (productImageInput) productImageInput.value = '';
      productImageFile = null;
      if (productImageUrl) productImageUrl.value = '';
      if (productImageImg) productImageImg.src = '';
      if (productImageMeta) productImageMeta.textContent = '';
      if (productImageText) productImageText.textContent = 'Seleccionar foto';
      if (productImagePreview) productImagePreview.hidden = true;
    });
  }

  if (addVariantBtn) {
    addVariantBtn.addEventListener('click', () => {
      variantsList.push({ name: '', imageUrl: '', imagePreview: '', imageName: '' });
      renderVariants();
      const inputs = variantsContainer?.querySelectorAll('.variant-name-input');
      if (inputs && inputs.length > 0) inputs[inputs.length - 1].focus();
    });
  }

  if (variantsContainer) {
    variantsContainer.addEventListener('input', (e) => {
      const input = e.target.closest('.variant-name-input');
      if (!input) return;
      const idx = parseInt(input.dataset.index, 10);
      if (!variantsList[idx]) return;
      variantsList[idx].name = input.value;
      const label = variantsContainer.querySelector(`[data-variant-label="${idx}"]`);
      if (label) label.textContent = input.value || 'esta variante';
    });

    variantsContainer.addEventListener('change', (e) => {
      const input = e.target.closest('.variant-file-input');
      if (!input) return;
      const idx = parseInt(input.dataset.index, 10);
      const file = input.files?.[0];
      if (!file || !variantsList[idx]) return;

      variantsList[idx].file = file;
      variantsList[idx].imageName = file.name;
      const reader = new FileReader();
      reader.onload = (ev) => {
        variantsList[idx].imagePreview = String(ev.target?.result || '');
        renderVariants();
      };
      reader.readAsDataURL(file);
    });

    variantsContainer.addEventListener('click', (e) => {
      const removeBtn = e.target.closest('[data-action="remove-variant"]');
      if (removeBtn) {
        const idx = parseInt(removeBtn.dataset.index, 10);
        variantsList.splice(idx, 1);
        renderVariants();
        return;
      }

      const removeImgBtn = e.target.closest('[data-action="remove-variant-image"]');
      if (removeImgBtn) {
        const idx = parseInt(removeImgBtn.dataset.index, 10);
        if (!variantsList[idx]) return;
        delete variantsList[idx].file;
        variantsList[idx].imageUrl = '';
        variantsList[idx].imagePreview = '';
        variantsList[idx].imageName = '';
        renderVariants();
      }
    });
  }

  if (productsList) {
    productsList.addEventListener('click', (e) => {
      const editBtn = e.target.closest('[data-action="edit-product"]');
      if (editBtn) {
        editProduct(editBtn.dataset.id);
        return;
      }
      const delBtn = e.target.closest('[data-action="delete-product"]');
      if (delBtn) {
        deleteProduct(delBtn.dataset.id, delBtn.dataset.name || 'este producto');
      }
    });
  }

  if (searchInput) {
    searchInput.addEventListener('input', (e) => {
      currentSearch = e.target.value.trim();
      if (clearSearchBtn) {
        clearSearchBtn.style.display = e.target.value.length > 0 ? 'inline-flex' : 'none';
      }
      renderProducts();
    });
  }

  if (clearSearchBtn) {
    clearSearchBtn.addEventListener('click', () => {
      if (searchInput) {
        searchInput.value = '';
        searchInput.focus();
      }
      clearSearchBtn.style.display = 'none';
      currentSearch = '';
      renderProducts();
    });
  }

  if (categoryFilter) {
    categoryFilter.addEventListener('change', (e) => {
      currentCategoryFilter = e.target.value || 'todos';
      renderProducts();
    });
  }
}

export function initProducts() {
  if (initialized) return;
  initialized = true;
  if (stockGroup) stockGroup.hidden = !ENABLE_STOCK;
  bindEvents();
  listenProducts();
}
