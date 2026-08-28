import http, { unwrap } from '@/utils/request'
export const captchaUrl = (id) => `${import.meta.env.VITE_API_BASE_URL || ''}/login/v1?id=${encodeURIComponent(id)}`
export const login = (data) => unwrap(http.post('/login/v1', data, { skipAuth: true, skipRefresh: true }))
export const register = (data) => unwrap(http.post('/login/v1/register', data, { skipAuth: true, skipRefresh: true }))
export const sendResetCode = (data) => unwrap(http.post('/login/v1/forgot/send-code', data, { skipAuth: true, skipRefresh: true }))
export const resetPassword = (data) => unwrap(http.post('/login/v1/reset-password', data, { skipAuth: true, skipRefresh: true }))
export const logout = (refreshToken) => unwrap(http.post('/login/v1/logout', { refreshToken }, { skipRefresh: true }))
