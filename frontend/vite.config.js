import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    // 开发期把 /api 代理到后端，避免跨域
    proxy: {
      '/api': {
        // 后端默认端口 18080（本机 8080 被 ApplicationWebServer.exe 占用）
        target: 'http://127.0.0.1:18080',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: 'dist',
    // 生产部署时把 dist 内容拷进 backend/src/main/resources/static 即可打成单 jar
    sourcemap: false
  }
})
