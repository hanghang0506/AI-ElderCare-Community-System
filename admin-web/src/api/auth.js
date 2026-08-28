import http, { unwrap } from '@/utils/request'

export const login = (data) => unwrap(http.post('/login/v1', data, { skipAuth: true }))
export const logout = (refreshToken) => unwrap(http.post('/login/v1/logout', { refreshToken }))
export const captchaUrl = (id) => `${import.meta.env.VITE_API_BASE_URL || ''}/login/v1?id=${encodeURIComponent(id)}`
