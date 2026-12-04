import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  // Production assets are root-relative. Colleagues open http://<server-ip>/ and call /api on that same host.
  // The proxy below is the Vite dev server only. `npm run build` does not include it.
  base: '/',
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
});
