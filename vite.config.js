import { defineConfig } from 'vite';
import { VitePWA } from 'vite-plugin-pwa';

const base = process.env.VITE_BASE_PATH || (process.env.NETLIFY ? '/' : '/web-lucirte/');

export default defineConfig({
  base,
  plugins: [
    VitePWA({
      registerType: 'autoUpdate',
      injectRegister: 'auto',
      manifest: {
        name: 'Lucirte — Perfumes & Maquillaje',
        short_name: 'Lucirte',
        description: 'Catálogo de perfumes, maquillaje y productos de belleza',
        theme_color: '#1C1518',
        background_color: '#FDF9F8',
        display: 'standalone',
        start_url: base,
        icons: [
          { src: 'android-chrome-192x192.png', sizes: '192x192', type: 'image/png' },
          { src: 'android-chrome-512x512.png', sizes: '512x512', type: 'image/png' }
        ]
      }
    })
  ],
  build: {
    rollupOptions: {
      input: {
        main: 'index.html',
        admin: 'admin.html'
      }
    }
  }
});
