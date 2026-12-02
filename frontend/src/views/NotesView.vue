<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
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
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Notes</h1>
        <p>
          Markdown notes
          <span v-if="subjectName"> for {{ subjectName }}</span>.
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
      <label class="check">
        <input v-model="favoritesOnly" type="checkbox" />
        Favorites only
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

    <div v-else class="note-list">
      <article v-for="n in notes.items" :key="n.id" class="panel note-row">
        <div>
          <RouterLink :to="`/notes/${n.id}`">
            <h3>{{ n.title }}</h3>
          </RouterLink>
          <p class="muted meta">
            {{ n.subjectName || 'Subject ' + n.subjectId }} ·
            updated {{ new Date(n.updatedAt).toLocaleString() }}
          </p>
          <div class="tags">
            <span v-for="t in n.tags" :key="t" class="tag">{{ t }}</span>
          </div>
        </div>
        <div class="btn-row">
          <button class="btn btn-soft" type="button" @click="toggleFav(n.id)">
            {{ n.isFavorite ? '★ Favorited' : '☆ Favorite' }}
          </button>
          <RouterLink class="btn btn-ghost" :to="`/notes/${n.id}`">Open</RouterLink>
          <button class="btn btn-danger" type="button" @click="remove(n.id)">Delete</button>
        </div>
      </article>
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

.note-list {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.note-row {
  display: flex;
  justify-content: space-between;
  gap: 1.1rem;
  align-items: center;
  animation: rise 0.4s ease both;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.note-row:hover {
  border-color: color-mix(in srgb, var(--accent) 24%, var(--border));
  transform: translateY(-2px);
}

.note-row h3 {
  font-size: 1.12rem;
}

.meta {
  font-size: 0.85rem;
  margin: 0.3rem 0 0.55rem;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}

@media (max-width: 700px) {
  .filters,
  .note-row {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
