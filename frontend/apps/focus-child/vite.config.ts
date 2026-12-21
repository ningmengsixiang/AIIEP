import process from 'node:process';
import { fileURLToPath } from 'node:url';

import vue from '@vitejs/plugin-vue';
import { defineConfig, loadEnv } from 'vite';

// 儿童端独立工程（SDD apps/focus-child）：开发端口 5780，/api 代理到后端
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const target = process.env.VITE_API_TARGET || 'http://localhost:8085';
  return {
    base: env.VITE_BASE || '/',
    plugins: [vue()],
    resolve: {
      alias: {
        '#': fileURLToPath(new URL('src', import.meta.url)),
      },
    },
    server: {
      port: 5780,
      proxy: {
        '/api': {
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/api/, ''),
          target,
          ws: true,
        },
      },
    },
  };
});
