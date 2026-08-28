import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const backend = env.VITE_PROXY_TARGET || 'http://localhost:8080'
  const localProxy = () => ({
    target: backend,
    changeOrigin: true,
    configure(proxy) {
      proxy.on('proxyReq', (proxyRequest, request) => {
        const clientIp = request.socket.remoteAddress
        if (clientIp) {
          proxyRequest.setHeader('X-Forwarded-For', clientIp)
          proxyRequest.setHeader('X-Real-IP', clientIp)
        }
      })
    },
  })

  return {
    plugins: [
      vue(),
      // Element Plus 按页面实际使用的组件自动引入，避免把整套组件库打进首屏。
      Components({ resolvers: [ElementPlusResolver({ importStyle: 'css' })] }),
    ],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    server: {
      host: '0.0.0.0',
      port: 5173,
      open: false,
      proxy: {
        '/api': localProxy(),
        // 只代理后端认证接口，避免与前端 /login 路由冲突。
        '/login/v1': localProxy(),
      },
    },
    build: {
      sourcemap: false,
      chunkSizeWarningLimit: 900,
      rollupOptions: {
        output: {
          // Vite 8 底层使用 Rolldown，manualChunks 需使用函数形式。
          manualChunks(id) {
            if (!id.includes('node_modules')) return undefined
            if (id.includes('/echarts/') || id.includes('/zrender/')) return 'charts'
            if (id.includes('/element-plus/') || id.includes('@element-plus')) return 'element'
            if (id.includes('/vue/') || id.includes('/vue-router/') || id.includes('/pinia/')) return 'vue'
            return 'vendor'
          },
        },
      },
    },
  }
})
