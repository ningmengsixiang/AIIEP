import process from 'node:process';
import { fileURLToPath } from 'node:url';

import vue from '@vitejs/plugin-vue';
import { defineConfig, loadEnv } from 'vite';

// 家长端独立 H5（SDD apps/focus-parent-h5）：端口 5781，部署 /parent/，接口前缀 /prod-api
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const target = process.env.VITE_API_TARGET || 'http://127.0.0.1:8087';
  return {
    base: env.VITE_BASE || '/parent/',
    plugins: [vue()],
    resolve: {
      alias: {
        '#': fileURLToPath(new URL('src', import.meta.url)),
      },
    },
    server: {
      port: 5781,
      strictPort: true,
      proxy: {
        '/prod-api': {
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/prod-api/, '/api'),
          target,
          ws: true,
        },
      },
    },
  };
});