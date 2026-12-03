<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import ShortcutsHelp from '@/components/ShortcutsHelp.vue'
import { isModKey, isTypingTarget, useKeydown } from '@/composables/useKeyboardShortcuts'
import { useThemeStore } from '@/stores/theme'
import { useToastStore } from '@/stores/toast'

const theme = useThemeStore()
const toast = useToastStore()
const route = useRoute()
const router = useRouter()
const navOpen = ref(false)
const shortcutsOpen = ref(false)

const links = [
  { to: '/', label: 'Dashboard', icon: '⌂' },
  { to: '/subjects', label: 'Subjects', icon: '◈' },
  { to: '/notes', label: 'Topics', icon: '✎' },
  { to: '/flashcards', label: 'Flashcards', icon: '▦' },
  { to: '/review', label: 'Review', icon: '↻' },
  { to: '/quizzes', label: 'Quizzes', icon: '▣' },
  { to: '/search', label: 'Search', icon: '⌕' },
  { to: '/export', label: 'Batch Export', icon: '⇩' },
]

function isActive(path: string) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}

function openHelp() {
  shortcutsOpen.value = true
}

useKeydown((e) => {
  if (isModKey(e) && e.key === '/') {
    e.preventDefault()
    openHelp()
    return
  }

  if (e.key === 'Escape' && shortcutsOpen.value) {
    e.preventDefault()
    shortcutsOpen.value = false
    return
  }

  if (isTypingTarget(e.target)) return
  if (e.altKey || e.metaKey || e.ctrlKey) return

  if (e.key === '?' || (e.shiftKey && e.key === '/')) {
    e.preventDefault()
    openHelp()
    return
  }

  const key = e.key.toLowerCase()
  if (key === 'n') {
    e.preventDefault()
    navOpen.value = false
    router.push('/notes/new')
    return
  }
  if (key === '/' || key === 's') {
    e.preventDefault()
    navOpen.value = false
    router.push('/search')
    return
  }
  if (key === 'd') {
    e.preventDefault()
    navOpen.value = false
    router.push('/')
    return
  }
  if (key === 'e') {
    e.preventDefault()
    navOpen.value = false
    router.push('/notes')
    return
  }
  if (key === 'r') {
    e.preventDefault()
    navOpen.value = false
    router.push('/review')
  }
})
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar" :class="{ open: navOpen }">
      <RouterLink class="brand" to="/" @click="navOpen = false">
        <div class="brand-mark">T</div>
        <div class="brand-text">
          <span class="brand-name">TakeNote</span>
          <span class="brand-tag">Learn once. Persist longer.</span>
        </div>
      </RouterLink>

      <nav class="nav-links">
        <RouterLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          class="nav-link"
          :class="{ active: isActive(link.to) }"
          @click="navOpen = false"
        >
          <span class="nav-ico" aria-hidden="true">{{ link.icon }}</span>
          <span>{{ link.label }}</span>
        </RouterLink>
      </nav>

      <div class="sidebar-foot">
        <button class="btn btn-ghost side-btn" type="button" @click="openHelp">
          Shortcuts (?)
        </button>
        <button class="btn btn-ghost side-btn" type="button" @click="theme.toggle()">
          {{ theme.mode === 'light' ? 'Dark mode' : 'Light mode' }}
        </button>
      </div>
    </aside>

    <div v-if="navOpen" class="backdrop" @click="navOpen = false" />

    <main class="main">
      <div class="topbar">
        <button class="btn btn-ghost mobile-toggle" type="button" @click="navOpen = !navOpen">
          Menu
        </button>
        <span class="mobile-brand">TakeNote</span>
      </div>
      <RouterView />
    </main>

    <div class="toast-stack" aria-live="polite">
      <div v-for="t in toast.items" :key="t.id" class="toast" :class="t.kind">
        {{ t.message }}
      </div>
    </div>

    <ShortcutsHelp :open="shortcutsOpen" @close="shortcutsOpen = false" />
  </div>
</template>

<style scoped>
.backdrop {
  position: fixed;
  inset: 0;
  background: rgba(8, 13, 22, 0.42);
  z-index: 15;
  backdrop-filter: blur(2px);
}

.topbar {
  display: none;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.85rem;
}

.mobile-brand {
  font-family: var(--font-display);
  font-weight: 800;
  letter-spacing: -0.03em;
  font-size: 1.15rem;
}

.sidebar-foot {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.side-btn {
  justify-content: flex-start;
  color: var(--sidebar-text) !important;
  background: transparent !important;
  border: 1px solid var(--sidebar-border) !important;
}

.side-btn:hover {
  background: var(--sidebar-hover) !important;
  border-color: color-mix(in srgb, var(--sidebar-accent) 45%, var(--sidebar-border)) !important;
  color: var(--sidebar-text) !important;
}

@media (max-width: 900px) {
  .topbar {
    display: flex;
  }
}
</style>
