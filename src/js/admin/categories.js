// ============================================================
// admin/categories.js — CRUD de categorías en Firestore
// Lucirte · Perfumes & Maquillaje
// ============================================================
import { getDb } from '../firebase-config.js';
import { showBanner, confirmAction, escapeHtml } from './main.js';

export const categoriesCache = [];

export const SUGGESTED_CATEGORIES = [
  { name: 'Perfumes', icon: '✨' },
  { name: 'Body Mist', icon: '💧' },
  { name: 'Maquillaje', icon: '💄' },
  { name: 'Labiales', icon: '💋' },
  { name: 'Combos', icon: '🎁' },
];

const $ = (id) => document.getElementById(id);

const categoryForm = $('category-form');
const catName = $('cat-name');
const catIcon = $('cat-icon');
const categoriesList = $('categories-list');
const suggestedContainer = $('suggested-categories');
const categoriesCount = $('admin-categories-count');
const categoriesBadge = $('tab-categories-badge');

let initialized = false;

const DB_MISSING_MESSAGE =
  'Firebase no está configurado. Copiá .env.example a .env y cargá las variables VITE_FIREBASE_*.';

function renderSuggestedChips() {
  if (!suggestedContainer) return;
  const chipsHtml = SUGGESTED_CATEGORIES.filter(
    (s) => !categoriesCache.some((c) => c.name.toLowerCase() === s.name.toLowerCase())
  )
    .map(
      (s) =>
        `<button type="button" class="chip-btn" data-name="${escapeHtml(s.name)}" data-icon="${escapeHtml(s.icon)}">` +
        `<span>${escapeHtml(s.icon)}</span> ${escapeHtml(s.name)}</button>`
    )
    .join('');

  suggestedContainer.innerHTML = chipsHtml
    ? `<span class="suggested-label">Sugeridas:</span>${chipsHtml}`
    : '';
}

function updateCounts() {
  const total = categoriesCache.length;
  if (categoriesCount) {
    categoriesCount.textContent = `${total} ${total === 1 ? 'categoría' : 'categorías'}`;
  }
  if (categoriesBadge) {
    categoriesBadge.textContent = String(total);
  }
}

function renderCategories() {
  if (!categoriesList) return;
  updateCounts();
  renderSuggestedChips();

  if (categoriesCache.length === 0) {
    categoriesList.innerHTML =
      '<p class="empty-state">Todavía no hay categorías. Usá las sugeridas de arriba (Perfumes, Body Mist, Maquillaje, Labiales, Combos) o creá una propia.</p>';
    return;
  }

  categoriesList.innerHTML = categoriesCache
    .map(
      (cat) => `
      <div class="category-item" data-id="${escapeHtml(cat.id)}">
        <span class="category-icon" aria-hidden="true">${escapeHtml(cat.icon)}</span>
        <span class="category-name">${escapeHtml(cat.name)}</span>
        <button
          type="button"
          class="btn-icon btn-icon--danger"
          data-action="delete-category"
          data-id="${escapeHtml(cat.id)}"
          data-name="${escapeHtml(cat.name)}"
          title="Eliminar categoría"
          aria-label="Eliminar ${escapeHtml(cat.name)}"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <polyline points="3 6 5 6 21 6"/>
            <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>
            <path d="M10 11v6"/>
            <path d="M14 11v6"/>
            <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
          </svg>
        </button>
      </div>`
    )
    .join('');
}

function populateCategorySelects() {
  const select = $('product-category');
  if (select) {
    const currentValue = select.value;
    select.innerHTML = '<option value="">Seleccionar categoría...</option>';
    categoriesCache.forEach((cat) => {
      const option = document.createElement('option');
      option.value = cat.name.toLowerCase();
      option.textContent = `${cat.icon} ${cat.name}`;
      select.appendChild(option);
    });
    if (currentValue) select.value = currentValue;
  }

  const filterSelect = $('admin-category-filter');
  if (filterSelect) {
    const currentFilter = filterSelect.value || 'todos';
    filterSelect.innerHTML = '<option value="todos">Todas las categorías</option>';
    categoriesCache.forEach((cat) => {
      const option = document.createElement('option');
      option.value = cat.name.toLowerCase();
      option.textContent = `${cat.icon} ${cat.name}`;
      filterSelect.appendChild(option);
    });
    filterSelect.value = currentFilter;
  }
}

async function createCategory(name, icon) {
  const cleanName = (name || '').trim();
  const cleanIcon = (icon || '').trim() || '✨';

  if (!cleanName) {
    showBanner('Ingresá el nombre de la categoría (ej: Perfumes).', 'warning');
    if (catName) catName.focus();
    return false;
  }

  if (categoriesCache.some((cat) => cat.name.toLowerCase() === cleanName.toLowerCase())) {
    showBanner(`La categoría "${cleanName}" ya existe.`, 'warning');
    if (catName) catName.focus();
    return false;
  }

  const db = getDb();
  if (!db) {
    showBanner(DB_MISSING_MESSAGE, 'error', 0);
    return false;
  }

  try {
    await db.collection('categories').add({ name: cleanName, icon: cleanIcon });
    showBanner(`Categoría "${cleanName}" agregada.`, 'success');
    return true;
  } catch (err) {
    console.error('[Lucirte] Error al crear categoría:', err);
    showBanner('No se pudo crear la categoría. Revisá tu sesión y las reglas de Firestore.', 'error');
    return false;
  }
}

async function deleteCategory(id, name) {
  const confirmed = await confirmAction({
    title: 'Eliminar categoría',
    message: `¿Querés eliminar "${name}" definitivamente? Los productos existentes conservarán su etiqueta.`,
    confirmLabel: 'Eliminar',
    danger: true,
  });
  if (!confirmed) return;

  const db = getDb();
  if (!db) {
    showBanner(DB_MISSING_MESSAGE, 'error', 0);
    return;
  }

  try {
    await db.collection('categories').doc(id).delete();
    showBanner(`Categoría "${name}" eliminada.`, 'success');
  } catch (err) {
    console.error('[Lucirte] Error al eliminar categoría:', err);
    showBanner('No se pudo eliminar la categoría.', 'error');
  }
}

function listenCategories() {
  const db = getDb();
  if (!db) {
    if (categoriesList) {
      categoriesList.innerHTML = `<p class="empty-state">${escapeHtml(DB_MISSING_MESSAGE)}</p>`;
    }
    return;
  }

  db.collection('categories').onSnapshot(
    (snapshot) => {
      categoriesCache.length = 0;
      snapshot.forEach((doc) => {
        const data = doc.data();
        categoriesCache.push({
          id: doc.id,
          name: data.name || 'Sin nombre',
          icon: data.icon || '✨',
        });
      });
      categoriesCache.sort((a, b) => a.name.localeCompare(b.name, 'es'));
      renderCategories();
      populateCategorySelects();
    },
    (error) => {
      console.error('[Lucirte] Error al leer categorías:', error);
      showBanner('No se pudieron cargar las categorías desde Firestore.', 'error');
    }
  );
}

function bindEvents() {
  if (categoryForm) {
    categoryForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const created = await createCategory(catName?.value, catIcon?.value);
      if (created) categoryForm.reset();
    });
  }

  if (suggestedContainer) {
    suggestedContainer.addEventListener('click', (e) => {
      const btn = e.target.closest('.chip-btn');
      if (!btn) return;
      createCategory(btn.dataset.name, btn.dataset.icon);
    });
  }

  if (categoriesList) {
    categoriesList.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-action="delete-category"]');
      if (!btn) return;
      deleteCategory(btn.dataset.id, btn.dataset.name || 'esta categoría');
    });
  }
}

export function initCategories() {
  if (initialized) return;
  initialized = true;
  bindEvents();
  renderSuggestedChips();
  listenCategories();
}
