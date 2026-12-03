<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import SubjectIcon from '@/components/SubjectIcon.vue'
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
    <header class="page-header dashboard-header">
      <div>
        <h1>Dashboard</h1>
      </div>
      <div class="header-actions">
        <div class="stat-inline" aria-label="Workspace totals">
          <div>
            <strong>{{ totals.subjects }}</strong>
            <span>subjects</span>
          </div>
          <div>
            <strong>{{ totals.notes }}</strong>
            <span>topics</span>
          </div>
          <div>
            <strong>{{ totals.cards }}</strong>
            <span>cards</span>
          </div>
        </div>
        <div class="btn-row">
          <RouterLink class="btn" to="/review">Start review</RouterLink>
          <RouterLink class="btn" to="/notes/new">New topic</RouterLink>
        </div>
      </div>
    </header>

    <LoadingBlock v-if="subjects.loading" />
    <EmptyState
      v-else-if="!subjects.items.length"
      title="No subjects yet"
      hint="Create a subject, then themes and topics."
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
          <SubjectIcon class="subject-mark" :name="s.icon" :color="s.color" :size="22" />
          <h3>{{ s.name }}</h3>
        </div>
        <div class="tile-meta">
          <span>{{ s.noteCount }} topics</span>
          <span>{{ s.flashcardCount }} cards</span>
          <span>Active {{ formatActivity(s.lastActivityAt) }}</span>
        </div>
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.dashboard-header {
  align-items: center;
  gap: 1rem 1.25rem;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 0.85rem 1.15rem;
  min-width: 0;
}

.stat-inline {
  display: flex;
  gap: 0.95rem;
  flex-shrink: 0;
  align-items: stretch;
  padding: 0.45rem 0.85rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background:
    linear-gradient(125deg, color-mix(in srgb, var(--accent) 12%, transparent), transparent 58%),
    var(--bg-surface);
}

.stat-inline div {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  min-width: 3.4rem;
}

.stat-inline strong {
  font-family: var(--font-display);
  font-size: 1.25rem;
  letter-spacing: -0.03em;
  line-height: 1.1;
}

.stat-inline span {
  color: var(--text-muted);
  font-size: 0.68rem;
  font-weight: 650;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.subject-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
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

.tile-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 0.55rem;
  font-size: 0.8rem;
  color: var(--text-muted);
  margin-top: auto;
}

@media (max-width: 1100px) {
  .subject-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .dashboard-header {
    flex-direction: column;
    align-items: stretch;
  }

  .header-actions {
    justify-content: stretch;
  }

  .stat-inline {
    flex: 1;
    justify-content: space-between;
  }
}

@media (max-width: 700px) {
  .header-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .btn-row {
    width: 100%;
  }

  .subject-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
