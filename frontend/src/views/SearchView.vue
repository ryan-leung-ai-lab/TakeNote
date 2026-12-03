<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage, searchApi } from '@/api/client'
import type { NoteSummary, SearchResult } from '@/types'
import { useToastStore } from '@/stores/toast'

const toast = useToastStore()
const query = ref('')
const loading = ref(false)
const searched = ref(false)
const result = ref<SearchResult | null>(null)
const page = ref(1)

const PAGE_SIZE = 10

function totalPages(count: number) {
  return Math.max(1, Math.ceil(count / PAGE_SIZE))
}

function pageNumbers(count: number) {
  return Array.from({ length: totalPages(count) }, (_, i) => i + 1)
}

function setPage(next: number, count: number) {
  page.value = Math.min(Math.max(1, next), totalPages(count))
}

const notes = computed<NoteSummary[]>(() => result.value?.notes ?? [])

const pagedNotes = computed(() => {
  const list = notes.value
  const current = Math.min(page.value, totalPages(list.length))
  const start = (current - 1) * PAGE_SIZE
  return list.slice(start, start + PAGE_SIZE)
})

watch(result, () => {
  page.value = 1
})

async function runSearch() {
  if (!query.value.trim()) {
    toast.error('Enter a search query')
    return
  }
  loading.value = true
  searched.value = true
  try {
    result.value = await searchApi.search(query.value.trim())
  } catch (e) {
    toast.error(getErrorMessage(e))
    result.value = null
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section>
    <header class="page-header search-header">
      <div>
        <h1>Search</h1>
      </div>
      <form class="header-search" @submit.prevent="runSearch">
        <input
          v-model="query"
          type="search"
          aria-label="Search topics"
          placeholder="e.g. binary search, Silk Road, て-form"
        />
        <button class="btn" type="submit">Search</button>
      </form>
    </header>

    <LoadingBlock v-if="loading" />

    <template v-else-if="searched && result">
      <EmptyState
        v-if="!result.notes.length"
        title="No matches"
        hint="Try another keyword."
      />

      <div v-else class="results">
        <div class="list">
          <RouterLink
            v-for="n in pagedNotes"
            :key="n.id"
            class="panel hit"
            :to="`/notes/${n.id}`"
          >
            <h3>{{ n.title }}</h3>
            <div class="tags">
              <span v-for="t in n.tags" :key="t" class="tag">{{ t }}</span>
            </div>
          </RouterLink>
        </div>

        <nav
          v-if="notes.length > PAGE_SIZE"
          class="group-pager"
          aria-label="Search result pages"
        >
          <button
            v-for="p in pageNumbers(notes.length)"
            :key="p"
            type="button"
            class="page-btn"
            :class="{ active: page === p }"
            :aria-label="`Page ${p}`"
            :aria-current="page === p ? 'page' : undefined"
            @click="setPage(p, notes.length)"
          >
            {{ p }}
          </button>
        </nav>
      </div>
    </template>
  </section>
</template>

<style scoped>
.search-header {
  align-items: center;
  gap: 1rem 1.25rem;
}

.header-search {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  flex: 1;
  min-width: min(18rem, 100%);
  max-width: 36rem;
  margin-left: auto;
}

.header-search input {
  flex: 1;
  min-width: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: 0.5rem 0.75rem;
  min-height: 2.45rem;
  background: var(--bg-elevated);
  outline: none;
}

.header-search input:focus {
  border-color: color-mix(in srgb, var(--accent) 55%, transparent);
  box-shadow: 0 0 0 3px var(--accent-soft);
}

.results {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.hit {
  animation: rise 0.35s ease both;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.hit:hover {
  border-color: color-mix(in srgb, var(--accent) 24%, var(--border));
  transform: translateY(-2px);
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin-top: 0.45rem;
}

.group-pager {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 0.35rem;
  margin-top: 0.35rem;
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

@media (max-width: 700px) {
  .search-header {
    flex-direction: column;
    align-items: stretch;
  }

  .header-search {
    max-width: none;
    margin-left: 0;
  }
}

@media (max-width: 480px) {
  .header-search {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
