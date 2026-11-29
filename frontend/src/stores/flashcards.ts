import { defineStore } from 'pinia'
import { ref } from 'vue'
import { flashcardsApi, getErrorMessage } from '@/api/client'
import type { Flashcard, FlashcardRequest } from '@/types'
import { useToastStore } from './toast'

export const useFlashcardsStore = defineStore('flashcards', () => {
  const items = ref<Flashcard[]>([])
  const queue = ref<Flashcard[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function fetchList(subjectId?: number) {
    loading.value = true
    error.value = null
    try {
      const page = await flashcardsApi.list({ subjectId, page: 0, size: 100 })
      items.value = page.content
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
    } finally {
      loading.value = false
    }
  }

  async function fetchReviewQueue(subjectId?: number) {
    loading.value = true
    error.value = null
    try {
      queue.value = await flashcardsApi.reviewQueue(subjectId)
    } catch (e) {
      error.value = getErrorMessage(e)
      useToastStore().error(error.value)
    } finally {
      loading.value = false
    }
  }

  async function create(body: FlashcardRequest) {
    const card = await flashcardsApi.create(body)
    items.value = [card, ...items.value]
    useToastStore().success('Flashcard created')
    return card
  }

  async function review(id: number, known: boolean) {
    const updated = await flashcardsApi.review(id, known)
    queue.value = queue.value.filter((c) => c.id !== id)
    items.value = items.value.map((c) => (c.id === id ? updated : c))
    return updated
  }

  async function remove(id: number) {
    await flashcardsApi.remove(id)
    items.value = items.value.filter((c) => c.id !== id)
    queue.value = queue.value.filter((c) => c.id !== id)
    useToastStore().success('Flashcard deleted')
  }

  return { items, queue, loading, error, fetchList, fetchReviewQueue, create, review, remove }
})
