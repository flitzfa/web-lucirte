// Entry point principal de la tienda pública Lucirte.
// El catálogo completo, filtros, modal y carrito por WhatsApp se conectan en la Etapa 3.

const header = document.getElementById('site-header');

if (header) {
  const syncHeaderState = () => {
    header.classList.toggle('is-scrolled', window.scrollY > 12);
  };
  syncHeaderState();
  window.addEventListener('scroll', syncHeaderState, { passive: true });
}
