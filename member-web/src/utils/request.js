import axios from 'axios'
import { showFailToast } from 'vant'
import { clearAuth, readAuth, saveAuth, userFromToken } from './token-storage'

const baseURL = import.meta.env.VITE_API_BASE_URL || ''
const timeout = Number(import.meta.env.VITE_REQUEST_TIMEOUT || 15000)
const http = axios.create({ baseURL, timeout })
const refreshClient = axios.create({ baseURL, timeout })
let refreshPromise = null

http.interceptors.request.use((config) => {
  const { accessToken } = readAuth()
  if (accessToken && !config.skipAuth) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

function redirectToLogin() {
  clearAuth()
  window.dispatchEvent(new CustomEvent('auth:cleared'))
  if (location.pathname !== '/login') location.replace(`/login?redirect=${encodeURIComponent(location.pathname + location.search)}`)
}

async function refreshToken() {
  const current = readAuth()
  if (!current.refreshToken) throw new Error('登录状态已失效')
  const response = await refreshClient.post('/login/v1/refresh', { refreshToken: current.refreshToken })
  const tokens = response.data?.data
  if (response.data?.code !== 200 || !tokens?.accessToken || !tokens?.refreshToken) throw new Error(response.data?.msg || '登录状态已失效')
  const next = { accessToken: tokens.accessToken, refreshToken: tokens.refreshToken, user: userFromToken(tokens.accessToken) }
  saveAuth(next)
  window.dispatchEvent(new CustomEvent('auth:updated', { detail: next }))
  return next.accessToken
}

/** 给 fetch/SSE 等不能走 Axios 拦截器的请求复用同一套 Token 刷新逻辑。 */
export async function refreshAccessToken() {
  try {
    refreshPromise ||= refreshToken().finally(() => { refreshPromise = null })
    return await refreshPromise
  } catch (error) {
    redirectToLogin()
    throw error
  }
}

/** 兼容开发环境相对路径和生产环境以 / 结尾的 API 地址。 */
export function apiUrl(path) {
  return `${String(baseURL).replace(/\/+$/, '')}${path}`
}

async function retryAfterRefresh(config) {
  if (config?._retry || config?.url?.includes('/login/v1/refresh')) {
    redirectToLogin()
    throw new Error('登录状态已失效')
  }
  config._retry = true
  try {
    const token = await refreshAccessToken()
    config.headers = { ...config.headers, Authorization: `Bearer ${token}` }
    return http(config)
  } catch (error) { redirectToLogin(); throw error }
}

http.interceptors.response.use(
  async (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
      if (body.code === 401 && !response.config?.skipRefresh) return retryAfterRefresh(response.config)
      const error = Object.assign(new Error(body.msg || '请求失败'), { response, businessCode: body.code })
      if (!response.config?.silent) showFailToast(error.message)
      return Promise.reject(error)
    }
    return response
  },
  async (error) => {
    if (error.response?.status === 401 && !error.config?.skipRefresh) return retryAfterRefresh(error.config)
    if (!error.config?.silent) {
      const wait = error.response?.headers?.['retry-after']
      const message = error.response?.data?.msg || error.message || '网络连接失败，请稍后重试'
      showFailToast(wait ? `${message}，请 ${wait} 秒后重试` : message)
    }
    return Promise.reject(error)
  },
)
export default http
export const unwrap = (promise) => promise.then((response) => response.data?.data)
