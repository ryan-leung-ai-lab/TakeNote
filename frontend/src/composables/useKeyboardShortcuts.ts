import { onMounted, onUnmounted } from 'vue'

export function isTypingTarget(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false
  const tag = target.tagName
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return true
  if (target.isContentEditable) return true
  return Boolean(target.closest('[contenteditable="true"]'))
}

export function isModKey(e: KeyboardEvent): boolean {
  return e.metaKey || e.ctrlKey
}

/**
 * Register a window keydown listener. Returns cleanup (also runs on unmount if used in setup).
 */
export function useKeydown(handler: (e: KeyboardEvent) => void) {
  onMounted(() => window.addEventListener('keydown', handler))
  onUnmounted(() => window.removeEventListener('keydown', handler))
}

export const SHORTCUT_ROWS: { keys: string; action: string; scope?: string }[] = [
  { keys: 'n', action: 'New note' },
  { keys: '/', action: 'Global search' },
  { keys: 'd', action: 'Dashboard' },
  { keys: 'e', action: 'Notes list' },
  { keys: '?', action: 'Show shortcuts help' },
  { keys: 'Ctrl/⌘ + /', action: 'Show shortcuts help' },
  { keys: 'Esc', action: 'Close shortcuts help' },
  { keys: 'Ctrl/⌘ + S', action: 'Save note', scope: 'Note editor' },
  { keys: 'Ctrl/⌘ + Shift + P', action: 'Toggle View / Edit mode', scope: 'Note editor' },
  { keys: 'Ctrl/⌘ + B', action: 'Bold', scope: 'Note editor' },
  { keys: 'Ctrl/⌘ + I', action: 'Italic', scope: 'Note editor' },
  { keys: 'Ctrl/⌘ + K', action: 'Insert link', scope: 'Note editor' },
  { keys: 'Ctrl/⌘ + Shift + E', action: 'Code', scope: 'Note editor' },
]
