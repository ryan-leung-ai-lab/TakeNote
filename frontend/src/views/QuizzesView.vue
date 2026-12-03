<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage, quizzesApi } from '@/api/client'
import type { QuizSummary } from '@/types'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const subjects = useSubjectsStore()
const toast = useToastStore()
const items = ref<QuizSummary[]>([])
const loading = ref(false)
const subjectId = ref<number | undefined>(undefined)
const page = ref(1)

const PAGE_SIZE = 10

function totalPages(count: number) {
  return Math.max(1, Math.ceil(count / PAGE_SIZE))
}

function pageNumbers(count: number) {
  return Array.from({ length: totalPages(count) }, (_, i) => i + 1)
}

function setPage(next: number) {
  page.value = Math.min(Math.max(1, next), totalPages(items.value.length))
}

const pagedItems = computed(() => {
  const current = Math.min(page.value, totalPages(items.value.length))
  const start = (current - 1) * PAGE_SIZE
  return items.value.slice(start, start + PAGE_SIZE)
})

async function load() {
  loading.value = true
  try {
    const response = await quizzesApi.list({ subjectId: subjectId.value, page: 0, size: 200 })
    items.value = response.content
    const maxPage = totalPages(items.value.length)
    if (page.value > maxPage) page.value = maxPage
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    loading.value = false
  }
}

function onSubjectChange(event: Event) {
  const value = (event.target as HTMLSelectElement).value
  subjectId.value = value ? Number(value) : undefined
  page.value = 1
  load()
}

onMounted(async () => {
  await subjects.fetchAll()
  await load()
})
</script>

<template>
  <section>
    <header class="page-header quizzes-header">
      <div>
        <h1>Quizzes</h1>
      </div>
      <div class="header-actions">
        <div class="field filter-subject">
          <select
            id="quiz-subject"
            aria-label="Subject"
            :value="subjectId ?? ''"
            @change="onSubjectChange"
          >
            <option value="">All subjects</option>
            <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </div>
      </div>
    </header>

    <LoadingBlock v-if="loading" />
    <EmptyState v-else-if="!items.length" title="No quizzes yet" />

    <template v-else>
      <div class="grid">
        <article v-for="q in pagedItems" :key="q.id" class="panel quiz-tile">
          <h3>{{ q.title }}</h3>
          <p class="muted small">{{ q.questionCount }} questions</p>
          <RouterLink class="btn" :to="`/quizzes/${q.id}`">Take quiz</RouterLink>
        </article>
      </div>

      <nav
        v-if="items.length > PAGE_SIZE"
        class="group-pager"
        aria-label="Quiz pages"
      >
        <button
          v-for="p in pageNumbers(items.length)"
          :key="p"
          type="button"
          class="page-btn"
          :class="{ active: page === p }"
          :aria-label="`Page ${p}`"
          :aria-current="page === p ? 'page' : undefined"
          @click="setPage(p)"
        >
          {{ p }}
        </button>
      </nav>
    </template>
  </section>
</template>

<style scoped>
.quizzes-header {
  align-items: flex-end;
  gap: 1rem 1.25rem;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: flex-end;
  gap: 0.75rem 1rem;
  min-width: 0;
}

.filter-subject {
  margin: 0;
  margin-bottom: 0;
  min-width: min(14rem, 42vw);
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 1rem;
}

.quiz-tile {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  animation: rise 0.45s ease both;
  transition: transform 0.2s ease, border-color 0.2s ease;
}

.quiz-tile:hover {
  transform: translateY(-3px);
  border-color: color-mix(in srgb, var(--accent) 26%, var(--border));
}

.quiz-tile h3 {
  font-size: 1.12rem;
}

.quiz-tile .btn {
  margin-top: auto;
  align-self: flex-start;
}

.small {
  font-size: 0.85rem;
}

.group-pager {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 0.35rem;
  margin-top: 1rem;
  padding: 0 0.15rem;
}

.page-btn {
  min-width: 2rem;
  height: 2rem;
  padding: 0 0.55rem;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--bg-elevated);
  color: var(--text);
  font: inherit;
  font-size: 0.88rem;
  font-weight: 700;
  cursor: pointer;
  transition:
    background 100ms ease,
    border-color 100ms ease,
    color 100ms ease;
}

.page-btn:hover {
  border-color: color-mix(in srgb, var(--accent) 35%, var(--border));
  color: var(--accent);
}

.page-btn.active {
  background: var(--accent);
  border-color: var(--accent);
  color: #fff;
}

.page-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

@media (max-width: 700px) {
  .quizzes-header {
    flex-direction: column;
    align-items: stretch;
  }

  .header-actions {
    justify-content: stretch;
  }

  .filter-subject {
    flex: 1;
    min-width: 0;
  }
}
</style>
