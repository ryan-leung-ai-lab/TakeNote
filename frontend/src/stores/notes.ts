import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getErrorMessage, notesApi } from '@/api/client'
import type { Note, NoteRequest } from '@/types'
import { useToastStore } from './toast'

export const useNotesStore = defineStore('notes', () => {
  const items = ref<Note[]>([])
  const current = ref<Note | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  function upsertMany(updated: Note[]) {
    const byId = new Map(updated.map((n) => [n.id, n]))
    items.value = items.value.map((n) => byId.get(n.id) ?? n)
    for (const n of updated) {
      if (!items.value.some((x) => x.id === n.id)) items.value.push(n)
    }
  }

  async function fetchList(params?: { subjectId?: number; themeId?: number; favorite?: boolean }) {
    loading.value = true
    error.value = null
    try {
      const page = await notesApi.list({ ...params, page: 0, size: 200 })
      items.value = page.content
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
    } finally {
      loading.value = false
    }
  }

  async function fetchOne(id: number) {
    loading.value = true
    error.value = null
    try {
      current.value = await notesApi.get(id)
      return current.value
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
      current.value = null
      return null
    } finally {
      loading.value = false
    }
  }

  async function create(body: NoteRequest) {
    const note = await notesApi.create(body)
    items.value = [note, ...items.value]
    useToastStore().success('Note saved')
    return note
  }

  async function update(id: number, body: NoteRequest) {
    const note = await notesApi.update(id, body)
    items.value = items.value.map((n) => (n.id === id ? note : n))
    current.value = note
    useToastStore().success('Note updated')
    return note
  }

  async function toggleFavorite(id: number) {
    const note = await notesApi.toggleFavorite(id)
    items.value = items.value.map((n) => (n.id === id ? note : n))
    if (current.value?.id === id) current.value = note
    return note
  }

  async function togglePin(id: number) {
    const note = await notesApi.togglePin(id)
    items.value = items.value.map((n) => (n.id === id ? note : n))
    if (current.value?.id === id) current.value = note
    return note
  }

  async function reorder(themeId: number, orderedIds: number[]) {
    const updated = await notesApi.reorder({ themeId, orderedIds })
    upsertMany(updated)
    return updated
  }

  async function remove(id: number) {
    await notesApi.remove(id)
    items.value = items.value.filter((n) => n.id !== id)
    if (current.value?.id === id) current.value = null
    useToastStore().success('Note deleted')
  }

  return {
    items,
    current,
    loading,
    error,
    fetchList,
    fetchOne,
    create,
    update,
    toggleFavorite,
    togglePin,
    reorder,
    remove,
  }
})
