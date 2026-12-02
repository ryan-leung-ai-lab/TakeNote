<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage, notesApi } from '@/api/client'
import type { Note } from '@/types'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'
import { exportBatchPdf } from '@/utils/exportNote'

const subjects = useSubjectsStore()
const toast = useToastStore()

const loading = ref(false)
const exporting = ref(false)
const notes = ref<Note[]>([])
const filterSubjectId = ref<number | undefined>(undefined)
const poolIds = ref<number[]>([])

interface NoteGroup {
  subjectId: number
  name: string
  color: string
  notes: Note[]
}

const noteById = computed(() => {
  const map = new Map<number, Note>()
  for (const n of notes.value) map.set(n.id, n)
  return map
})

const poolNotes = computed(() =>
  poolIds.value.map((id) => noteById.value.get(id)).filter((n): n is Note => Boolean(n)),
)

const availableGroups = computed<NoteGroup[]>(() => {
  const filtered = filterSubjectId.value
    ? notes.value.filter((n) => n.subjectId === filterSubjectId.value)
    : notes.value

  const bySubject = new Map<number, Note[]>()
  for (const n of filtered) {
    const list = bySubject.get(n.subjectId) ?? []
    list.push(n)
    bySubject.set(n.subjectId, list)
  }

  const groups: NoteGroup[] = []
  const push = (id: number, name: string, color: string) => {
    const list = bySubject.get(id)
    if (!list?.length) return
    list.sort((a, b) => a.title.localeCompare(b.title, undefined, { sensitivity: 'base' }))
    groups.push({ subjectId: id, name, color, notes: list })
  }

  for (const s of subjects.items) {
    push(s.id, s.name, s.color)
  }
  for (const [id, list] of bySubject) {
    if (groups.some((g) => g.subjectId === id)) continue
    push(id, list[0]?.subjectName || `Subject ${id}`, '#2A6F97')
  }
  return groups
})

function isInPool(id: number) {
  return poolIds.value.includes(id)
}

function addToPool(id: number) {
  if (isInPool(id)) return
  poolIds.value = [...poolIds.value, id]
}

function removeFromPool(id: number) {
  poolIds.value = poolIds.value.filter((x) => x !== id)
}

function togglePool(id: number) {
  if (isInPool(id)) removeFromPool(id)
  else addToPool(id)
}

function addGroup(group: NoteGroup) {
  const next = new Set(poolIds.value)
  for (const n of group.notes) next.add(n.id)
  poolIds.value = [...next]
}

function clearPool() {
  poolIds.value = []
}

function movePool(id: number, delta: number) {
  const idx = poolIds.value.indexOf(id)
  if (idx < 0) return
  const target = idx + delta
  if (target < 0 || target >= poolIds.value.length) return
  const next = [...poolIds.value]
  const [item] = next.splice(idx, 1)
  next.splice(target, 0, item)
  poolIds.value = next
}

async function loadNotes() {
  loading.value = true
  try {
    const page = await notesApi.list({ page: 0, size: 200 })
    notes.value = page.content
  } catch (e) {
    toast.error(getErrorMessage(e))
    notes.value = []
  } finally {
    loading.value = false
  }
}

async function exportPool() {
  if (!poolNotes.value.length) {
    toast.error('Add at least one topic to the export pool')
    return
  }
  exporting.value = true
  try {
    // Refresh full content for selected notes (KaTeX-ready bodies)
    const sections = []
    for (const n of poolNotes.value) {
      const full = await notesApi.get(n.id)
      sections.push({
        title: full.title,
        content: full.content,
        subjectName: full.subjectName || n.subjectName,
      })
    }
    const stamp = new Date().toISOString().slice(0, 10)
    await exportBatchPdf(sections, `batch-export-${stamp}`)
    toast.success(`Exported ${sections.length} topic${sections.length === 1 ? '' : 's'}`)
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  await subjects.fetchAll()
  await loadNotes()
})
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Batch Export</h1>
      </div>
      <div class="btn-row">
        <button class="btn btn-ghost" type="button" :disabled="!poolIds.length" @click="clearPool">
          Clear pool
        </button>
        <button
          class="btn"
          type="button"
          :disabled="exporting || !poolIds.length"
          @click="exportPool"
        >
          {{ exporting ? 'Exporting…' : 'Export PDF' }}
        </button>
      </div>
    </header>

    <div class="filters panel">
      <div class="field" style="margin: 0; flex: 1">
        <label for="batch-subject">Browse subject</label>
        <select id="batch-subject" v-model="filterSubjectId">
          <option :value="undefined">All subjects</option>
          <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </div>
      <p class="muted pool-count">{{ poolIds.length }} in pool</p>
    </div>

    <LoadingBlock v-if="loading" />

    <div v-else class="layout">
      <section class="panel browse">
        <header class="pane-head">
          <h2>Topics</h2>
          <p class="muted">Select notes from any subject</p>
        </header>

        <EmptyState
          v-if="!availableGroups.length"
          title="No topics found"
          hint="Create notes first, then add them to the export pool."
        />

        <div v-else class="groups">
          <article v-for="group in availableGroups" :key="group.subjectId" class="group">
            <header class="group-head">
              <span class="subject-dot" :style="{ background: group.color }" aria-hidden="true" />
              <h3>{{ group.name }}</h3>
              <span class="muted count">{{ group.notes.length }}</span>
              <button class="btn btn-ghost btn-sm" type="button" @click="addGroup(group)">
                Add all
              </button>
            </header>
            <ul class="topic-list">
              <li v-for="n in group.notes" :key="n.id">
                <label class="topic-row">
                  <input
                    type="checkbox"
                    :checked="isInPool(n.id)"
                    @change="togglePool(n.id)"
                  />
                  <span class="topic-title">{{ n.title }}</span>
                </label>
              </li>
            </ul>
          </article>
        </div>
      </section>

      <section class="panel pool">
        <header class="pane-head">
          <h2>Export pool</h2>
          <p class="muted">Order here is the PDF order</p>
        </header>

        <EmptyState
          v-if="!poolNotes.length"
          title="Pool is empty"
          hint="Check topics on the left to build your PDF."
        />

        <ol v-else class="pool-list">
          <li v-for="(n, index) in poolNotes" :key="n.id" class="pool-item">
            <div class="pool-main">
              <span class="pool-index">{{ index + 1 }}</span>
              <div>
                <p class="pool-title">{{ n.title }}</p>
                <p class="muted small">{{ n.subjectName || 'Subject' }}</p>
              </div>
            </div>
            <div class="btn-row pool-actions">
              <button
                class="btn btn-ghost icon-btn"
                type="button"
                aria-label="Move up"
                title="Move up"
                :disabled="index === 0"
                @click="movePool(n.id, -1)"
              >
                <span aria-hidden="true">↑</span>
              </button>
              <button
                class="btn btn-ghost icon-btn"
                type="button"
                aria-label="Move down"
                title="Move down"
                :disabled="index === poolNotes.length - 1"
                @click="movePool(n.id, 1)"
              >
                <span aria-hidden="true">↓</span>
              </button>
              <button
                class="btn btn-danger icon-btn"
                type="button"
                aria-label="Remove from pool"
                title="Remove"
                @click="removeFromPool(n.id)"
              >
                <span aria-hidden="true">✕</span>
              </button>
            </div>
          </li>
        </ol>
      </section>
    </div>
  </section>
</template>

<style scoped>
.filters {
  display: flex;
  align-items: end;
  gap: 1rem;
  margin-bottom: 1.1rem;
}

.pool-count {
  margin: 0 0 0.35rem;
  font-weight: 650;
  white-space: nowrap;
}

.layout {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(280px, 0.85fr);
  gap: 1.1rem;
  align-items: start;
}

.browse,
.pool {
  min-height: 18rem;
}

.pane-head {
  margin-bottom: 0.9rem;
}

.pane-head h2 {
  margin: 0 0 0.25rem;
  font-size: 1.15rem;
}

.pane-head p {
  margin: 0;
  font-size: 0.86rem;
}

.groups {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.group-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.45rem 0.65rem;
  margin-bottom: 0.45rem;
}

.group-head h3 {
  margin: 0;
  font-size: 1.02rem;
}

.group-head .count {
  font-size: 0.8rem;
  font-weight: 650;
}

.btn-sm {
  margin-left: auto;
  padding: 0.28rem 0.65rem;
  font-size: 0.82rem;
}

.topic-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.28rem;
}

.topic-row {
  display: flex;
  align-items: flex-start;
  gap: 0.55rem;
  padding: 0.45rem 0.55rem;
  border-radius: 8px;
  cursor: pointer;
  transition: background 100ms ease;
}

.topic-row:hover {
  background: color-mix(in srgb, var(--accent-soft) 70%, transparent);
}

.topic-title {
  font-weight: 650;
  line-height: 1.3;
}

.pool-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.pool-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0.55rem 0.6rem;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: var(--bg-elevated);
}

.pool-main {
  display: flex;
  align-items: flex-start;
  gap: 0.65rem;
  min-width: 0;
}

.pool-index {
  flex-shrink: 0;
  width: 1.55rem;
  height: 1.55rem;
  border-radius: 999px;
  display: grid;
  place-items: center;
  font-size: 0.78rem;
  font-weight: 750;
  background: var(--accent-soft);
  color: var(--accent);
}

.pool-title {
  margin: 0;
  font-weight: 700;
  line-height: 1.25;
}

.small {
  margin: 0.2rem 0 0;
  font-size: 0.8rem;
}

.pool-actions {
  flex-shrink: 0;
  gap: 0.28rem;
}

.pool-actions .icon-btn {
  width: 2rem;
  height: 2rem;
  padding: 0;
  display: inline-grid;
  place-items: center;
  border-radius: 8px;
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .filters {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
