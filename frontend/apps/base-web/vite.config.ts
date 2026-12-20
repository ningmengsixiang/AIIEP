import process from 'node:process';

import { defineConfig } from '@vben/vite-config';

export default defineConfig(async () => {
  return {
    application: {},
    vite: {
      server: {
        proxy: {
          '/api': {
            changeOrigin: true,
            rewrite: (path) => path.replace(/^\/api/, ''),
            // RuoYi 后端地址，可用 VITE_API_TARGET 环境变量覆盖
            target: process.env.VITE_API_TARGET || 'http://localhost:8082',
            ws: true,
          },
        },
      },
    },
  };
});
