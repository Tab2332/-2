import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// 将第三方依赖按用途拆分为独立 chunk：业务代码更新时第三方包仍可长期命中浏览器缓存
function manualChunks(id) {
  const path = id.replace(/\\/g, '/')
  if (!path.includes('node_modules')) return undefined
  if (path.includes('/node_modules/echarts/') || path.includes('/node_modules/zrender/')) return 'vendor-echarts'
  if (path.includes('/node_modules/element-plus/') || path.includes('/node_modules/@element-plus/')) return 'vendor-element'
  if (/\/node_modules\/(@vue|vue|vue-router|pinia)\//.test(path)) return 'vendor-vue'
  return 'vendor'
}

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    host: '0.0.0.0',
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    chunkSizeWarningLimit: 1000,
    rollupOptions: {
      output: {
        manualChunks
      }
    }
  }
})
