<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
import { useFlashcardsStore } from '@/stores/flashcards'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const cards = useFlashcardsStore()
const subjects = useSubjectsStore()
const toast = useToastStore()

const subjectId = ref<number | undefined>(undefined)
const revealed = ref(false)
const index = ref(0)
const knownCount = ref(0)
const missedCount = ref(0)

const current = computed(() => cards.queue[index.value] ?? null)
const done = computed(() => !cards.loading && cards.queue.length === 0)

async function load() {
  revealed.value = false
  index.value = 0
  knownCount.value = 0
  missedCount.value = 0
  await cards.fetchReviewQueue(subjectId.value)
}

onMounted(async () => {
  await subjects.fetchAll()
  await load()
})

async function answer(known: boolean) {
  if (!current.value) return
  try {
    await cards.review(current.value.id, known)
    if (known) knownCount.value += 1
    else missedCount.value += 1
    revealed.value = false
    // queue already drops reviewed card; keep index at 0
    index.value = 0
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Review</h1>
        <p>Front → reveal → mark know or don’t know. Spaced schedule updates automatically.</p>
      </div>
      <div class="field" style="margin: 0; min-width: 200px">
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
          <option value="">All due cards</option>
          <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </div>
    </header>

    <LoadingBlock v-if="cards.loading" />

    <EmptyState
      v-else-if="done"
      title="All caught up"
      hint="No cards are due right now. Create more or check back later."
    >
      <p class="muted">Session: {{ knownCount }} known · {{ missedCount }} to retry</p>
    </EmptyState>

    <div v-else-if="current" class="review-stage">
      <div class="progress muted">
        {{ cards.queue.length }} remaining · {{ knownCount }} known · {{ missedCount }} retry
      </div>

      <div class="flash-card panel" :key="current.id">
        <p class="label">Front</p>
        <p class="prompt">{{ current.front }}</p>

        <template v-if="revealed">
          <hr />
          <p class="label">Back</p>
          <p class="answer">{{ current.back }}</p>
        </template>
      </div>

      <div class="btn-row actions">
        <button v-if="!revealed" class="btn" type="button" @click="revealed = true">
          Reveal answer
        </button>
        <template v-else>
          <button class="btn btn-soft" type="button" @click="answer(false)">Don’t know</button>
          <button class="btn" type="button" @click="answer(true)">Know</button>
        </template>
      </div>
    </div>
  </section>
</template>

<style scoped>
.review-stage {
  max-width: 660px;
  margin: 0 auto;
  text-align: center;
}

.progress {
  margin-bottom: 0.95rem;
  font-weight: 500;
}

.flash-card {
  min-height: 280px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 0.55rem;
  padding: 1.7rem 1.5rem;
  background:
    linear-gradient(160deg, color-mix(in srgb, var(--accent) 8%, transparent), transparent 55%),
    var(--bg-surface);
  animation: flipIn 0.45s cubic-bezier(0.22, 1, 0.36, 1) both;
  transform-origin: center top;
}

.label {
  text-transform: uppercase;
  letter-spacing: 0.08em;
  font-size: 0.72rem;
  color: var(--text-muted);
  font-weight: 700;
}

.prompt {
  font-family: var(--font-display);
  font-size: clamp(1.45rem, 3vw, 1.95rem);
  letter-spacing: -0.03em;
}

.answer {
  font-size: 1.15rem;
  animation: rise 0.3s ease both;
}

hr {
  border: none;
  border-top: 1px solid var(--border);
  margin: 0.9rem 0;
  width: 100%;
}

.actions {
  justify-content: center;
  margin-top: 1.15rem;
}
</style>
