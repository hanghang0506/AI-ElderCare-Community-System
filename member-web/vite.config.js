import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const backend = env.VITE_PROXY_TARGET || 'http://localhost:8080'
  const localProxy = () => ({
    target: backend,
    changeOrigin: true,
    configure(proxy) {
      proxy.on('proxyReq', (proxyRequest, request) => {
        // 后端只能看到 Vite；这里覆盖而不是追加，避免客户端伪造转发头绕过 IP 限流。
        const clientIp = request.socket.remoteAddress
        if (clientIp) {
          proxyRequest.setHeader('X-Forwarded-For', clientIp)
          proxyRequest.setHeader('X-Real-IP', clientIp)
        }
      })
    },
  })
  return {
    plugins: [vue()],
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    server: {
      host: '0.0.0.0',
      // 管理端使用 5173，会员端固定使用 5174，便于同时联调。
      port: 5174,
      strictPort: true,
      proxy: {
        '/api': localProxy(),
        '/login/v1': localProxy(),
      },
    },
    build: { sourcemap: false, chunkSizeWarningLimit: 800 },
  }
})
