import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import { clearAuth, readAuth, saveAuth, userFromToken } from '@/utils/token-storage'

export const useAuthStore = defineStore('auth', () => {
  const cached = readAuth()
  const accessToken = ref(cached.accessToken || '')
  const refreshToken = ref(cached.refreshToken || '')
  const user = ref(cached.user || userFromToken(cached.accessToken))
  const isAdmin = computed(() => user.value?.role === 'ADMIN')
  const loggedIn = computed(() => Boolean(accessToken.value && user.value))

  function persist() {
    saveAuth({ accessToken: accessToken.value, refreshToken: refreshToken.value, user: user.value })
  }

  async function signIn(payload) {
    const tokens = await authApi.login(payload)
    const parsed = userFromToken(tokens.accessToken)
    accessToken.value = tokens.accessToken
    refreshToken.value = tokens.refreshToken
    user.value = parsed
    persist()
    if (parsed?.role !== 'ADMIN') {
      // 后端已经为该账号签发 Token，拒绝进入管理端前主动登出，避免遗留可用会话。
      await signOut()
      throw new Error('当前账号不是管理员，无法进入管理端')
    }
  }

  async function signOut() {
    try { if (refreshToken.value) await authApi.logout(refreshToken.value) } finally { reset() }
  }

  function reset() {
    accessToken.value = ''
    refreshToken.value = ''
    user.value = null
    clearAuth()
  }

  const sync = (event) => {
    const next = event.detail || readAuth()
    accessToken.value = next.accessToken || ''
    refreshToken.value = next.refreshToken || ''
    user.value = next.user || null
  }
  window.addEventListener('auth:updated', sync)

  return { accessToken, refreshToken, user, isAdmin, loggedIn, signIn, signOut, reset }
})
