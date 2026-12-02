<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
import { useFlashcardsStore } from '@/stores/flashcards'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const cards = useFlashcardsStore()
const subjects = useSubjectsStore()
const toast = useToastStore()
const subjectFilter = ref<number | undefined>(undefined)

const form = reactive({
  subjectId: undefined as number | undefined,
  front: '',
  back: '',
  difficulty: 3,
})

async function load() {
  await cards.fetchList(subjectFilter.value)
}

onMounted(async () => {
  await subjects.fetchAll()
  form.subjectId = subjects.items[0]?.id
  await load()
})

async function create() {
  if (!form.subjectId || !form.front.trim() || !form.back.trim()) {
    toast.error('Subject, front, and back are required')
    return
  }
  try {
    await cards.create({
      subjectId: form.subjectId,
      front: form.front.trim(),
      back: form.back.trim(),
      difficulty: form.difficulty,
    })
    form.front = ''
    form.back = ''
    form.difficulty = 3
    await load()
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

async function remove(id: number) {
  if (!confirm('Delete this flashcard?')) return
  try {
    await cards.remove(id)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Flashcards</h1>
        <p>Build cards for spaced review — Anki-style recall practice.</p>
      </div>
      <RouterLink class="btn" to="/review">Enter review mode</RouterLink>
    </header>

    <div class="layout">
      <form class="panel" @submit.prevent="create">
        <h2>New card</h2>
        <div class="field">
          <label>Subject</label>
          <select v-model="form.subjectId" required>
            <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </div>
        <div class="field">
          <label>Front</label>
          <textarea v-model="form.front" rows="3" required />
        </div>
        <div class="field">
          <label>Back</label>
          <textarea v-model="form.back" rows="3" required />
        </div>
        <div class="field">
          <label>Difficulty (1–5)</label>
          <input v-model.number="form.difficulty" type="number" min="1" max="5" />
        </div>
        <button class="btn" type="submit">Add flashcard</button>
      </form>

      <div>
        <div class="filters panel">
          <div class="field" style="margin: 0; flex: 1">
            <label>Filter by subject</label>
            <select
              :value="subjectFilter ?? ''"
              @change="
                subjectFilter = ($event.target as HTMLSelectElement).value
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

        <LoadingBlock v-if="cards.loading" />
        <EmptyState
          v-else-if="!cards.items.length"
          title="No flashcards"
          hint="Create a card to start reviewing."
        />
        <div v-else class="list">
          <article v-for="c in cards.items" :key="c.id" class="panel card-item">
            <div>
              <p class="front">{{ c.front }}</p>
              <p class="muted back">{{ c.back }}</p>
              <p class="muted small">Difficulty {{ c.difficulty }}</p>
            </div>
            <button class="btn btn-danger" type="button" @click="remove(c.id)">Delete</button>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: minmax(270px, 360px) 1fr;
  gap: 1.15rem;
  align-items: start;
}

.layout > .panel h2 {
  margin-bottom: 1rem;
  font-size: 1.2rem;
}

.filters {
  margin-bottom: 0.85rem;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
}

.card-item {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  align-items: center;
  transition: border-color 0.2s ease;
}

.card-item:hover {
  border-color: color-mix(in srgb, var(--accent) 24%, var(--border));
}

.front {
  font-weight: 650;
  font-size: 1.02rem;
}

.back {
  margin-top: 0.3rem;
}

.small {
  font-size: 0.8rem;
  margin-top: 0.4rem;
}

@media (max-width: 800px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
