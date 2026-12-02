<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
import type { Note } from '@/types'
import { useNotesStore } from '@/stores/notes'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const props = defineProps<{ subjectId?: string }>()

const notes = useNotesStore()
const subjects = useSubjectsStore()
const toast = useToastStore()
const route = useRoute()
const router = useRouter()

const isSubjectPage = computed(() => route.name === 'notes-subject')

const subjectId = ref<number | undefined>(
  props.subjectId
    ? Number(props.subjectId)
    : route.query.subjectId
      ? Number(route.query.subjectId)
      : undefined,
)
const favoritesOnly = ref(route.query.favorite === '1' || route.query.favorite === 'true')
const dragNoteId = ref<number | null>(null)
const dragSubjectId = ref<number | null>(null)
const dropTargetId = ref<number | null>(null)

const activeSubject = computed(() => {
  if (!subjectId.value) return null
  return subjects.items.find((s) => s.id === subjectId.value) ?? null
})

const subjectName = computed(() => {
  if (!subjectId.value) return null
  return (
    activeSubject.value?.name ||
    notes.items.find((n) => n.subjectId === subjectId.value)?.subjectName ||
    `Subject ${subjectId.value}`
  )
})

const newNoteTo = computed(() =>
  subjectId.value ? { path: '/notes/new', query: { subjectId: String(subjectId.value) } } : '/notes/new',
)

interface NoteGroup {
  subjectId: number
  name: string
  color: string
  notes: Note[]
}

const PAGE_SIZE = 10
/** 1-based page index per subject group. */
const groupPage = reactive<Record<number, number>>({})

function compareTopics(a: Note, b: Note) {
  const pinA = a.isPinned ? 1 : 0
  const pinB = b.isPinned ? 1 : 0
  if (pinA !== pinB) return pinB - pinA
  if (a.sortOrder !== b.sortOrder) return a.sortOrder - b.sortOrder
  return a.title.localeCompare(b.title, undefined, { sensitivity: 'base' })
}

function totalPages(count: number) {
  return Math.max(1, Math.ceil(count / PAGE_SIZE))
}

function pageFor(subjectKey: number) {
  return groupPage[subjectKey] ?? 1
}

function setPage(subjectKey: number, page: number, noteCount: number) {
  const clamped = Math.min(Math.max(1, page), totalPages(noteCount))
  groupPage[subjectKey] = clamped
}

function pageNumbers(noteCount: number) {
  return Array.from({ length: totalPages(noteCount) }, (_, i) => i + 1)
}

function pagedNotes(group: NoteGroup) {
  const page = Math.min(pageFor(group.subjectId), totalPages(group.notes.length))
  const start = (page - 1) * PAGE_SIZE
  return group.notes.slice(start, start + PAGE_SIZE)
}

function resetGroupPages() {
  for (const key of Object.keys(groupPage)) {
    delete groupPage[Number(key)]
  }
}

/** Group notes under subject headings; pinned first, then sortOrder. */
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
    list.sort(compareTopics)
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

function sameQuery(a: Record<string, string>, b: Record<string, unknown>) {
  const keys = new Set([...Object.keys(a), ...Object.keys(b)])
  for (const key of keys) {
    const left = a[key]
    const right = b[key] == null || b[key] === '' ? undefined : String(b[key])
    if (left !== right) return false
  }
  return true
}

function syncRoute() {
  const q: Record<string, string> = {}
  if (favoritesOnly.value) q.favorite = '1'

  if (subjectId.value) {
    const onPage =
      isSubjectPage.value && String(route.params.subjectId) === String(subjectId.value)
    if (onPage && sameQuery(q, route.query as Record<string, unknown>)) return
    const target = {
      name: 'notes-subject' as const,
      params: { subjectId: String(subjectId.value) },
      query: q,
    }
    if (onPage || isSubjectPage.value) router.replace(target)
    else router.push(target)
  } else if (isSubjectPage.value) {
    router.push({ name: 'notes', query: q })
  } else if (!sameQuery(q, route.query as Record<string, unknown>)) {
    router.replace({ name: 'notes', query: q })
  }
}

onMounted(async () => {
  await subjects.fetchAll()
  await load()
})

watch(
  () => props.subjectId,
  (id) => {
    const next = id ? Number(id) : undefined
    if (subjectId.value !== next) subjectId.value = next
  },
)

watch([subjectId, favoritesOnly], () => {
  resetGroupPages()
  syncRoute()
  load()
})

watch(noteGroups, (groups) => {
  for (const group of groups) {
    const total = totalPages(group.notes.length)
    if (pageFor(group.subjectId) > total) {
      groupPage[group.subjectId] = total
    }
  }
})

async function toggleFav(id: number) {
  try {
    await notes.toggleFavorite(id)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

async function togglePin(id: number) {
  try {
    await notes.togglePin(id)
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

async function onPinClick(e: Event, id: number) {
  e.stopPropagation()
  await togglePin(id)
}

async function onDeleteClick(e: Event, id: number) {
  e.stopPropagation()
  await remove(id)
}

function onDragHandlePointer(e: Event) {
  e.stopPropagation()
}

function onDragStart(e: DragEvent, note: Note) {
  e.stopPropagation()
  dragNoteId.value = note.id
  dragSubjectId.value = note.subjectId
  e.dataTransfer?.setData('text/plain', String(note.id))
  if (e.dataTransfer) e.dataTransfer.effectAllowed = 'move'
}

function onDragEnd() {
  dragNoteId.value = null
  dragSubjectId.value = null
  dropTargetId.value = null
}

function onDragOver(e: DragEvent, note: Note) {
  if (dragSubjectId.value !== note.subjectId || dragNoteId.value == null) return
  e.preventDefault()
  e.stopPropagation()
  dropTargetId.value = note.id
  if (e.dataTransfer) e.dataTransfer.dropEffect = 'move'
}

async function onDrop(e: DragEvent, target: Note, group: NoteGroup) {
  e.preventDefault()
  e.stopPropagation()
  const fromId = dragNoteId.value
  if (fromId == null || dragSubjectId.value !== group.subjectId || fromId === target.id) {
    onDragEnd()
    return
  }

  const ordered = group.notes.map((n) => n.id)
  const fromIndex = ordered.indexOf(fromId)
  const toIndex = ordered.indexOf(target.id)
  if (fromIndex < 0 || toIndex < 0) {
    onDragEnd()
    return
  }
  ordered.splice(fromIndex, 1)
  ordered.splice(toIndex, 0, fromId)

  // Optimistic local sortOrder so UI updates immediately
  ordered.forEach((id, index) => {
    const note = notes.items.find((n) => n.id === id)
    if (note) note.sortOrder = index * 10
  })

  try {
    await notes.reorder(group.subjectId, ordered)
  } catch (err) {
    toast.error(getErrorMessage(err))
    await load()
  } finally {
    onDragEnd()
  }
}
</script>

<template>
  <section>
    <header class="page-header">
      <div class="header-title">
        <template v-if="isSubjectPage">
          <p class="crumb">
            <RouterLink to="/notes">Notes</RouterLink>
            <span aria-hidden="true"> / </span>
            <span>{{ subjectName }}</span>
          </p>
          <h1 class="subject-page-title">
            <span
              v-if="activeSubject"
              class="subject-dot large"
              :style="{ background: activeSubject.color }"
              aria-hidden="true"
            />
            {{ subjectName }}
          </h1>
        </template>
        <h1 v-else>Notes</h1>
      </div>
      <div class="btn-row">
        <RouterLink v-if="isSubjectPage" class="btn btn-ghost" to="/notes">All subjects</RouterLink>
        <RouterLink class="btn" :to="newNoteTo">New note</RouterLink>
      </div>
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
      <RouterLink class="btn" :to="newNoteTo">Create note</RouterLink>
    </EmptyState>

    <div v-else class="groups">
      <section v-for="group in noteGroups" :key="group.subjectId" class="subject-group">
        <header v-if="!isSubjectPage" class="group-heading">
          <span class="subject-dot" :style="{ background: group.color }" aria-hidden="true" />
          <RouterLink
            class="subject-link"
            :to="{ name: 'notes-subject', params: { subjectId: String(group.subjectId) } }"
          >
            <h2>{{ group.name }}</h2>
          </RouterLink>
          <span class="muted count">
            {{ group.notes.length }} topic{{ group.notes.length === 1 ? '' : 's' }}
          </span>
        </header>
        <p v-else class="subject-page-count muted">
          {{ group.notes.length }} topic{{ group.notes.length === 1 ? '' : 's' }}
        </p>

        <div class="panel topic-panel">
          <article
            v-for="n in pagedNotes(group)"
            :key="n.id"
            class="note-row"
            :class="{
              pinned: n.isPinned,
              dragging: dragNoteId === n.id,
              'drop-target': dropTargetId === n.id && dragNoteId !== n.id,
            }"
            role="link"
            tabindex="0"
            :aria-label="`Open ${n.title}`"
            @click="openNote(n.id)"
            @keydown.enter.prevent="openNote(n.id)"
            @keydown.space.prevent="openNote(n.id)"
            @dragover="onDragOver($event, n)"
            @drop="onDrop($event, n, group)"
          >
            <div class="topic-main">
              <div class="title-row">
                <h3 class="topic-title">{{ n.title }}</h3>
                <span v-if="n.isPinned" class="pin-badge" title="Pinned" aria-hidden="true">📌</span>
              </div>
              <div v-if="n.tags.length" class="topic-meta">
                <span v-for="t in n.tags" :key="t" class="tag">{{ t }}</span>
              </div>
            </div>
            <div class="btn-row topic-actions">
              <button
                class="btn btn-ghost icon-btn drag-handle"
                type="button"
                draggable="true"
                aria-label="Drag to reorder"
                title="Drag to reorder"
                @click="onDragHandlePointer"
                @pointerdown="onDragHandlePointer"
                @dragstart="onDragStart($event, n)"
                @dragend="onDragEnd"
              >
                <span aria-hidden="true">⠿</span>
              </button>
              <button
                class="btn btn-soft icon-btn"
                type="button"
                :aria-label="n.isPinned ? 'Unpin' : 'Pin'"
                :title="n.isPinned ? 'Unpin' : 'Pin'"
                @click="onPinClick($event, n.id)"
              >
                <span aria-hidden="true">{{ n.isPinned ? '📌' : '📍' }}</span>
              </button>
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

        <nav
          v-if="group.notes.length > PAGE_SIZE"
          class="group-pager"
          :aria-label="`${group.name} topic pages`"
        >
          <button
            v-for="p in pageNumbers(group.notes.length)"
            :key="p"
            type="button"
            class="page-btn"
            :class="{ active: pageFor(group.subjectId) === p }"
            :aria-label="`Page ${p}`"
            :aria-current="pageFor(group.subjectId) === p ? 'page' : undefined"
            @click="setPage(group.subjectId, p, group.notes.length)"
          >
            {{ p }}
          </button>
        </nav>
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

.header-title {
  min-width: 0;
}

.crumb {
  margin: 0 0 0.35rem;
  font-size: 0.82rem;
  font-weight: 650;
  color: var(--text-muted);
}

.crumb a {
  color: var(--accent);
  text-decoration: none;
}

.crumb a:hover {
  text-decoration: underline;
}

.subject-page-title {
  display: flex;
  align-items: center;
  gap: 0.55rem;
}

.subject-dot.large {
  width: 0.85rem;
  height: 0.85rem;
  border-radius: 999px;
  flex-shrink: 0;
}

.subject-page-count {
  margin: 0 0 0.65rem;
  padding: 0 0.15rem;
  font-size: 0.85rem;
  font-weight: 650;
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

.subject-link {
  color: inherit;
  text-decoration: none;
  border-radius: 6px;
}

.subject-link:hover h2,
.subject-link:focus-visible h2 {
  color: var(--accent);
}

.subject-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 3px;
}

.group-heading h2 {
  margin: 0;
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

.group-pager {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 0.35rem;
  margin-top: 0.7rem;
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
  transition: background 100ms ease, border-color 100ms ease, opacity 100ms ease;
  min-width: 0;
  height: 100%;
  cursor: pointer;
}

.note-row.pinned {
  border-color: color-mix(in srgb, var(--warm) 45%, var(--border));
  background: color-mix(in srgb, var(--warm-soft) 55%, var(--bg-elevated));
}

.note-row.dragging {
  opacity: 0.45;
}

.note-row.drop-target {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px var(--accent-soft);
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

.title-row {
  display: flex;
  align-items: flex-start;
  gap: 0.35rem;
}

.topic-title {
  margin: 0;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 1.02rem;
  letter-spacing: -0.02em;
  line-height: 1.25;
  min-width: 0;
}

.pin-badge {
  flex-shrink: 0;
  font-size: 0.85rem;
  line-height: 1.2;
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
  gap: 0.35rem;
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

.drag-handle {
  cursor: grab;
  color: var(--text-muted);
}

.drag-handle:active {
  cursor: grabbing;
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
