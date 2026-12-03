<script setup lang="ts">
import { onMounted, ref } from 'vue'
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

async function load() {
  loading.value = true
  try {
    const page = await quizzesApi.list({ subjectId: subjectId.value, page: 0, size: 50 })
    items.value = page.content
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    loading.value = false
  }
}

function onSubjectChange(event: Event) {
  const value = (event.target as HTMLSelectElement).value
  subjectId.value = value ? Number(value) : undefined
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
          <label for="quiz-subject">Subject</label>
          <select id="quiz-subject" :value="subjectId ?? ''" @change="onSubjectChange">
            <option value="">All subjects</option>
            <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </div>
      </div>
    </header>

    <LoadingBlock v-if="loading" />
    <EmptyState
      v-else-if="!items.length"
      title="No quizzes yet"
      hint="Sample data includes an Algorithms warm-up quiz after first backend start."
    />

    <div v-else class="grid">
      <article v-for="q in items" :key="q.id" class="panel quiz-tile">
        <h3>{{ q.title }}</h3>
        <p class="muted">{{ q.description || 'No description' }}</p>
        <p class="muted small">{{ q.questionCount }} questions</p>
        <RouterLink class="btn" :to="`/quizzes/${q.id}`">Take quiz</RouterLink>
      </article>
    </div>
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
