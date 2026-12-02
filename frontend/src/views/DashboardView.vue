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
      <div class="hero-copy">
        <p class="brand-line">TakeNote</p>
        <h2>Capture ideas. Train recall.</h2>
        <p class="muted">
          A spacious workspace for subjects, markdown notes, spaced flashcards, and quick quizzes.
        </p>
      </div>
      <div class="stat-inline" aria-label="Workspace totals">
        <div>
          <strong>{{ totals.subjects }}</strong>
          <span>subjects</span>
        </div>
        <div>
          <strong>{{ totals.notes }}</strong>
          <span>notes</span>
        </div>
        <div>
          <strong>{{ totals.cards }}</strong>
          <span>cards</span>
        </div>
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
        v-for="(s, i) in subjects.items"
        :key="s.id"
        class="subject-tile panel"
        :style="{ animationDelay: `${Math.min(i, 8) * 40}ms` }"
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
  gap: 1.75rem;
  align-items: flex-end;
  margin-bottom: 1.45rem;
  padding: 1.6rem 1.55rem;
  background:
    linear-gradient(125deg, color-mix(in srgb, var(--accent) 14%, transparent), transparent 58%),
    linear-gradient(340deg, color-mix(in srgb, var(--warm) 8%, transparent), transparent 42%),
    var(--bg-surface);
  animation: rise 0.55s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.brand-line {
  font-family: var(--font-display);
  font-weight: 800;
  letter-spacing: -0.03em;
  color: var(--accent);
  font-size: clamp(1.35rem, 2.6vw, 1.7rem);
  margin-bottom: 0.45rem;
}

.hero-band h2 {
  font-size: clamp(1.55rem, 3vw, 2.05rem);
  margin-bottom: 0.45rem;
  max-width: 18ch;
}

.hero-copy .muted {
  max-width: 36rem;
}

.stat-inline {
  display: flex;
  gap: 1.4rem;
  flex-shrink: 0;
}

.stat-inline div {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  min-width: 4.5rem;
}

.stat-inline strong {
  font-family: var(--font-display);
  font-size: 1.75rem;
  letter-spacing: -0.03em;
}

.stat-inline span {
  color: var(--text-muted);
  font-size: 0.78rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.subject-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 1rem;
}

.subject-tile {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  transition: transform 0.2s ease, border-color 0.2s ease;
  animation: rise 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.subject-tile:hover {
  transform: translateY(-4px);
  border-color: color-mix(in srgb, var(--accent) 28%, var(--border));
}

.tile-top {
  display: flex;
  align-items: center;
  gap: 0.55rem;
}

.tile-top h3 {
  font-size: 1.12rem;
}

.clamp {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 2.7em;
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

  .stat-inline {
    width: 100%;
    justify-content: space-between;
  }

  .stat-inline div {
    align-items: flex-start;
  }
}
</style>
