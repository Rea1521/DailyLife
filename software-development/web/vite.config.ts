import { defineConfig } from 'vitest/config';
import { loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

// In development the API is reached through this proxy, so the browser sees ONE origin
// (http://localhost:5173). That keeps the refresh cookie first-party, exactly as in production,
// where the static site rewrites /api/* to the API service.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', 'VITE_');
  return {
    plugins: [react(), tailwindcss()],
    server: {
      port: 5173,
      proxy: { '/api': { target: env.VITE_DEV_API || 'http://localhost:8090', changeOrigin: false } },
    },
    test: { environment: 'node', include: ['src/**/*.test.ts'] },
  };
});
