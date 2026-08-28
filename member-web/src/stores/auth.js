import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import { clearAuth, readAuth, saveAuth, userFromToken } from '@/utils/token-storage'

export const useAuthStore = defineStore('member-auth', () => {
  const cached = readAuth()
  const accessToken = ref(cached.accessToken || '')
  const refreshToken = ref(cached.refreshToken || '')
  const user = ref(cached.user || userFromToken(cached.accessToken))
  const loggedIn = computed(() => Boolean(accessToken.value && user.value?.role === 'MEMBER'))
  function persist() { saveAuth({ accessToken: accessToken.value, refreshToken: refreshToken.value, user: user.value }) }
  async function signIn(payload) {
    const tokens = await authApi.login(payload)
    const parsed = userFromToken(tokens.accessToken)
    if (parsed?.role !== 'MEMBER') throw new Error('请使用会员账号登录')
    accessToken.value = tokens.accessToken; refreshToken.value = tokens.refreshToken; user.value = parsed; persist()
  }
  async function signOut() {
    try { await authApi.logout(refreshToken.value) } finally { reset() }
  }
  function reset() { accessToken.value = ''; refreshToken.value = ''; user.value = null; clearAuth() }
  window.addEventListener('auth:updated', (e) => { accessToken.value = e.detail.accessToken; refreshToken.value = e.detail.refreshToken; user.value = e.detail.user })
  window.addEventListener('auth:cleared', reset)
  return { accessToken, refreshToken, user, loggedIn, signIn, signOut, reset }
})
