import { ref, watch } from 'vue'
import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', () => {
  const collapsed = ref(localStorage.getItem('eldercare_sidebar') === 'collapsed')
  const theme = ref(localStorage.getItem('eldercare_theme') || 'light')
  const mobileMenu = ref(false)

  function toggleSidebar() { collapsed.value = !collapsed.value }
  function toggleTheme() { theme.value = theme.value === 'light' ? 'dark' : 'light' }
  watch(collapsed, (value) => localStorage.setItem('eldercare_sidebar', value ? 'collapsed' : 'expanded'))
  watch(theme, (value) => {
    localStorage.setItem('eldercare_theme', value)
    document.documentElement.dataset.theme = value
  }, { immediate: true })

  return { collapsed, theme, mobileMenu, toggleSidebar, toggleTheme }
})
