<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
import type { Note } from '@/types'
import { useNotesStore } from '@/stores/notes'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const notes = useNotesStore()
const subjects = useSubjectsStore()
const toast = useToastStore()
const route = useRoute()
const router = useRouter()

const subjectId = ref<number | undefined>(
  route.query.subjectId ? Number(route.query.subjectId) : undefined,
)
const favoritesOnly = ref(false)

const subjectName = computed(() => {
  if (!subjectId.value) return null
  return subjects.items.find((s) => s.id === subjectId.value)?.name ?? null
})

interface NoteGroup {
  subjectId: number
  name: string
  color: string
  notes: Note[]
}

/** Group notes under subject headings; respect subject filter order from Subjects list. */
const noteGroups = computed<NoteGroup[]>(() => {
  const bySubject = new Map<number, Note[]>()
  for (const n of notes.items) {
    const list = bySubject.get(n.subjectId) ?? []
    list.push(n)
    bySubject.set(n.subjectId, list)
  }

  const groups: NoteGroup[] = []
  const seen = new Set<number>()

  const pushGroup = (id: number, name: string, color: string) => {
    const list = bySubject.get(id)
    if (!list?.length) return
    list.sort((a, b) => a.title.localeCompare(b.title, undefined, { sensitivity: 'base' }))
    groups.push({ subjectId: id, name, color, notes: list })
    seen.add(id)
  }

  if (subjectId.value) {
    const s = subjects.items.find((x) => x.id === subjectId.value)
    const sample = bySubject.get(subjectId.value)?.[0]
    pushGroup(
      subjectId.value,
      s?.name || sample?.subjectName || subjectName.value || `Subject ${subjectId.value}`,
      s?.color || '#2A6F97',
    )
    return groups
  }

  for (const s of subjects.items) {
    pushGroup(s.id, s.name, s.color)
  }
  for (const [id, list] of bySubject) {
    if (seen.has(id)) continue
    pushGroup(id, list[0]?.subjectName || `Subject ${id}`, '#2A6F97')
  }
  return groups
})

async function load() {
  await notes.fetchList({
    subjectId: subjectId.value,
    favorite: favoritesOnly.value || undefined,
  })
}

onMounted(async () => {
  await subjects.fetchAll()
  await load()
})

watch([subjectId, favoritesOnly], () => {
  const q: Record<string, string> = {}
  if (subjectId.value) q.subjectId = String(subjectId.value)
  router.replace({ query: q })
  load()
})

async function toggleFav(id: number) {
  try {
    await notes.toggleFavorite(id)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

async function remove(id: number) {
  if (!confirm('Delete this note?')) return
  try {
    await notes.remove(id)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

function openNote(id: number) {
  router.push(`/notes/${id}`)
}

async function onFavoriteClick(e: Event, id: number) {
  e.stopPropagation()
  await toggleFav(id)
}

async function onDeleteClick(e: Event, id: number) {
  e.stopPropagation()
  await remove(id)
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Notes</h1>
        <p>
          Topics grouped by subject
          <span v-if="subjectName"> — {{ subjectName }}</span>.
        </p>
      </div>
      <RouterLink class="btn" to="/notes/new">New note</RouterLink>
    </header>

    <div class="filters panel">
      <div class="field" style="margin: 0; flex: 1">
        <label for="subject">Subject</label>
        <select id="subject" v-model="subjectId">
          <option :value="undefined">All subjects</option>
          <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </div>
      <label
        class="check fav-filter"
        :class="{ active: favoritesOnly }"
        aria-label="Favorites only"
        title="Favorites only"
      >
        <input v-model="favoritesOnly" type="checkbox" class="visually-hidden" />
        <span class="fav-filter-icon" aria-hidden="true">{{ favoritesOnly ? '★' : '☆' }}</span>
      </label>
    </div>

    <LoadingBlock v-if="notes.loading" />
    <EmptyState
      v-else-if="!notes.items.length"
      title="No notes found"
      hint="Write a note or adjust filters."
    >
      <RouterLink class="btn" to="/notes/new">Create note</RouterLink>
    </EmptyState>

    <div v-else class="groups">
      <section v-for="group in noteGroups" :key="group.subjectId" class="subject-group">
        <header class="group-heading">
          <span class="subject-dot" :style="{ background: group.color }" aria-hidden="true" />
          <h2>{{ group.name }}</h2>
          <span class="muted count">
            {{ group.notes.length }} topic{{ group.notes.length === 1 ? '' : 's' }}
          </span>
        </header>

        <div class="panel topic-panel">
          <article
            v-for="n in group.notes"
            :key="n.id"
            class="note-row"
            role="link"
            tabindex="0"
            :aria-label="`Open ${n.title}`"
            @click="openNote(n.id)"
            @keydown.enter.prevent="openNote(n.id)"
            @keydown.space.prevent="openNote(n.id)"
          >
            <div class="topic-main">
              <h3 class="topic-title">{{ n.title }}</h3>
              <div v-if="n.tags.length" class="topic-meta">
                <span v-for="t in n.tags" :key="t" class="tag">{{ t }}</span>
              </div>
            </div>
            <div class="btn-row topic-actions">
              <button
                class="btn btn-soft icon-btn"
                type="button"
                :aria-label="n.isFavorite ? 'Unfavorite' : 'Favorite'"
                :title="n.isFavorite ? 'Unfavorite' : 'Favorite'"
                @click="onFavoriteClick($event, n.id)"
              >
                <span aria-hidden="true">{{ n.isFavorite ? '★' : '☆' }}</span>
              </button>
              <button
                class="btn btn-danger icon-btn"
                type="button"
                aria-label="Delete"
                title="Delete"
                @click="onDeleteClick($event, n.id)"
              >
                <span aria-hidden="true">✕</span>
              </button>
            </div>
          </article>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.filters {
  display: flex;
  gap: 1.1rem;
  align-items: end;
  margin-bottom: 1.15rem;
}

.check {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  padding-bottom: 0.6rem;
  color: var(--text-muted);
  font-weight: 500;
}

.fav-filter {
  cursor: pointer;
  padding: 0.45rem;
  margin-bottom: 0.15rem;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--bg-elevated);
  transition: background 0.15s ease, border-color 0.15s ease, color 0.15s ease;
}

.fav-filter:hover,
.fav-filter.active {
  color: var(--accent);
  border-color: color-mix(in srgb, var(--accent) 35%, var(--border));
  background: var(--accent-soft);
}

.fav-filter-icon {
  font-size: 1.15rem;
  line-height: 1;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  clip-path: inset(50%);
  white-space: nowrap;
  border: 0;
}

.groups {
  display: flex;
  flex-direction: column;
  gap: 1.55rem;
}

.subject-group {
  animation: rise 0.4s ease both;
}

.group-heading {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 0.55rem 0.7rem;
  margin-bottom: 0.65rem;
  padding: 0 0.15rem;
}

.group-heading h2 {
  font-size: 1.3rem;
  letter-spacing: -0.03em;
}

.group-heading .count {
  font-size: 0.8rem;
  font-weight: 650;
}

.topic-panel {
  padding: 0.75rem;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 0.7rem;
}

.note-row {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 0.65rem;
  padding: 0.85rem 0.9rem;
  border-radius: var(--radius-sm);
  border: 1px solid var(--border);
  box-shadow: none;
  background: var(--bg-elevated);
  transition: background 0.15s ease, border-color 0.15s ease, transform 0.15s ease;
  min-width: 0;
  height: 100%;
  cursor: pointer;
}

.note-row:hover,
.note-row:focus-visible {
  background: color-mix(in srgb, var(--accent-soft) 70%, var(--bg-elevated));
  border-color: color-mix(in srgb, var(--accent) 28%, var(--border));
  outline: none;
}

.topic-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
  flex: 1;
}

.topic-title {
  margin: 0;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 1.02rem;
  letter-spacing: -0.02em;
  line-height: 1.25;
}

.note-row:hover .topic-title,
.note-row:focus-visible .topic-title {
  color: var(--accent);
}

.topic-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.35rem 0.45rem;
  font-size: 0.78rem;
}

.topic-actions {
  margin-top: auto;
  gap: 0.4rem;
}

.topic-actions .icon-btn {
  width: 2.1rem;
  height: 2.1rem;
  padding: 0;
  display: inline-grid;
  place-items: center;
  font-size: 1rem;
  line-height: 1;
  border-radius: 8px;
}

@media (max-width: 1280px) {
  .topic-panel {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 1000px) {
  .topic-panel {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 800px) {
  .topic-panel {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .filters {
    flex-direction: column;
    align-items: stretch;
  }
}

@media (max-width: 560px) {
  .topic-panel {
    grid-template-columns: 1fr;
  }
}
</style>
