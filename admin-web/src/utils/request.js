import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuth, readAuth, saveAuth, userFromToken } from './token-storage'

const baseURL = import.meta.env.VITE_API_BASE_URL || ''
const timeout = Number(import.meta.env.VITE_REQUEST_TIMEOUT || 15000)
let refreshPromise = null

const http = axios.create({ baseURL, timeout })
const refreshClient = axios.create({ baseURL, timeout })

http.interceptors.request.use((config) => {
  const { accessToken } = readAuth()
  if (accessToken && !config.skipAuth) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

function redirectToLogin() {
  clearAuth()
  if (location.pathname !== '/login') {
    const redirect = encodeURIComponent(`${location.pathname}${location.search}`)
    location.replace(`/login?redirect=${redirect}`)
  }
}

async function refreshAccessToken() {
  const current = readAuth()
  if (!current.refreshToken) throw new Error('缺少 Refresh Token')
  const response = await refreshClient.post('/login/v1/refresh', { refreshToken: current.refreshToken })
  if (response.data?.code !== 200 || !response.data?.data?.accessToken) throw new Error(response.data?.msg || 'Token 刷新失败')
  const next = {
    ...current,
    accessToken: response.data.data.accessToken,
    refreshToken: response.data.data.refreshToken,
    user: userFromToken(response.data.data.accessToken),
  }
  saveAuth(next)
  window.dispatchEvent(new CustomEvent('auth:updated', { detail: next }))
  return next.accessToken
}

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
      if (!response.config?.silent) ElMessage.error(body.msg || '请求失败')
      return Promise.reject(Object.assign(new Error(body.msg || '请求失败'), { response, businessCode: body.code }))
    }
    return response
  },
  async (error) => {
    const status = error.response?.status
    const original = error.config || {}
    const refreshPath = original.url?.includes('/login/v1/refresh')
    const loginPath = original.url === '/login/v1'
    if (status === 401 && !original._retry && !refreshPath && !loginPath) {
      original._retry = true
      try {
        refreshPromise ||= refreshAccessToken().finally(() => { refreshPromise = null })
        const token = await refreshPromise
        original.headers = { ...original.headers, Authorization: `Bearer ${token}` }
        return http(original)
      } catch (refreshError) {
        redirectToLogin()
        return Promise.reject(refreshError)
      }
    }

    if (!error.config?.silent) {
      const wait = error.response?.headers?.['retry-after']
      const message = error.response?.data?.msg || error.message || '网络请求失败'
      ElMessage.error(wait ? `${message}，请 ${wait} 秒后重试` : message)
    }
    return Promise.reject(error)
  },
)

export default http
export const unwrap = (promise) => promise.then((response) => response.data?.data)
