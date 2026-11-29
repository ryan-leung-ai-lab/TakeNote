import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getErrorMessage, subjectsApi } from '@/api/client'
import type { Subject, SubjectRequest } from '@/types'
import { useToastStore } from './toast'

export const useSubjectsStore = defineStore('subjects', () => {
  const items = ref<Subject[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function fetchDashboard() {
    loading.value = true
    error.value = null
    try {
      items.value = await subjectsApi.dashboard()
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
    } finally {
      loading.value = false
    }
  }

  async function fetchAll() {
    loading.value = true
    error.value = null
    try {
      const page = await subjectsApi.list(0, 100)
      items.value = page.content
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
    } finally {
      loading.value = false
    }
  }

  async function create(body: SubjectRequest) {
    const created = await subjectsApi.create(body)
    items.value = [created, ...items.value]
    useToastStore().success('Subject created')
    return created
  }

  async function update(id: number, body: SubjectRequest) {
    const updated = await subjectsApi.update(id, body)
    items.value = items.value.map((s) => (s.id === id ? updated : s))
    useToastStore().success('Subject updated')
    return updated
  }

  async function remove(id: number) {
    await subjectsApi.remove(id)
    items.value = items.value.filter((s) => s.id !== id)
    useToastStore().success('Subject deleted')
  }

  return { items, loading, error, fetchDashboard, fetchAll, create, update, remove }
})
