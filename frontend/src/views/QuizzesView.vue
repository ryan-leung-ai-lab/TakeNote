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

onMounted(async () => {
  await subjects.fetchAll()
  await load()
})
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Quizzes</h1>
        <p>Short checks to reinforce what you’ve studied.</p>
      </div>
    </header>

    <div class="filters panel">
      <div class="field" style="margin: 0; max-width: 280px">
        <label>Subject</label>
        <select
          :value="subjectId ?? ''"
          @change="
            subjectId = ($event.target as HTMLSelectElement).value
              ? Number(($event.target as HTMLSelectElement).value)
              : undefined;
            load()
          "
        >
          <option value="">All</option>
          <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </div>
    </div>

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
.filters {
  margin-bottom: 1.15rem;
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
</style>
