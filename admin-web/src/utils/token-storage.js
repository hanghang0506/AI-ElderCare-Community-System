const AUTH_KEY = 'eldercare_admin_auth'

export function readAuth() {
  try { return JSON.parse(localStorage.getItem(AUTH_KEY) || '{}') } catch { return {} }
}

export function saveAuth(value) {
  localStorage.setItem(AUTH_KEY, JSON.stringify(value))
}

export function clearAuth() {
  localStorage.removeItem(AUTH_KEY)
}

export function decodeJwt(token) {
  if (!token) return null
  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = decodeURIComponent(atob(base64).split('').map((char) => `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`).join(''))
    return JSON.parse(json)
  } catch { return null }
}

export function userFromToken(token) {
  const payload = decodeJwt(token)
  if (!payload) return null
  return { id: payload.userId, phone: payload.phone, role: payload.role, expiresAt: payload.exp ? payload.exp * 1000 : null }
}
