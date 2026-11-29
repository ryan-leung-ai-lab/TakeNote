import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

const STORAGE_KEY = 'takenote-theme'

export const useThemeStore = defineStore('theme', () => {
  const stored = localStorage.getItem(STORAGE_KEY)
  const mode = ref<'light' | 'dark'>(stored === 'dark' ? 'dark' : 'light')

  function apply() {
    document.documentElement.dataset.theme = mode.value
  }

  function toggle() {
    mode.value = mode.value === 'light' ? 'dark' : 'light'
  }

  apply()
  watch(mode, (v) => {
    localStorage.setItem(STORAGE_KEY, v)
    apply()
  })

  return { mode, toggle, apply }
})
