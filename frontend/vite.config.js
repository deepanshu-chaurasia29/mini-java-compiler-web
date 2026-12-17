import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const apiTarget = process.env.MINIJAVA_API_TARGET || 'http://127.0.0.1:8081';
const localApi = ['localhost', '127.0.0.1', '[::1]'].includes(new URL(apiTarget).hostname);
const proxy = {
  '/api': {
    target: apiTarget,
    // Preserve the browser's Host locally so Spring sees same-origin requests on any Vite port.
    changeOrigin: !localApi,
  },
};

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy,
  },
  preview: { proxy },
});
