<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { useSubjectsStore } from '@/stores/subjects'

const subjects = useSubjectsStore()

onMounted(() => {
  subjects.fetchDashboard()
})

const totals = computed(() => {
  const notes = subjects.items.reduce((a, s) => a + s.noteCount, 0)
  const cards = subjects.items.reduce((a, s) => a + s.flashcardCount, 0)
  return { notes, cards, subjects: subjects.items.length }
})

function formatActivity(iso?: string) {
  if (!iso) return '—'
  return new Date(iso).toLocaleString()
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Dashboard</h1>
        <p>Your subjects at a glance — notes, flashcards, and recent study activity.</p>
      </div>
      <div class="btn-row">
        <RouterLink class="btn" to="/review">Start review</RouterLink>
        <RouterLink class="btn btn-soft" to="/notes/new">New note</RouterLink>
      </div>
    </header>

    <div class="hero-band panel">
      <div>
        <p class="eyebrow">TakeNote</p>
        <h2>Capture ideas. Train recall.</h2>
        <p class="muted">A calm workspace for subjects, markdown notes, spaced flashcards, and quick quizzes.</p>
      </div>
      <div class="stat-inline">
        <div><strong>{{ totals.subjects }}</strong><span>subjects</span></div>
        <div><strong>{{ totals.notes }}</strong><span>notes</span></div>
        <div><strong>{{ totals.cards }}</strong><span>cards</span></div>
      </div>
    </div>

    <LoadingBlock v-if="subjects.loading" />
    <EmptyState
      v-else-if="!subjects.items.length"
      title="No subjects yet"
      hint="Create a subject to start organizing notes and cards."
    >
      <RouterLink class="btn" to="/subjects">Manage subjects</RouterLink>
    </EmptyState>

    <div v-else class="subject-grid">
      <RouterLink
        v-for="s in subjects.items"
        :key="s.id"
        class="subject-tile panel"
        :to="`/notes?subjectId=${s.id}`"
      >
        <div class="tile-top">
          <span class="subject-dot" :style="{ background: s.color }" />
          <h3>{{ s.name }}</h3>
        </div>
        <p class="muted clamp">{{ s.description || 'No description' }}</p>
        <div class="tile-meta">
          <span>{{ s.noteCount }} notes</span>
          <span>{{ s.flashcardCount }} cards</span>
          <span>Active {{ formatActivity(s.lastActivityAt) }}</span>
        </div>
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.hero-band {
  display: flex;
  justify-content: space-between;
  gap: 1.5rem;
  align-items: flex-end;
  margin-bottom: 1.25rem;
  background:
    linear-gradient(120deg, color-mix(in srgb, var(--accent) 12%, transparent), transparent 55%),
    var(--bg-surface);
  animation: rise 0.5s ease both;
}

.eyebrow {
  font-family: var(--font-display);
  color: var(--accent);
  font-size: 0.95rem;
  margin-bottom: 0.35rem;
}

.hero-band h2 {
  font-size: clamp(1.6rem, 3vw, 2.2rem);
  margin-bottom: 0.4rem;
}

.stat-inline {
  display: flex;
  gap: 1.25rem;
}

.stat-inline div {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.stat-inline strong {
  font-family: var(--font-display);
  font-size: 1.6rem;
}

.stat-inline span {
  color: var(--text-muted);
  font-size: 0.8rem;
}

.subject-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 1rem;
}

.subject-tile {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  animation: rise 0.45s ease both;
}

.subject-tile:hover {
  transform: translateY(-3px);
}

.tile-top {
  display: flex;
  align-items: center;
  gap: 0.55rem;
}

.clamp {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 2.6em;
}

.tile-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 0.55rem;
  font-size: 0.8rem;
  color: var(--text-muted);
  margin-top: auto;
}

@media (max-width: 700px) {
  .hero-band {
    flex-direction: column;
    align-items: flex-start;
  }

  .stat-inline div {
    align-items: flex-start;
  }
}
</style>
