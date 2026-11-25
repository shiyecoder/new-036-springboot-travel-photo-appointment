import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 通道 2 专用端口：前端 5171，后端 8081（见 pipeline/RUN_PROMPT.md 通道表）
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5171,
    strictPort: true,
    host: '127.0.0.1',
    proxy: {
      '/api': { target: 'http://127.0.0.1:8081', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8081', changeOrigin: true }
    }
  },
  preview: { port: 5171, strictPort: true },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1800
  }
})
