import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getErrorMessage, themesApi } from '@/api/client'
import type { Theme, ThemeRequest } from '@/types'
import { useToastStore } from './toast'

export const useThemesStore = defineStore('themes', () => {
  const items = ref<Theme[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function fetchAll(subjectId?: number) {
    loading.value = true
    error.value = null
    try {
      items.value = await themesApi.list(subjectId)
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
    } finally {
      loading.value = false
    }
  }

  async function create(body: ThemeRequest) {
    const theme = await themesApi.create(body)
    items.value = [...items.value.filter((t) => t.id !== theme.id), theme].sort(
      (a, b) => a.sortOrder - b.sortOrder || a.name.localeCompare(b.name),
    )
    useToastStore().success('Theme created')
    return theme
  }

  async function update(id: number, body: ThemeRequest) {
    const theme = await themesApi.update(id, body)
    items.value = items.value.map((t) => (t.id === id ? theme : t))
    useToastStore().success('Theme updated')
    return theme
  }

  async function remove(id: number) {
    await themesApi.remove(id)
    items.value = items.value.filter((t) => t.id !== id)
    useToastStore().success('Theme deleted')
  }

  function forSubject(subjectId: number) {
    return items.value
      .filter((t) => t.subjectId === subjectId)
      .slice()
      .sort((a, b) => a.sortOrder - b.sortOrder || a.name.localeCompare(b.name))
  }

  return { items, loading, error, fetchAll, create, update, remove, forSubject }
})
