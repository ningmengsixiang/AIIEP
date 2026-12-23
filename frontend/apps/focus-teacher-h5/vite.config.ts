import process from 'node:process';
import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

// 教师快评 H5（T43）：端口 5782，部署 /teacher/，接口代理 /api/teacher → /api/teacher
export default defineConfig(() => {
  const target = process.env.VITE_API_TARGET || 'http://127.0.0.1:8087';
  return {
    base: process.env.VITE_BASE || '/teacher/',
    plugins: [vue()],
    server: {
      port: 5782,
      proxy: {
        '/api/teacher': { changeOrigin: true, target },
      },
    },
  };
});
