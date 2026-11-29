import { defineStore } from 'pinia'
import { ref } from 'vue'

export type ToastKind = 'success' | 'error' | 'info'

export interface ToastItem {
  id: number
  message: string
  kind: ToastKind
}

let nextId = 1

export const useToastStore = defineStore('toast', () => {
  const items = ref<ToastItem[]>([])

  function push(message: string, kind: ToastKind = 'info') {
    const id = nextId++
    items.value.push({ id, message, kind })
    window.setTimeout(() => dismiss(id), 3200)
  }

  function dismiss(id: number) {
    items.value = items.value.filter((t) => t.id !== id)
  }

  return { items, push, dismiss, success: (m: string) => push(m, 'success'), error: (m: string) => push(m, 'error') }
})
